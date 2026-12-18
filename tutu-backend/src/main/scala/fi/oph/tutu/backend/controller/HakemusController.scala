package fi.oph.tutu.backend.controller

import com.fasterxml.jackson.databind.ObjectMapper
import fi.oph.tutu.backend.domain.*
import fi.oph.tutu.backend.service.*
import fi.oph.tutu.backend.utils.AuditOperation.*
import fi.oph.tutu.backend.utils.Utility.toIntOption
import fi.oph.tutu.backend.utils.{AuditLog, AuditUtil, ErrorMessageMapper, Utility}
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.{Content, Schema}
import io.swagger.v3.oas.annotations.responses.ApiResponse
import org.slf4j.{Logger, LoggerFactory}
import org.springframework.http.{HttpStatus, MediaType, ResponseEntity}
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

import java.time.LocalDateTime
import java.util.UUID
import java.util.regex.Pattern
import scala.util.{Failure, Success, Try}

@RestController
@RequestMapping(path = Array("api"))
@PreAuthorize("@authFacade.hasTutuAuthorities")
class HakemusController(
  hakemuspalveluService: HakemuspalveluService,
  hakemusService: HakemusService,
  userService: UserService,
  esittelijaService: EsittelijaService,
  onrService: OnrService,
  mapper: ObjectMapper,
  val auditLog: AuditLog
) {
  val LOG: Logger = LoggerFactory.getLogger(classOf[HakemusController])

  private val errorMessageMapper = new ErrorMessageMapper(mapper)

  private def haeNimet(hakemus: Hakemus): Hakemus =
    hakemus.copy(
      muokkaaja = esittelijaService.haeEsittelijaNimi(hakemus.muokkaaja)
    )

  @PostMapping(
    path = Array("ataru-hakemus"),
    consumes = Array(MediaType.APPLICATION_JSON_VALUE),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  @Operation(
    summary = "Luo uuden hakemuspalvelun hakemuksen",
    tags = Array("External"),
    description = "",
    requestBody = new io.swagger.v3.oas.annotations.parameters.RequestBody(
      content = Array(
        new Content(schema = new Schema(implementation = classOf[UusiAtaruHakemus]))
      )
    ),
    responses = Array(
      new ApiResponse(
        responseCode = "200",
        description = RESPONSE_200_DESCRIPTION,
        content = Array(
          new Content(schema = new Schema(implementation = classOf[UUID]))
        )
      ),
      new ApiResponse(
        responseCode = "400",
        description = RESPONSE_400_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "403",
        description = RESPONSE_403_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "500",
        description = RESPONSE_500_DESCRIPTION
      )
    )
  )
  def luoHakemus(
    @RequestBody hakemusBytes: Array[Byte],
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    try {
      var hakemus: UusiAtaruHakemus = null
      try hakemus = mapper.readValue(hakemusBytes, classOf[UusiAtaruHakemus])
      catch {
        case e: Exception =>
          LOG.error(s"Hakemuksen luonti epäonnistui: ${e.getMessage}")
          return errorMessageMapper.mapPlainErrorMessage(
            RESPONSE_400_DESCRIPTION,
            HttpStatus.BAD_REQUEST
          )
      }
      if (hakemus.hakemusOid.isValid) {
        if (!hakemusService.onkoHakemusJoOlemassa(hakemus.hakemusOid)) {
          val (hakemusId, paatos): (UUID, Paatos) = if (hakemus.onLopullinenPaatos) {
            hakemusService.luoLopullisenPaatoksenHakemus(hakemus)
          } else {
            val (hakemusId, perustelu, paatos) = hakemusService.tallennaAtaruHakemus(hakemus)
            auditLog.logCreate(
              auditLog.getUser(request),
              Map("perusteluId" -> perustelu.id.toString),
              CreatePerustelu,
              perustelu.toString
            )
            (hakemusId, paatos)
          }

          auditLog.logCreate(
            auditLog.getUser(request),
            Map("paatosId" -> paatos.id.toString),
            CreatePaatos,
            paatos.toString
          )
          auditLog.logCreate(
            auditLog.getUser(request),
            Map("hakemusId" -> hakemusId.toString),
            CreateHakemus,
            hakemus.toString
          )
          ResponseEntity.status(HttpStatus.OK).body(hakemusId)
        } else {
          ResponseEntity.status(HttpStatus.NO_CONTENT).body("")
        }
      } else {
        LOG.error(
          s"Hakemuksen luonti epäonnistui, virheellinen hakemusOid: ${hakemus.hakemusOid}"
        )
        errorMessageMapper.mapPlainErrorMessage(
          RESPONSE_400_DESCRIPTION,
          HttpStatus.BAD_REQUEST
        )
      }
    } catch {
      case e: Exception =>
        LOG.error(s"Hakemuksen luonti epäonnistui: ${e.getMessage}")
        errorMessageMapper.mapErrorMessage(e)
    }
  }

  @PutMapping(
    path = Array("hakemus-update/{hakemusOid}"),
    consumes = Array(MediaType.APPLICATION_JSON_VALUE),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  @Operation(
    summary = "Päivittää hakemuksen tiedot hakemuspalvelusta (hakemuspalvelun toimesta)",
    tags = Array("External"),
    requestBody = new io.swagger.v3.oas.annotations.parameters.RequestBody(
      content = Array(
        new Content(schema = new Schema(implementation = classOf[AtaruHakemusUpdate]))
      )
    ),
    responses = Array(
      new ApiResponse(
        responseCode = "200",
        description = RESPONSE_200_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "400",
        description = RESPONSE_400_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "403",
        description = RESPONSE_403_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "500",
        description = RESPONSE_500_DESCRIPTION
      )
    )
  )
  def paivitaHakemuksenTiedotAtarusta(
    @PathVariable("hakemusOid") hakemusOid: String,
    @RequestBody hakemusBytes: Array[Byte],
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    var hakemusUpdate: AtaruHakemusUpdate = null
    try hakemusUpdate = mapper.readValue(hakemusBytes, classOf[AtaruHakemusUpdate])
    catch {
      case e: Exception =>
        LOG.error(s"Atarun suorittama hakemuksen päivitys epäonnistui: ${e.getMessage}")
        return errorMessageMapper.mapPlainErrorMessage(
          RESPONSE_400_DESCRIPTION,
          HttpStatus.BAD_REQUEST
        )
    }
    Try {
      hakemusService.paivitaTiedotAtarusta(HakemusOid(hakemusOid), hakemusUpdate)
    } match {
      case Success(_) =>
        LOG.info(s"Vastaanotettu päivitys hakemukselle $hakemusOid atarusta")
        ResponseEntity.status(HttpStatus.OK).body("")
      case Failure(exception) =>
        LOG.error(s"Atarun suorittama hakemuksen päivitys epäonnistui, hakemusOid: $hakemusOid", exception)
        errorMessageMapper.mapErrorMessage(exception)
    }
  }

  @PutMapping(
    path = Array("state-change/{hakemusOid}"),
    consumes = Array(MediaType.APPLICATION_JSON_VALUE),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  @Operation(
    summary = "Päivittää hakemuksen tilan hakemuspalvelun tietojen mukaisesti",
    tags = Array("External"),
    requestBody = new io.swagger.v3.oas.annotations.parameters.RequestBody(
      content = Array(
        new Content(schema = new Schema(implementation = classOf[AtaruTilaPaivitys]))
      )
    ),
    responses = Array(
      new ApiResponse(
        responseCode = "200",
        description = RESPONSE_200_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "400",
        description = RESPONSE_400_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "403",
        description = RESPONSE_403_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "500",
        description = RESPONSE_500_DESCRIPTION
      )
    )
  )
  def paivitaHakemuksenTilaAtarusta(
    @RequestBody tilaBytes: Array[Byte],
    @PathVariable("hakemusOid") hakemusOid: String,
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    var tilaPaivitys: AtaruTilaPaivitys = null
    try tilaPaivitys = mapper.readValue(tilaBytes, classOf[AtaruTilaPaivitys])
    catch {
      case e: Exception =>
        LOG.error(s"Tilapäivitys atarusta epäonnistui: ${e.getMessage}")
        return errorMessageMapper.mapPlainErrorMessage(
          RESPONSE_400_DESCRIPTION,
          HttpStatus.BAD_REQUEST
        )
    }
    Try {
      hakemusService.paivitaKasittelyVaiheAtarusta(HakemusOid(hakemusOid), tilaPaivitys)
    } match {
      case Success(_) =>
        LOG.info(
          s"Vastaanotettu tilapäivitys hakemukselle ${hakemusOid} atarusta, tila ${tilaPaivitys.tila}, täydennyspyyntö-aikaleima ${tilaPaivitys.timestamp}"
        )
        ResponseEntity.status(HttpStatus.OK).body("")
      case Failure(exception) =>
        LOG.error(
          s"Hakemuksen tilapäivitys atarusta epäonnistui, hakemusOid: ${hakemusOid}, tila ${tilaPaivitys.tila}",
          exception
        )
        errorMessageMapper.mapErrorMessage(exception)
    }
  }

  @GetMapping(
    path = Array("hakemus/{hakemusOid}"),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  def haeHakemus(
    @PathVariable("hakemusOid") hakemusOid: String,
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    Try {
      hakemusService.haeHakemus(HakemusOid(hakemusOid))
    } match {
      case Success(value) =>
        value match {
          case None =>
            LOG.warn(s"Hakemusta ei löytynyt hakemusOid:illa: $hakemusOid")
            errorMessageMapper.mapPlainErrorMessage(
              "Hakemusta ei löytynyt",
              HttpStatus.NOT_FOUND
            )
          case Some(hakemus) =>
            auditLog.logRead("hakemus", hakemusOid, ReadHakemus, request)
            ResponseEntity
              .status(HttpStatus.OK)
              .body(mapper.writeValueAsString(haeNimet(hakemus)))
        }
      case Failure(exception) =>
        LOG.error(s"Hakemuksen haku epäonnistui, hakemusOid: $hakemusOid", exception)
        errorMessageMapper.mapErrorMessage(exception)
    }
  }

  @GetMapping(
    path = Array("hakemuslista"),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  def listaaHakemukset(
    @RequestParam(required = false) haku: String,
    @RequestParam(required = false) nayta: String,
    @RequestParam(required = false) hakemuskoskee: String,
    @RequestParam(required = false) esittelija: Array[String],
    @RequestParam(required = false) vaihe: String,
    @RequestParam(required = false, defaultValue = "") sort: String,
    @RequestParam(required = false, defaultValue = "1") page: Int,
    @RequestParam(required = false, defaultValue = "20") pagesize: Int,
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    Try {
      require(page >= 1, "page must be >= 1")
      require(pagesize >= 0 && pagesize <= 10000, "pagesize must be >= 0 and <= 10000")

      val sortParam = resolveSortParams(sort)
      val user      = userService.getEnrichedUserDetails(true)
      val userOids  = nayta match {
        case "omat" | null => Seq(user.userOid)
        case "kaikki"      =>
          Option(esittelija).map(_.toSeq).getOrElse(Seq.empty).map { oid =>
            require(UserOidValidator.isValid(oid), s"Virheellinen esittelija: $oid")
            oid
          }
        case _ => throw new IllegalArgumentException(s"Virheellinen nayta-parametri: $nayta")
      }

      hakemusService.haeHakemusLista(
        userOids,
        Option(haku),
        Option(hakemuskoskee),
        Option(vaihe),
        sortParam,
        page,
        pagesize
      )
    } match {
      case Success(hakemuslista) =>
        val params = mapper.writeValueAsString(
          Map(
            "nayta"         -> Option(nayta).getOrElse(""),
            "hakemuskoskee" -> Option(hakemuskoskee).getOrElse(""),
            "esittelija"    -> Option(esittelija).getOrElse(""),
            "vaihe"         -> Option(vaihe).getOrElse(""),
            "sort"          -> sort,
            "page"          -> page,
            "pagesize"      -> pagesize
          )
        )
        auditLog.logRead("hakemuslista", params, ReadHakemukset, request)
        val response = mapper.writeValueAsString(hakemuslista)
        ResponseEntity.status(HttpStatus.OK).body(response)
      case Failure(exception: IllegalArgumentException) =>
        LOG.error(s"Virheellinen parametri:", exception)
        errorMessageMapper.mapPlainErrorMessage(
          exception.getMessage,
          HttpStatus.BAD_REQUEST
        )
      case Failure(exception) =>
        LOG.error("Hakemuslistan haku epäonnistui", exception)
        errorMessageMapper.mapErrorMessage(exception)
    }
  }

  @GetMapping(
    path = Array("hakemus/haku"),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  def haeHakemuksetHaulla(
    @RequestParam(required = false, defaultValue = "") haku: String,
    @RequestParam(required = false, defaultValue = "kaikki") nakyma: String,
    @RequestParam(required = false, defaultValue = "1") page: Int,
    @RequestParam(required = false, defaultValue = "20") pagesize: Int,
    @RequestParam(required = false) suoritusmaa: Array[String],
    @RequestParam(required = false) paattymisVuosi: String,
    @RequestParam(required = false) todistusVuosi: String,
    @RequestParam(required = false) oppilaitos: String,
    @RequestParam(required = false) tutkinnonNimi: String,
    @RequestParam(required = false) paaAine: String,
    @RequestParam(required = false) kelpoisuus: String,
    @RequestParam(required = false) opetettavatAineet: Array[String],
    @RequestParam(required = false) ratkaisutyyppi: String,
    @RequestParam(required = false) paatostyyppi: String,
    @RequestParam(required = false) sovellettuLaki: String,
    @RequestParam(required = false) tutkinnonTaso: String,
    @RequestParam(required = false) kielteinen: String,
    @RequestParam(required = false) myonteinen: String,
    @RequestParam(required = false) esittelijaOid: String,
    @RequestParam(required = false) hakijanNimi: String,
    @RequestParam(required = false) asiatunnus: String,
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    Try {
      require(page >= 1, "page must be >= 1")
      require(pagesize >= 0 && pagesize <= 10000, "pagesize must be >= 0 and <= 10000")
      val hakuNakyma = HakemusNakyma.fromString(nakyma)
      val filters    = HakemusSearchFilters(
        suoritusmaa = Option(suoritusmaa).map(_.toSeq).getOrElse(Seq.empty).map { maakoodi =>
          require(Utility.isValidMaakoodiUri(maakoodi), s"Virheellinen maakoodi: $maakoodi")
          maakoodi
        },
        paattymisVuosi = Option(paattymisVuosi).filter(_.nonEmpty).flatMap(v => toIntOption(v, Some("paattymisVuosi"))),
        todistusVuosi = Option(todistusVuosi).filter(_.nonEmpty).flatMap(v => toIntOption(v, Some("todistusVuosi"))),
        oppilaitos = Option(oppilaitos).filter(_.nonEmpty),
        tutkinnonNimi = Option(tutkinnonNimi).filter(_.nonEmpty),
        paaAine = Option(paaAine).filter(_.nonEmpty),
        kelpoisuus = Option(kelpoisuus).filter(_.nonEmpty),
        opetettavatAineet = Option(opetettavatAineet).filter(_.nonEmpty).map(_.toSeq).getOrElse(Seq.empty),
        ratkaisutyyppi = Option(ratkaisutyyppi).filter(_.nonEmpty).flatMap(Ratkaisutyyppi.optionFromString),
        paatostyyppi = Option(paatostyyppi).filter(_.nonEmpty).flatMap(PaatosTyyppi.optionFromString),
        sovellettuLaki = Option(sovellettuLaki).filter(_.nonEmpty).flatMap(SovellettuLaki.optionFromString),
        tutkinnonTaso = Option(tutkinnonTaso).filter(_.nonEmpty).flatMap(TutkintoTaso.optionFromString),
        kielteinen = Option(kielteinen).filter(_.nonEmpty),
        myonteinen = Option(myonteinen).filter(_.nonEmpty),
        esittelijaOid = Option(esittelijaOid).filter(_.nonEmpty).map { oid =>
          require(UserOidValidator.isValid(oid), s"Virheellinen esittelijaOid: $oid")
          oid
        },
        hakijanNimi = Option(hakijanNimi).filter(_.nonEmpty),
        asiatunnus = Option(asiatunnus).filter(_.nonEmpty)
      )
      hakemusService.haeHakemuksetHaulla(haku, hakuNakyma, filters, page, pagesize)
    } match {
      case Success(hakemuslista) =>
        auditLog.logRead(
          "hakemus/haku",
          mapper.writeValueAsString(Map("haku" -> haku, "nakyma" -> nakyma)),
          ReadHakemukset,
          request
        )
        ResponseEntity.status(HttpStatus.OK).body(mapper.writeValueAsString(hakemuslista))
      case Failure(exception: IllegalArgumentException) =>
        LOG.error(s"Virheellinen hakuparametri:", exception)
        errorMessageMapper.mapPlainErrorMessage(exception.getMessage, HttpStatus.BAD_REQUEST)
      case Failure(exception) =>
        LOG.error(s"Hakemushaku epäonnistui, haku: $haku, nakyma: $nakyma, exception: $exception")
        errorMessageMapper.mapErrorMessage(exception)
    }
  }

  @PutMapping(
    path = Array("hakemus/{hakemusOid}"),
    consumes = Array(MediaType.APPLICATION_JSON_VALUE),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  @Operation(
    summary = "Tallentaa hakemuksen kokonaan (korvaa kaikki käyttäjän muokattavat kentät)",
    description = "PUT endpoint täydelle entiteetille. NULL arvo pyynnössä -> NULL tietokantaan.",
    requestBody = new io.swagger.v3.oas.annotations.parameters.RequestBody(
      content = Array(
        new Content(schema = new Schema(implementation = classOf[HakemusUpdateRequest]))
      )
    ),
    responses = Array(
      new ApiResponse(
        responseCode = "200",
        description = RESPONSE_200_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "400",
        description = RESPONSE_400_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "403",
        description = RESPONSE_403_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "500",
        description = RESPONSE_500_DESCRIPTION
      )
    )
  )
  def tallennaHakemus(
    @PathVariable("hakemusOid") hakemusOid: String,
    @RequestBody hakemusBytes: Array[Byte],
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] =
    try {
      val user                                       = userService.getEnrichedUserDetails(true)
      var hakemusUpdateRequest: HakemusUpdateRequest = null
      try hakemusUpdateRequest = mapper.readValue(hakemusBytes, classOf[HakemusUpdateRequest])
      catch {
        case e: Exception =>
          LOG.error(s"Hakemuksen tallennus epäonnistui: ${e.getMessage}", e)
          return errorMessageMapper.mapPlainErrorMessage(
            RESPONSE_400_DESCRIPTION,
            HttpStatus.BAD_REQUEST
          )
      }
      val vanhaHakemus = hakemusService.haeHakemus(HakemusOid(hakemusOid))
      hakemusService.tallennaHakemus(
        HakemusOid(hakemusOid),
        hakemusUpdateRequest,
        UserOid(user.userOid)
      )
      val uusiHakemus = hakemusService.haeHakemus(HakemusOid(hakemusOid))
      auditLog.logChanges(
        auditLog.getUser(request),
        Map("hakemusOid" -> hakemusOid),
        UpdateHakemus,
        AuditUtil.getChanges(
          vanhaHakemus.map(h => mapper.writeValueAsString(h)),
          uusiHakemus.map(h => mapper.writeValueAsString(h))
        )
      )
      ResponseEntity
        .status(HttpStatus.OK)
        .body(mapper.writeValueAsString(uusiHakemus.map(haeNimet)))
    } catch {
      case e: Exception =>
        LOG.error(s"Hakemuksen tallennus epäonnistui: ${e.getMessage}", e)
        errorMessageMapper.mapErrorMessage(e)
    }

  @PutMapping(
    path = Array("hakemus/{hakemusOid}/asiakirjat"),
    consumes = Array(MediaType.APPLICATION_JSON_VALUE),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  @Operation(
    summary = "Tallentaa hakemuksen asiakirjat",
    requestBody = new io.swagger.v3.oas.annotations.parameters.RequestBody(
      content = Array(
        new Content(schema = new Schema(implementation = classOf[Asiakirja]))
      )
    ),
    responses = Array(
      new ApiResponse(
        responseCode = "200",
        description = RESPONSE_200_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "400",
        description = RESPONSE_400_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "403",
        description = RESPONSE_403_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "500",
        description = RESPONSE_500_DESCRIPTION
      )
    )
  )
  def tallennaAsiakirjat(
    @PathVariable("hakemusOid") hakemusOid: String,
    @RequestBody asiakirjatBytes: Array[Byte],
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    try {
      val user                        = userService.getEnrichedUserDetails(true)
      var asiakirjaRequest: Asiakirja = null
      try asiakirjaRequest = mapper.readValue(asiakirjatBytes, classOf[Asiakirja])
      catch {
        case e: Exception =>
          LOG.error(s"Asiakirjojen tallennus epäonnistui: ${e.getMessage}", e)
          return errorMessageMapper.mapPlainErrorMessage(
            RESPONSE_400_DESCRIPTION,
            HttpStatus.BAD_REQUEST
          )
      }
      val vanhaAsiakirjat = hakemusService.haeAsiakirjat(HakemusOid(hakemusOid))
      hakemusService.tallennaAsiakirjat(
        HakemusOid(hakemusOid),
        asiakirjaRequest,
        UserOid(user.userOid)
      )
      val uusiAsiakirjat = hakemusService.haeAsiakirjat(HakemusOid(hakemusOid))
      auditLog.logChanges(
        auditLog.getUser(request),
        Map("hakemusOid" -> hakemusOid),
        UpdateAsiakirjat,
        AuditUtil.getChanges(
          vanhaAsiakirjat.map(h => mapper.writeValueAsString(h)),
          uusiAsiakirjat.map(h => mapper.writeValueAsString(h))
        )
      )
      ResponseEntity
        .status(HttpStatus.OK)
        .body(mapper.writeValueAsString(uusiAsiakirjat))
    } catch {
      case e: Exception =>
        LOG.error(s"Hakemuksen tallennus epäonnistui: ${e.getMessage}", e)
        errorMessageMapper.mapErrorMessage(e)
    }
  }

  @DeleteMapping(
    path = Array("hakemus/{hakemusOid}/asiakirjat/{asiakirjaId}")
  )
  @Operation(
    summary = "Poista pyydettava asiakirja",
    description = "DELETE endpoint pyydettavan asiakirjan poistamiselle.",
    responses = Array(
      new ApiResponse(
        responseCode = "204",
        description = RESPONSE_200_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "404",
        description = RESPONSE_404_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "403",
        description = RESPONSE_403_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "500",
        description = RESPONSE_500_DESCRIPTION
      )
    )
  )
  def poistaPyydettavaAsiakirja(
    @PathVariable("hakemusOid") hakemusOid: String,
    @PathVariable("asiakirjaId") asiakirjaId: String,
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    Try {
      hakemusService.poistaPyydettavaAsiakirja(UUID.fromString(asiakirjaId))
    } match {
      case Success(result) =>
        if (result == 0) {
          ResponseEntity.notFound().build()
        } else {
          auditLog.logChanges(
            auditLog.getUser(request),
            Map("hakemusOid" -> hakemusOid, "asiakirjaId" -> asiakirjaId),
            DeletePyydettavaAsiakirja,
            AuditUtil.getChanges(
              None,
              None
            )
          )
          ResponseEntity.noContent().build()
        }
      case Failure(e) =>
        LOG.error("Tutkinnon poistaminen epäonnistui", e)
        errorMessageMapper.mapErrorMessage(e)
    }
  }

  @GetMapping(
    path = Array("hakemus/{hakemusOid}/asiakirjat"),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  def haeAsiakirjat(
    @PathVariable("hakemusOid") hakemusOid: String,
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    Try {
      hakemusService.haeAsiakirjat(HakemusOid(hakemusOid))
    } match {
      case Success(result) =>
        result match {
          case None =>
            LOG.warn(s"Asiakirjoja ei löytynyt hakemusOid:lla: $hakemusOid")
            errorMessageMapper.mapPlainErrorMessage(
              "Asiakirjoja ei löytynyt",
              HttpStatus.NOT_FOUND
            )
          case Some(result) =>
            auditLog.logRead("hakemus/{hakemusOid}/asiakirjat", hakemusOid, ReadAsiakirjat, request)
            ResponseEntity.status(HttpStatus.OK).body(result)
        }
      case Failure(exception) =>
        LOG.error(s"Asiakirjojen haku epäonnistui, hakemusOid: $hakemusOid", exception)
        errorMessageMapper.mapErrorMessage(exception)
    }
  }

  @GetMapping(
    path = Array("liite/metadata/{hakemusOid}"),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  def haeLiitteidenTiedot(
    @PathVariable("hakemusOid") hakemusOid: String,
    @RequestParam("avaimet") avaimet: String,
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    Try {
      val avainLista = avaimet.split(",")
      hakemuspalveluService.haeLiitteidenTiedot(
        HakemusOid(hakemusOid),
        avainLista
      )
    } match {
      case Success(result) =>
        result match {
          case None =>
            LOG.warn(s"Liitteitä ei löytynyt avaimilla: $avaimet")
            errorMessageMapper.mapPlainErrorMessage(
              "Liitteitä ei löytynyt",
              HttpStatus.NOT_FOUND
            )
          case Some(metadata) =>
            auditLog.logRead("liite/metadata", avaimet, ReadLiitteenTiedot, request)
            ResponseEntity.status(HttpStatus.OK).body(metadata)
        }
      case Failure(exception) =>
        LOG.error(s"Liitteiden haku epäonnistui, avaimet: $avaimet", exception)
        errorMessageMapper.mapErrorMessage(exception)
    }
  }

  @GetMapping(
    path = Array("hakemus/{hakemusOid}/suoritetut-toimenpiteet"),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  def haeSuoritetutToimenpiteet(
    @PathVariable("hakemusOid") hakemusOid: String,
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    Try {
      hakemusService.haeSuoritetutToimenpiteet(HakemusOid(hakemusOid))
    } match {
      case Success(None) =>
        LOG.warn(s"Suoritettuja toimenpiteitä ei löytynyt hakemusOid:lla: $hakemusOid")
        errorMessageMapper.mapPlainErrorMessage("Suoritettuja toimenpiteitä ei löytynyt", HttpStatus.NOT_FOUND)
      case Success(Some(suoritetutToimenpiteet)) =>
        auditLog.logRead(
          "hakemus/{hakemusOid}/suoritetut-toimenpiteet",
          hakemusOid,
          ReadSuoritetutToimenpiteet,
          request
        )
        ResponseEntity.status(HttpStatus.OK).body(mapper.writeValueAsString(suoritetutToimenpiteet))
      case Failure(exception) =>
        LOG.error(s"Suoritettujen toimenpiteiden haku epäonnistui, hakemusOid: $hakemusOid", exception)
        errorMessageMapper.mapErrorMessage(exception)
    }
  }

  @PutMapping(
    path = Array("hakemus/{hakemusOid}/suoritetut-toimenpiteet"),
    consumes = Array(MediaType.APPLICATION_JSON_VALUE),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  @Operation(
    summary = "Tallentaa lopullisen päätöksen suoritetut toimenpiteet kokonaan",
    description = "PUT endpoint täydelle entiteetille. Luo tiedot, jos niitä ei vielä ole.",
    requestBody = new io.swagger.v3.oas.annotations.parameters.RequestBody(
      content = Array(
        new Content(schema = new Schema(implementation = classOf[LopullinenPaatosSuoritetutToimenpiteet]))
      )
    ),
    responses = Array(
      new ApiResponse(responseCode = "200", description = RESPONSE_200_DESCRIPTION),
      new ApiResponse(responseCode = "400", description = RESPONSE_400_DESCRIPTION),
      new ApiResponse(responseCode = "403", description = RESPONSE_403_DESCRIPTION),
      new ApiResponse(responseCode = "500", description = RESPONSE_500_DESCRIPTION)
    )
  )
  def tallennaSuoritetutToimenpiteet(
    @PathVariable("hakemusOid") hakemusOid: String,
    @RequestBody suoritetutToimenpiteetBytes: Array[Byte],
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    try {
      val user                                                           = userService.getEnrichedUserDetails(true)
      var suoritetutToimenpiteet: LopullinenPaatosSuoritetutToimenpiteet = null
      try
        suoritetutToimenpiteet =
          mapper.readValue(suoritetutToimenpiteetBytes, classOf[LopullinenPaatosSuoritetutToimenpiteet])
      catch {
        case e: Exception =>
          LOG.error(s"Suoritettujen toimenpiteiden tallennus epäonnistui: ${e.getMessage}", e)
          return errorMessageMapper.mapPlainErrorMessage(RESPONSE_400_DESCRIPTION, HttpStatus.BAD_REQUEST)
      }
      val vanhat = hakemusService.haeSuoritetutToimenpiteet(HakemusOid(hakemusOid))
      val uudet  = hakemusService.tallennaSuoritetutToimenpiteet(
        HakemusOid(hakemusOid),
        suoritetutToimenpiteet,
        UserOid(user.userOid)
      )
      auditLog.logChanges(
        auditLog.getUser(request),
        Map("hakemusOid" -> hakemusOid),
        UpdateSuoritetutToimenpiteet,
        AuditUtil.getChanges(
          vanhat.map(h => mapper.writeValueAsString(h)),
          Some(mapper.writeValueAsString(uudet))
        )
      )
      ResponseEntity.status(HttpStatus.OK).body(mapper.writeValueAsString(uudet))
    } catch {
      case e: Exception =>
        LOG.error(s"Suoritettujen toimenpiteiden tallennus epäonnistui: ${e.getMessage}", e)
        errorMessageMapper.mapErrorMessage(e)
    }
  }

  @PatchMapping(path = Array("hakemus/{hakemusOid}/asiatunnus"))
  @Operation(
    summary = "Päivittää hakemuksen asiatunnuksen",
    description = "PATCH endpoint asiatunnuksen asettamiselle",
    requestBody = new io.swagger.v3.oas.annotations.parameters.RequestBody(
      content = Array(
        new Content(schema = new Schema(implementation = classOf[AsiatunnusUpdateRequest]))
      )
    ),
    responses = Array(
      new ApiResponse(
        responseCode = "200",
        description = RESPONSE_200_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "404",
        description = RESPONSE_400_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "403",
        description = RESPONSE_403_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "500",
        description = RESPONSE_500_DESCRIPTION
      )
    )
  )
  def paivitaAsiatunnus(
    @PathVariable("hakemusOid") hakemusOid: String,
    @RequestBody asiatunnusBytes: Array[Byte],
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    try {
      val user = userService.getEnrichedUserDetails(true)

      val asiatunnusPattern = Pattern.compile("""OPH-\d+-\d{4}$""")

      val asiatunnusUpdateRequest: AsiatunnusUpdateRequest =
        mapper.readValue(asiatunnusBytes, classOf[AsiatunnusUpdateRequest])
      val asiatunnus = asiatunnusUpdateRequest.asiatunnus
      if (asiatunnusPattern.matcher(asiatunnus).matches) {
        Try {
          hakemusService.paivitaAsiatunnus(HakemusOid(hakemusOid), asiatunnus, user.userOid)
        } match {
          case Success(result) =>
            if (result == 0)
              errorMessageMapper.mapPlainErrorMessage("Hakemusta ei löytynyt", HttpStatus.NOT_FOUND)
            else {
              auditLog.logChanges(
                AuditLog.getUser(request),
                Map("asiatunnus" -> asiatunnus),
                UpdateAsiatunnus,
                AuditUtil.getChanges(None, Some(asiatunnus))
              )
              ResponseEntity.status(HttpStatus.NO_CONTENT).body("")
            }
          case Failure(exception) =>
            errorMessageMapper.mapErrorMessage(exception)
        }
      } else {
        errorMessageMapper.mapPlainErrorMessage("Virheellinen asiatunnus", HttpStatus.BAD_REQUEST)
      }
    } catch {
      case e: Exception =>
        LOG.error(s"Virhe asiatunnuksen päivittämisessä: ${e.getMessage}", e)
        errorMessageMapper.mapErrorMessage(e)
    }
  }

  @PatchMapping(path = Array("hakemus/{hakemusOid}/esittelypvm"))
  @Operation(
    summary = "Päivittää hakemuksen esittelypäivän",
    description = "PATCH endpoint esittelypäivän asettamiselle",
    requestBody = new io.swagger.v3.oas.annotations.parameters.RequestBody(
      content = Array(
        new Content(schema = new Schema(implementation = classOf[EsittelyPvmUpdateRequest]))
      )
    ),
    responses = Array(
      new ApiResponse(
        responseCode = "204",
        description = RESPONSE_200_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "400",
        description = RESPONSE_400_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "403",
        description = RESPONSE_403_DESCRIPTION
      ),
      new ApiResponse(
        responseCode = "500",
        description = RESPONSE_500_DESCRIPTION
      )
    )
  )
  def asetaEsittelypaiva(
    @PathVariable("hakemusOid") hakemusOid: String,
    @RequestBody esittelyPvmBytes: Array[Byte],
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    try {
      val user                                               = userService.getEnrichedUserDetails(true)
      var esittelyPvmUpdateRequest: EsittelyPvmUpdateRequest = null
      try esittelyPvmUpdateRequest = mapper.readValue(esittelyPvmBytes, classOf[EsittelyPvmUpdateRequest])
      catch {
        case e: Exception =>
          LOG.error(s"Esittelypäivän asettaminen epäonnistui: ${e.getMessage}", e)
          return errorMessageMapper.mapPlainErrorMessage(
            RESPONSE_400_DESCRIPTION,
            HttpStatus.BAD_REQUEST
          )
      }
      val esittelyPvmMaybe: Option[LocalDateTime] = esittelyPvmUpdateRequest.esittelyPvm
      val esittelyPvm: LocalDateTime              = esittelyPvmMaybe.getOrElse(LocalDateTime.now)

      Try {
        hakemusService.asetaEsittelypaiva(HakemusOid(hakemusOid), esittelyPvm, user.userOid)
      } match {
        case Success(result) =>
          if (result == 0)
            errorMessageMapper.mapPlainErrorMessage("Hakemusta ei löytynyt", HttpStatus.NOT_FOUND)
          else {
            auditLog.logChanges(
              AuditLog.getUser(request),
              Map("esittelyPvm" -> esittelyPvm.toString),
              UpdateEsittelyPvm,
              AuditUtil.getChanges(None, Some(esittelyPvm.toString))
            )
            ResponseEntity.noContent().build()
          }
        case Failure(exception) =>
          errorMessageMapper.mapErrorMessage(exception)
      }
    } catch {
      case e: Exception =>
        LOG.error(s"Virhe esittelypäivän asettamisessa: ${e.getMessage}", e)
        errorMessageMapper.mapErrorMessage(e)
    }
  }

  @GetMapping(
    path = Array("hakemus/{hakemusOid}/muut/"),
    produces = Array(MediaType.APPLICATION_JSON_VALUE)
  )
  def haeMuutHakemukset(
    @PathVariable("hakemusOid") hakemusOid: String,
    request: jakarta.servlet.http.HttpServletRequest
  ): ResponseEntity[Any] = {
    Try {
      hakemusService.haeMuutHakemukset(HakemusOid(hakemusOid))
    } match {
      case Success(result) =>
        auditLog.logRead("hakemus/{hakemusOid}/muut/", hakemusOid, ReadMuutHakemukset, request)
        ResponseEntity.ok().body(result)
      case Failure(exception) =>
        LOG.error(s"Virhe hakijan muiden hakemusten hakemisessa: ${exception.getMessage}", exception)
        errorMessageMapper.mapErrorMessage(exception)
    }
  }
}
