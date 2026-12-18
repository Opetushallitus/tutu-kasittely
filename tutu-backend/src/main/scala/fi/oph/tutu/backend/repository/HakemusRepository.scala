package fi.oph.tutu.backend.repository

import fi.oph.tutu.backend.domain.*
import org.json4s.jackson.Serialization
import org.slf4j.{Logger, LoggerFactory}
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.{Component, Repository}
import slick.dbio.DBIO
import slick.jdbc.GetResult
import slick.jdbc.PostgresProfile.api.*

import java.time.LocalDateTime
import java.util.UUID
import scala.util.{Failure, Success, Try}

@Component
@Repository
class HakemusRepository extends BaseResultHandlers {
  @Autowired
  val db: TutuDatabase = null

  val LOG: Logger = LoggerFactory.getLogger(classOf[HakemusRepository])

  implicit val getHakemusOidResult: GetResult[HakemusOid] =
    GetResult(r => HakemusOid(r.nextString()))

  implicit val getHakemusResult: GetResult[DbHakemus] = {
    GetResult(r =>
      DbHakemus(
        id = UUID.fromString(r.nextString()),
        hakemusOid = HakemusOid(r.nextString()),
        hakemusKoskee = r.nextInt(),
        formId = r.nextLong(),
        esittelijaId = r.nextStringOption().map(UUID.fromString),
        esittelijaOid = r.nextStringOption().map(UserOid(_)),
        asiakirjaId = r.nextStringOption().map(UUID.fromString),
        asiatunnus = r.nextStringOption(),
        kasittelyVaihe = KasittelyVaihe.fromString(r.nextString()),
        muokattu = Option(r.nextTimestamp()).map(_.toLocalDateTime),
        yhteistutkinto = r.nextBoolean(),
        lopullinenPaatosVastaavaEhdollinenAsiatunnus = r.nextStringOption(),
        lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUri = r.nextStringOption(),
        esittelijanHuomioita = r.nextStringOption(),
        muokkaaja = r.nextStringOption(),
        onkoPeruutettu = r.nextBoolean(),
        peruutusPvm = Option(r.nextTimestamp()).map(_.toLocalDateTime),
        peruutusLisatieto = r.nextStringOption(),
        viimeisinTaydennyspyyntoPvm = Option(r.nextTimestamp()).map(_.toLocalDateTime),
        saapumisPvm = Option(r.nextTimestamp()).map(_.toLocalDateTime),
        ataruHakemusMuokattu = Option(r.nextTimestamp()).map(_.toLocalDateTime),
        hakijaEtunimet = r.nextStringOption(),
        hakijaSukunimi = r.nextStringOption(),
        hakijaOid = r.nextStringOption().map(PersonOid(_)),
        esittelyPvm = Option(r.nextTimestamp()).map(_.toLocalDateTime),
        lausunnonMaaraaikaPvm = Option(r.nextTimestamp()).map(_.toLocalDateTime)
      )
    )
  }

  implicit val getMuuHakemusResult: GetResult[MuuHakemus] = {
    GetResult(r =>
      MuuHakemus(
        hakemusOid = r.nextString(),
        asiatunnus = r.nextStringOption(),
        hakijaEtunimet = r.nextStringOption(),
        hakijaSukunimi = r.nextStringOption()
      )
    )
  }

  implicit val getLopullinenPaatosSuoritetutToimenpiteetResult: GetResult[LopullinenPaatosSuoritetutToimenpiteet] = {
    GetResult(r =>
      LopullinenPaatosSuoritetutToimenpiteet(
        id = r.nextStringOption().map(UUID.fromString),
        hakemusId = r.nextStringOption().map(UUID.fromString),
        sopeutumisaika = r.nextStringOption().map(Serialization.read[SuoritetutToimenpiteetSopeutumisaika]),
        kelpoisuuskoe = r.nextStringOption().map(Serialization.read[SuoritetutToimenpiteetKelpoisuuskoe]),
        taydentavatOpinnot = r.nextStringOption().map(Serialization.read[SuoritetutToimenpiteetTaydentavatOpinnot]),
        luotu = r.nextTimestampOption().map(_.toLocalDateTime),
        luoja = r.nextStringOption(),
        muokattu = r.nextTimestampOption().map(_.toLocalDateTime),
        muokkaaja = r.nextStringOption()
      )
    )
  }

  /**
   * Tallentaa uuden hakemuksen (palauttaa DBIO-actionin transaktioita varten)
   *
   * @param hakemusOid
   *   hakemuspalvelun hakemuksen oid
   * @return
   *   DBIO action joka palauttaa tallennetun hakemuksen id:n
   */
  def tallennaHakemusAction(
    hakemusOid: HakemusOid,
    hakemusKoskee: Int,
    formId: Long,
    esittelijaId: Option[UUID],
    asiakirjaId: UUID,
    lopullinenPaatosVastaavaEhdollinenAsiatunnus: Option[String],
    lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUri: Option[String],
    luoja: String,
    saapumisPvm: Option[java.sql.Timestamp] = None,
    ataruHakemusMuokattu: Option[java.sql.Timestamp] = None,
    hakijaEtunimet: Option[String] = None,
    hakijaSukunimi: Option[String] = None,
    hakijaOid: Option[String] = None,
    viimeisinTaydennyspyyntoPvm: Option[java.sql.Timestamp] = None
  ): DBIO[UUID] =
    val hakemusOidString                                   = hakemusOid.toString
    val esittelijaIdOrNull                                 = esittelijaId.map(_.toString).orNull
    val lopullinenPaatosVastaavaEhdollinenAsiatunnusOrNull =
      lopullinenPaatosVastaavaEhdollinenAsiatunnus.orNull
    val lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUriOrNull =
      lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUri.orNull
    val saapumisPvmOrNull                 = saapumisPvm.orNull
    val ataruHakemusMuokattuOrNull        = ataruHakemusMuokattu.orNull
    val hakijaEtunimetOrNull              = hakijaEtunimet.orNull
    val hakijaSukunimiOrNull              = hakijaSukunimi.orNull
    val hakijaOidOrNull                   = hakijaOid.orNull
    val viimeisinTaydennyspyyntoPvmOrNull = viimeisinTaydennyspyyntoPvm.orNull

    sql"""
      INSERT INTO hakemus (hakemus_oid, hakemus_koskee, form_id, esittelija_id,
        asiakirja_id, lopullinen_paatos_ehdollisen_asiatunnus,
        lopullinen_paatos_tutkinnon_suoritus_maakoodiuri, luoja,
        saapumis_pvm, ataru_hakemus_muokattu, hakija_etunimet, hakija_sukunimi, hakija_oid,
        viimeisin_taydennyspyynto_paiva)
      VALUES ($hakemusOidString, $hakemusKoskee, $formId, $esittelijaIdOrNull::uuid, ${asiakirjaId.toString}::uuid,
        $lopullinenPaatosVastaavaEhdollinenAsiatunnusOrNull,
        $lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUriOrNull, $luoja,
        $saapumisPvmOrNull, $ataruHakemusMuokattuOrNull, $hakijaEtunimetOrNull, $hakijaSukunimiOrNull, $hakijaOidOrNull,
        $viimeisinTaydennyspyyntoPvmOrNull)
      RETURNING id
    """.as[UUID].head

  /**
   * Tallentaa uuden hakemuksen
   *
   * @param hakemusOid
   *   hakemuspalvelun hakemuksen oid
   * @return
   *   tallennetun hakemuksen id
   */
  def tallennaHakemus(
    hakemusOid: HakemusOid,
    hakemusKoskee: Int,
    formId: Long,
    esittelijaId: Option[UUID],
    asiakirjaId: UUID,
    lopullinenPaatosVastaavaEhdollinenAsiatunnus: Option[String],
    lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUri: Option[String],
    luoja: String
  ): UUID =
    try
      db.run(
        tallennaHakemusAction(
          hakemusOid,
          hakemusKoskee,
          formId,
          esittelijaId,
          asiakirjaId,
          lopullinenPaatosVastaavaEhdollinenAsiatunnus,
          lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUri,
          luoja
        ),
        "tallenna_hakemus"
      )
    catch {
      case e: Exception =>
        LOG.error(s"Hakemuksen tallennus epäonnistui: $e")
        throw new RuntimeException(
          s"Hakemuksen tallennus epäonnistui: ${e.getMessage}",
          e
        )
    }

  /**
   * Palauttaa yksittäisen hakemuksen
   *
   * @param asiatunnus
   * hakemuksen asiatunnus
   * @return
   * hakemuksen
   */
  def haeHakemusAsiatunnuksella(asiatunnus: String): Option[DbHakemus] = {
    try {
      db.run(
        sql"""
            SELECT
              h.id,
              h.hakemus_oid,
              h.hakemus_koskee,
              h.form_id,
              h.esittelija_id,
              e.esittelija_oid,
              h.asiakirja_id,
              h.asiatunnus,
              h.kasittely_vaihe,
              h.muokattu,
              h.yhteistutkinto,
              h.lopullinen_paatos_ehdollisen_asiatunnus,
              h.lopullinen_paatos_tutkinnon_suoritus_maakoodiuri,
              h.esittelijan_huomioita,
              h.muokkaaja,
              h.onko_peruutettu,
              h.peruutus_paiva,
              h.peruutus_lisatieto,
              h.viimeisin_taydennyspyynto_paiva,
              h.saapumis_pvm,
              h.ataru_hakemus_muokattu,
              h.hakija_etunimet,
              h.hakija_sukunimi,
              h.hakija_oid,
              h.esittely_pvm,
              CASE h.kasittely_vaihe
                WHEN 'OdottaaKHOLausuntoa' THEN (vt.valitus_kho #>> '{lausuntopyynto,maaraAikaPvm}')::timestamp
                WHEN 'OdottaaHaOLausuntoa' THEN (vt.valitus_hao #>> '{lausuntopyynto,maaraAikaPvm}')::timestamp
                ELSE NULL
              END AS lausunnon_maaraaika_pvm
            FROM
              hakemus h
            LEFT JOIN esittelija e on e.id = h.esittelija_id
            LEFT JOIN valitustiedot vt ON vt.hakemus_id = h.id
            WHERE
              h.asiatunnus = $asiatunnus
          """.as[DbHakemus].headOption,
        "hae_hakemus"
      )
    } catch {
      case e: Exception =>
        throw new RuntimeException(
          s"Hakemuksen haku epäonnistui: ${e.getMessage}",
          e
        )
    }
  }

  /**
   * Palauttaa yksittäisen hakemuksen
   *
   * @param hakemusOid
   * hakemuksen oid
   * @return
   * hakemuksen
   */
  def haeHakemus(hakemusOid: HakemusOid): Option[DbHakemus] = {
    try {
      db.run(
        sql"""
            SELECT
              h.id,
              h.hakemus_oid,
              h.hakemus_koskee,
              h.form_id,
              h.esittelija_id,
              e.esittelija_oid,
              h.asiakirja_id,
              h.asiatunnus,
              h.kasittely_vaihe,
              h.muokattu,
              h.yhteistutkinto,
              h.lopullinen_paatos_ehdollisen_asiatunnus,
              h.lopullinen_paatos_tutkinnon_suoritus_maakoodiuri,
              h.esittelijan_huomioita,
              h.muokkaaja,
              h.onko_peruutettu,
              h.peruutus_paiva,
              h.peruutus_lisatieto,
              h.viimeisin_taydennyspyynto_paiva,
              h.saapumis_pvm,
              h.ataru_hakemus_muokattu,
              h.hakija_etunimet,
              h.hakija_sukunimi,
              h.hakija_oid,
              h.esittely_pvm,
              CASE h.kasittely_vaihe
                WHEN 'OdottaaKHOLausuntoa' THEN (vt.valitus_kho #>> '{lausuntopyynto,maaraAikaPvm}')::timestamp
                WHEN 'OdottaaHaOLausuntoa' THEN (vt.valitus_hao #>> '{lausuntopyynto,maaraAikaPvm}')::timestamp
                ELSE NULL
              END AS lausunnon_maaraaika_pvm
            FROM
              hakemus h
            LEFT JOIN esittelija e on e.id = h.esittelija_id
            LEFT JOIN valitustiedot vt ON vt.hakemus_id = h.id
            WHERE
              h.hakemus_oid = ${hakemusOid.s}
          """.as[DbHakemus].headOption,
        "hae_hakemus"
      )
    } catch {
      case e: Exception =>
        throw new RuntimeException(
          s"Hakemuksen haku epäonnistui: ${e.getMessage}",
          e
        )
    }
  }

  /**
   * Päivittää hakemuksen kokonaan (PUT endpoint).
   * Korvaa kaikki käyttäjän muokattavat kentät.
   * NULL arvo pyynnössä -> NULL tietokantaan.
   *
   * @param hakemusOid
   * hakemuksen oid
   * @param hakemus
   * täysi hakemus-objekti
   * @param muokkaaja
   * muokkaajan oid
   * @return
   * tallennetun hakemuksen oid
   */
  def paivitaHakemus(
    hakemusOid: HakemusOid,
    hakemus: DbHakemus,
    muokkaaja: String
  ): HakemusOid = {
    val hakemusOidString                                   = hakemusOid.toString
    val esittelijaIdOrNull                                 = hakemus.esittelijaId.map(_.toString).orNull
    val asiakirjaIdOrNull                                  = hakemus.asiakirjaId.map(_.toString).orNull
    val asiatunnusOrNull                                   = hakemus.asiatunnus.orNull
    val hakemusKoskee                                      = hakemus.hakemusKoskee
    val yhteistutkinto                                     = hakemus.yhteistutkinto
    val kasittelyVaihe                                     = hakemus.kasittelyVaihe.toString
    val lopullinenPaatosVastaavaEhdollinenAsiatunnusOrNull =
      hakemus.lopullinenPaatosVastaavaEhdollinenAsiatunnus.orNull
    val lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUriOrNull =
      hakemus.lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUri.orNull
    val esittelijanHuomioita        = hakemus.esittelijanHuomioita
    val peruutettu                  = hakemus.onkoPeruutettu
    val peruutusPvm                 = hakemus.peruutusPvm.map(java.sql.Timestamp.valueOf).orNull
    val peruutusLisatieto           = hakemus.peruutusLisatieto
    val viimeisinTaydennyspyyntoPvm = hakemus.viimeisinTaydennyspyyntoPvm.map(java.sql.Timestamp.valueOf).orNull
    val formId                      = hakemus.formId
    val saapumisPvmOpt              = hakemus.saapumisPvm.map(java.sql.Timestamp.valueOf).orNull
    val ataruHakemusMuokattuOpt     = hakemus.ataruHakemusMuokattu.map(java.sql.Timestamp.valueOf).orNull
    val hakijaEtunimetOpt           = hakemus.hakijaEtunimet.orNull
    val hakijaSukunimiOpt           = hakemus.hakijaSukunimi.orNull
    val hakijaOidOpt                = hakemus.hakijaOid.map(_.toString).orNull

    try
      db.run(
        sql"""
        UPDATE hakemus
        SET
          hakemus_koskee = $hakemusKoskee,
          esittelija_id = $esittelijaIdOrNull::uuid,
          asiakirja_id = $asiakirjaIdOrNull::uuid,
          asiatunnus = $asiatunnusOrNull,
          muokkaaja = $muokkaaja,
          yhteistutkinto = $yhteistutkinto,
          kasittely_vaihe = $kasittelyVaihe,
          lopullinen_paatos_ehdollisen_asiatunnus = $lopullinenPaatosVastaavaEhdollinenAsiatunnusOrNull,
          lopullinen_paatos_tutkinnon_suoritus_maakoodiuri = $lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUriOrNull,
          esittelijan_huomioita = $esittelijanHuomioita,
          onko_peruutettu = $peruutettu,
          peruutus_paiva = $peruutusPvm,
          peruutus_lisatieto = $peruutusLisatieto,
          viimeisin_taydennyspyynto_paiva = $viimeisinTaydennyspyyntoPvm,
          form_id = $formId,
          saapumis_pvm =$saapumisPvmOpt,
          ataru_hakemus_muokattu = $ataruHakemusMuokattuOpt,
          hakija_etunimet = $hakijaEtunimetOpt,
          hakija_sukunimi = $hakijaSukunimiOpt,
          hakija_oid = $hakijaOidOpt
        WHERE hakemus_oid = $hakemusOidString
        RETURNING
          hakemus_oid
      """.as[HakemusOid].head,
        "paivita_taysi_hakemus"
      )
    catch {
      case e: Exception =>
        LOG.error(s"Hakemuksen täysi päivitys epäonnistui: $e")
        throw new RuntimeException(
          s"Hakemuksen täysi päivitys epäonnistui: ${e.getMessage}",
          e
        )
    }
  }

  private def paivitaAsiatunnus(hakemusOid: HakemusOid, asiatunnus: String, muokkaaja: String): DBIO[Int] =
    sqlu"""
      UPDATE hakemus
      SET asiatunnus = $asiatunnus, muokkaaja = $muokkaaja
      WHERE hakemus_oid = ${hakemusOid.toString}
    """

  def suoritaPaivitaAsiatunnus(hakemusOid: HakemusOid, asiatunnus: String, muokkaaja: String): Int = {
    Try {
      db.run(paivitaAsiatunnus(hakemusOid, asiatunnus, muokkaaja), "PaivitaAsiatunnus")
    } match {
      case Success(modified) => modified
      case Failure(e)        =>
        LOG.error(s"Virhe asiatunnuksen päivittämisessä: ${e.getMessage}", e)
        throw new RuntimeException(s"Virhe asiatunnuksen päivittämisessä: ${e.getMessage}", e)
    }
  }

  private def paivitaEsittelyPvm(hakemusOid: HakemusOid, esittelyPvm: LocalDateTime, muokkaaja: String): DBIO[Int] =
    val esittelyPvmValue = java.sql.Timestamp.valueOf(esittelyPvm)
    sqlu"""
      UPDATE hakemus
      SET esittely_pvm = $esittelyPvmValue, muokkaaja = $muokkaaja
      WHERE hakemus_oid = ${hakemusOid.toString}
    """

  def suoritaPaivitaEsittelyPvm(hakemusOid: HakemusOid, esittelyPvm: LocalDateTime, muokkaaja: String): Int = {
    Try {
      db.run(paivitaEsittelyPvm(hakemusOid, esittelyPvm, muokkaaja), "PaivitaEsittelyPvm")
    } match {
      case Success(modified) => modified
      case Failure(e)        =>
        LOG.error(s"Virhe esittelypäivän päivittämisessä: ${e.getMessage}", e)
        throw new RuntimeException(s"Virhe esittelypäivän päivittämisessä: ${e.getMessage}", e)
    }
  }

  def onkoHakemusOlemassa(hakemusOid: HakemusOid): Boolean =
    try {
      db.run(
        sql"""SELECT EXISTS (SELECT 1 FROM hakemus WHERE hakemus_oid = ${hakemusOid.s}) """.as[Boolean].head,
        "tarkista_hakemuksen_olemassaolo"
      )
    } catch {
      case e: Exception =>
        throw new RuntimeException(
          s"Hakemuksen olemassaolon tarkistus epäonnistui: ${e.getMessage}",
          e
        )
    }

  def hakemusIdToOid(hakemusId: UUID): Option[HakemusOid] = {
    try {
      db.run(
        sql"""
          SELECT hakemus_oid FROM hakemus WHERE  id = ${hakemusId.toString}::uuid
        """.as[HakemusOid].headOption,
        "hakemus_id_to_oid"
      )
    } catch {
      case e: Exception => None
    }
  }

  def haeMuutHakemukset(hakemusOid: HakemusOid, hakijaOids: Seq[PersonOid]): Seq[MuuHakemus] = {
    try {
      db.run(
        sql"""
             SELECT hakemus_oid, asiatunnus, hakija_etunimet, hakija_sukunimi FROM hakemus
             WHERE hakija_oid = ANY(${hakijaOids.map(_.s)})
             AND hakemus_oid != ${hakemusOid.s}
           """.as[MuuHakemus],
        "hae_muut_hakemukset"
      )
    } catch {
      case e: Exception =>
        throw new RuntimeException(
          s"Hakijan muiden hakemusten haku epäonnistui: ${e.getMessage}",
          e
        )
    }
  }

  private def serialisoiSuoritetutToimenpiteet(
    st: LopullinenPaatosSuoritetutToimenpiteet
  ): (String, String, String) =
    (
      Serialization.write(st.sopeutumisaika.getOrElse(SuoritetutToimenpiteetSopeutumisaika())),
      Serialization.write(st.kelpoisuuskoe.getOrElse(SuoritetutToimenpiteetKelpoisuuskoe())),
      Serialization.write(st.taydentavatOpinnot.getOrElse(SuoritetutToimenpiteetTaydentavatOpinnot()))
    )

  def tallennaSuoritetutToimenpiteetAction(
    hakemusId: UUID,
    suoritetutToimenpiteet: LopullinenPaatosSuoritetutToimenpiteet,
    luoja: String
  ): DBIO[LopullinenPaatosSuoritetutToimenpiteet] = {
    val (sopeutumisaika, kelpoisuuskoe, taydentavatOpinnot) = serialisoiSuoritetutToimenpiteet(suoritetutToimenpiteet)

    sql"""
          INSERT INTO lopullinen_paatos_suoritetut_toimenpiteet (
            hakemus_id,
            sopeutumisaika,
            kelpoisuuskoe,
            taydentavat_opinnot,
            luoja
          ) VALUES (
            ${hakemusId.toString}::uuid,
            $sopeutumisaika::jsonb,
            $kelpoisuuskoe::jsonb,
            $taydentavatOpinnot::jsonb,
            $luoja
          ) RETURNING id, hakemus_id, sopeutumisaika, kelpoisuuskoe, taydentavat_opinnot, luotu, luoja, muokattu, muokkaaja
        """.as[LopullinenPaatosSuoritetutToimenpiteet].head
  }

  def haeSuoritetutToimenpiteet(hakemusId: UUID): Option[LopullinenPaatosSuoritetutToimenpiteet] = {
    try {
      db.run(
        sql"""
          SELECT id, hakemus_id, sopeutumisaika, kelpoisuuskoe, taydentavat_opinnot, luotu, luoja, muokattu, muokkaaja
          FROM lopullinen_paatos_suoritetut_toimenpiteet
          WHERE hakemus_id = ${hakemusId.toString}::uuid
        """.as[LopullinenPaatosSuoritetutToimenpiteet].headOption,
        "hae_suoritetut_toimenpiteet"
      )
    } catch {
      case e: Exception =>
        LOG.error(s"Suoritettujen toimenpiteiden haku epäonnistui: $e")
        throw new RuntimeException(s"Suoritettujen toimenpiteiden haku epäonnistui: ${e.getMessage}", e)
    }
  }

  /**
   * Korvaa suoritetut toimenpiteet kokonaan. Luo rivin, jos sitä ei vielä ole.
   */
  def tallennaTaiPaivitaSuoritetutToimenpiteet(
    hakemusId: UUID,
    suoritetutToimenpiteet: LopullinenPaatosSuoritetutToimenpiteet,
    kayttaja: String
  ): LopullinenPaatosSuoritetutToimenpiteet = {
    val (sopeutumisaika, kelpoisuuskoe, taydentavatOpinnot) = serialisoiSuoritetutToimenpiteet(suoritetutToimenpiteet)
    try {
      db.run(
        sql"""
          INSERT INTO lopullinen_paatos_suoritetut_toimenpiteet (
            hakemus_id,
            sopeutumisaika,
            kelpoisuuskoe,
            taydentavat_opinnot,
            luoja
          ) VALUES (
            ${hakemusId.toString}::uuid,
            $sopeutumisaika::jsonb,
            $kelpoisuuskoe::jsonb,
            $taydentavatOpinnot::jsonb,
            $kayttaja
          )
          ON CONFLICT (hakemus_id) DO UPDATE SET
            sopeutumisaika = EXCLUDED.sopeutumisaika,
            kelpoisuuskoe = EXCLUDED.kelpoisuuskoe,
            taydentavat_opinnot = EXCLUDED.taydentavat_opinnot,
            muokkaaja = $kayttaja
          RETURNING id, hakemus_id, sopeutumisaika, kelpoisuuskoe, taydentavat_opinnot, luotu, luoja, muokattu, muokkaaja
        """.as[LopullinenPaatosSuoritetutToimenpiteet].head,
        "tallenna_tai_paivita_suoritetut_toimenpiteet"
      )
    } catch {
      case e: Exception =>
        LOG.error(s"Suoritettujen toimenpiteiden tallennus epäonnistui: $e")
        throw new RuntimeException(s"Suoritettujen toimenpiteiden tallennus epäonnistui: ${e.getMessage}", e)
    }
  }
}
