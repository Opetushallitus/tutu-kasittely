package fi.oph.tutu.backend.service.migration

import fi.oph.tutu.backend.config.migration.ChunkingConfig
import fi.oph.tutu.backend.repository.migration.{VanhaTutuMigrationRepository, VanhaTutuRepository}
import fi.oph.tutu.backend.utils.ErrorHandling
import fi.oph.tutu.backend.utils.migration.XmlChunker
import fi.vm.sade.valinta.dokumenttipalvelu.Dokumenttipalvelu
import org.json4s.DefaultFormats
import org.slf4j.{Logger, LoggerFactory}
import org.springframework.stereotype.{Component, Service}

import java.util.UUID
import java.util.concurrent.{ExecutorService, Executors, ScheduledExecutorService, TimeUnit}
import scala.util.{Failure, Success, Try}

/**
 * Migraatiopalvelu, joka käsittelee suuria XML-tiedostoja FileMakerista uuteen järjestelmään.
 *
 * Käyttää stream-pohjaista käsittelyä suurten tiedostojen (jopa 2GB) käsittelemiseen.
 *
 * Migraation vaiheet:
 * 1. Hakee XML-tiedoston dokumenttipalvelusta
 * 2. Jakaa tiedoston paloihin stream-pohjaisesti
 * 3. Tallentaa palat migraatiotauluun käsittelyä varten
 * 4. Käsittelee palat yksitellen XML:stä JSON:ksi
 * 5. Tallentaa lopulliset tiedot vanha_tutu-tauluun
 * 6. Siivoaa käsitellyt palat
 *
 * @param dokumenttipalvelu Dokumenttipalvelu tiedostojen hakemiseen
 * @param vanhaTutuRepository Repository lopullisten tietojen tallentamiseen
 * @param vanhaTutuMigrationRepository Repository migraatiopalojen hallintaan
 * @param chunkProcessor Palvelu yksittäisten palojen käsittelyyn
 * @param xmlChunker Palvelu XML:n jakamiseen paloihin
 * @param chunkingConfig Konfiguraatio palakokojen parametreille
 */
@Component
@Service
class MigrationService(
  dokumenttipalvelu: Dokumenttipalvelu,
  vanhaTutuRepository: VanhaTutuRepository,
  vanhaTutuMigrationRepository: VanhaTutuMigrationRepository,
  chunkProcessor: ChunkProcessor,
  xmlChunker: XmlChunker,
  chunkingConfig: ChunkingConfig
) {
  val LOG: Logger                           = LoggerFactory.getLogger(classOf[MigrationService])
  implicit val formats: DefaultFormats.type = DefaultFormats

  // Migraatio ajetaan taustasäikeessä, jotta HTTP-kutsu ei aikakatkea (504) ja käynnistä uutta ajoa uudelleenyrityksellä.
  // Päällekkäinen ajo tyhjentäisi migraatiotaulun kesken ensimmäisen ajon, joten ajo sallitaan vain yksi kerrallaan
  // kaikkien instanssien kesken tietokannassa olevalla lukolla (vanha_tutu_migration_lock). Ajava instanssi päivittää
  // lukon heartbeatia; jos se kaatuu, lukko vapautuu itsestään kun heartbeat vanhenee.
  private val LockStaleAfterSeconds    = 120
  private val HeartbeatIntervalSeconds = 30

  private val migrationExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable =>
    val thread = new Thread(runnable, "vanha-tutu-migration")
    thread.setDaemon(true)
    thread
  }
  private val heartbeatExecutor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { runnable =>
    val thread = new Thread(runnable, "vanha-tutu-migration-heartbeat")
    thread.setDaemon(true)
    thread
  }

  /**
   * Käynnistää migraation taustasäikeessä ja palaa heti.
   *
   * @param key S3-avain migroitavalle XML-tiedostolle
   * @return Success(Unit) kun ajo on käynnistetty, Failure(IllegalArgumentException) jos key on virheellinen,
   *         Failure(MigrationAlreadyRunningException) jos migraatio on jo käynnissä millä tahansa instanssilla
   */
  def startMigrationInBackground(key: String): Try[Unit] = Try {
    if (key == null || key.trim.isEmpty) {
      throw new IllegalArgumentException("Migration key cannot be null or empty")
    }

    val lockOwner = UUID.randomUUID().toString
    if (!vanhaTutuMigrationRepository.tryAcquireMigrationLock(lockOwner, LockStaleAfterSeconds)) {
      LOG.warn(s"Migraatio on jo käynnissä, hylätään uusi ajo avaimella $key")
      throw new MigrationAlreadyRunningException("Migration is already running")
    }

    try {
      migrationExecutor.execute { () =>
        runMigrationHoldingLock(key, lockOwner)
      }
    } catch {
      case e: Throwable =>
        releaseLockQuietly(lockOwner)
        throw e
    }
  }

  private def runMigrationHoldingLock(key: String, lockOwner: String): Unit = {
    val heartbeat = heartbeatExecutor.scheduleWithFixedDelay(
      () => refreshLockQuietly(lockOwner),
      HeartbeatIntervalSeconds.toLong,
      HeartbeatIntervalSeconds.toLong,
      TimeUnit.SECONDS
    )

    try {
      orchestrateMigration(key) match {
        case Success(_)         => LOG.info(s"Migraatio valmistui onnistuneesti (key=$key)")
        case Failure(exception) => LOG.error(s"Migraatio epäonnistui (key=$key)", exception)
      }
    } catch {
      case e: Throwable => LOG.error(s"Migraatio päättyi odottamattomaan virheeseen (key=$key)", e)
    } finally {
      heartbeat.cancel(false)
      releaseLockQuietly(lockOwner)
    }
  }

  // Heartbeatin poikkeukset täytyy niellä, koska muuten ajastettu tehtävä lakkaisi ajautumasta.
  private def refreshLockQuietly(lockOwner: String): Unit =
    try {
      if (!vanhaTutuMigrationRepository.refreshMigrationLock(lockOwner)) {
        LOG.error("Migraatiolukko ei ole enää tämän ajon hallussa, toinen ajo on voinut käynnistyä")
      }
    } catch {
      case e: Exception => LOG.warn("Migraatiolukon heartbeatin päivitys epäonnistui", e)
    }

  private def releaseLockQuietly(lockOwner: String): Unit =
    try {
      vanhaTutuMigrationRepository.releaseMigrationLock(lockOwner)
    } catch {
      case e: Exception =>
        LOG.warn("Migraatiolukon vapautus epäonnistui, lukko vapautuu kun heartbeat vanhenee", e)
    }

  /**
   * Orkestroi koko migraatioprosessin annetulle tiedostolle.
   *
   * Käsittelee koko migraation elinkaaren:
   * - Validoi syöteparametrit
   * - Siivoaa olemassa olevat tiedot (idempotenssi)
   * - Hakee XML-tiedoston dokumenttipalvelusta
   * - Jakaa tiedoston paloihin stream-pohjaisesti
   * - Käsittelee palat yksitellen
   * - Siivoaa käsitellyt palat valmistumisen jälkeen
   *
   * @param key S3-avain tai dokumenttitunniste migroitavalle XML-tiedostolle
   * @return Success(Unit) jos migraatio onnistuu, Failure(exception) muuten
   * @throws IllegalArgumentException jos key on null tai tyhjä
   * @throws RuntimeException jos mikä tahansa migraation vaihe epäonnistuu
   */
  def orchestrateMigration(key: String): Try[Unit] = Try {
    // Input validation
    if (key == null || key.trim.isEmpty) {
      throw new IllegalArgumentException("Migration key cannot be null or empty")
    }

    cleanupExistingData() // Tulevaisuudessa voi olla kaksi eri XML tiedostoa yhden sijaan ja tämä pitää poistaa

    // XML File to chunks
    val fileEntity = fetchFile(key)
    logFileInfo(fileEntity)

    try {
      val chunkCount = splitFileIntoChunksAndStore(fileEntity.entity)

      // Update total chunks count for all chunks after they are created
      vanhaTutuMigrationRepository.updateTotalChunksForAllChunks(chunkCount)

      // Process XML chunks
      val maxChunks = chunkingConfig.getMaxChunks
      chunkProcessor.processMigrationChunksIndividually(maxChunks = maxChunks) match {
        case Success(totalCreated) =>
          LOG.info(s"Käsitelty onnistuneesti kaikki palat, luotu yhteensä $totalCreated tietuetta")
        case Failure(exception) =>
          LOG.error("Palojen käsittely epäonnistui", exception)
          throw exception
      }

      // Cleanup migration table after processing
      chunkProcessor.cleanupProcessedChunks() match {
        case Success(deletedCount) =>
          LOG.info(s"Siivottu $deletedCount käsiteltyä palaa")
        case Failure(exception) =>
          LOG.error("Käsiteltyjen palojen siivous epäonnistui", exception)
      }
    } catch {
      case e: Exception =>
        LOG.error("Virhe migraation käsittelyssä", e)
        throw e
    } finally {
      // Ensure resource cleanup even if reset() or other operations fail
      try {
        fileEntity.entity.close()
        LOG.debug("Tiedostoresurssi suljettu onnistuneesti")
      } catch {
        case e: Exception =>
          LOG.warn("Virhe tiedostoresurssin sulkemisessa", e)
      }
    }
  }

  private def cleanupExistingData(): Unit = {
    ErrorHandling.withErrorHandling("Olemassa olevien rivien poisto", LOG) {
      val deletedCount = vanhaTutuRepository.deleteAll
      LOG.info(s"Poistettu $deletedCount riviä vanha_tutu taulusta")

      val deletedChunks = vanhaTutuMigrationRepository.deleteAllChunks()
      LOG.info(s"Poistettu $deletedChunks chunkkia vanha_tutu_migration taulusta")
    }
  }

  private def fetchFile(fileKey: String) = {
    try {
      val fileEntity = dokumenttipalvelu.get(fileKey)
      LOG.info(
        s"Tiedosto haettu onnistuneesti: key=$fileKey, tiedosto=${fileEntity.fileName}, koko=${fileEntity.contentLength} tavua"
      )
      fileEntity
    } catch {
      case e: Exception =>
        LOG.error(s"Tiedoston haku epäonnistui: key=$fileKey", e)
        throw new RuntimeException(s"Tiedoston haku epäonnistui avaimella '$fileKey': ${e.getMessage}", e)
    }
  }

  private def logFileInfo(fileEntity: fi.vm.sade.valinta.dokumenttipalvelu.dto.ObjectEntity): Unit = {
    LOG.info(
      s"Tiedoston käsittely aloitettu: " +
        s"tiedosto=${fileEntity.fileName}, " +
        s"koko=${fileEntity.contentLength} tavua"
    )
  }

  private def splitFileIntoChunksAndStore(inputStream: java.io.InputStream): Int = {
    xmlChunker.splitXmlStreamIntoChunksAndStore(inputStream, storeChunk) match {
      case Success(chunkCount) =>
        LOG.info(s"XML jaettu $chunkCount palaan ja tallennettu tietokantaan")
        chunkCount
      case Failure(exception) =>
        LOG.error("XML-tiedoston jako paloihin ja tallentaminen epäonnistui", exception)
        throw exception
    }
  }

  private def storeChunk(chunkIndex: Int, totalChunks: Int, xmlChunk: String): Unit = {
    vanhaTutuMigrationRepository.createChunk(chunkIndex, totalChunks, xmlChunk) match {
      case scala.util.Success(chunkId) =>
        LOG.debug(s"Tallennettu pala $chunkIndex/$totalChunks id:llä: $chunkId")
      case scala.util.Failure(exception) =>
        LOG.error(s"Palan $chunkIndex tallennus epäonnistui", exception)
        throw exception
    }
  }

  def getMigrationStats: Try[Map[String, Any]] = Try {
    chunkProcessor.getProcessingStats().get
  }

  /**
   * Jatkaa keskeytynyttä migraatiota käsittelemällä jäljellä olevat palat.
   *
   * Hyödyllinen kun migraatio keskeytyy virheen takia ja halutaan jatkaa
   * siitä mihin jäätiin. Käsittelee vain käsittelemättömät palat.
   *
   * @return Success(luotuRivienMäärä) jos jatkaminen onnistuu, Failure(exception) muuten
   */
  def resumeMigration(): Try[Int] = Try {
    LOG.info("Jatketaan migraatiota käsittelemällä jäljellä olevat palat")
    val maxChunks = chunkingConfig.getMaxChunks
    chunkProcessor.processMigrationChunksIndividually(maxChunks = maxChunks) match {
      case Success(created) =>
        LOG.info(s"Migraatio jatkettu, luotu $created lisätietuetta")
        created
      case Failure(exception) =>
        LOG.error("Migraation jatkaminen epäonnistui", exception)
        throw exception
    }
  }
}

class MigrationAlreadyRunningException(message: String) extends RuntimeException(message)
