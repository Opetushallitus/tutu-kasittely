package fi.oph.tutu.backend.controller

import fi.oph.tutu.backend.IntegrationTestBase
import fi.oph.tutu.backend.domain.*
import fi.oph.tutu.backend.fixture.createTutkinnotFixture
import fi.oph.tutu.backend.security.SecurityConstants
import fi.oph.tutu.backend.service.*
import fi.oph.tutu.backend.utils.Constants.ATARU_SERVICE
import fi.oph.tutu.backend.utils.Utility.toLocalDateTime
import fi.oph.tutu.backend.utils.{AuditLog, AuditOperation}
import org.hamcrest.CustomMatcher
import org.hamcrest.Matchers.hasItems
import org.junit.jupiter.api.*
import org.junit.jupiter.api.Assertions.{assertEquals, assertFalse, assertTrue}
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.`override`.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.test.web.servlet.setup.{DefaultMockMvcBuilder, MockMvcBuilders, MockMvcConfigurer}
import org.springframework.web.context.WebApplicationContext

import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import java.util.UUID

@AutoConfigureMockMvc
@TestInstance(Lifecycle.PER_CLASS)
@ActiveProfiles(Array("test"))
@TestMethodOrder(classOf[OrderAnnotation])
class HakemusControllerTest extends IntegrationTestBase {

  @Autowired
  private val context: WebApplicationContext = null
  private var mockMvc: MockMvc               = null

  @MockitoBean
  var auditLog: AuditLog = _

  @MockitoBean
  var userService: UserService = _

  @MockitoBean
  var mockOnrService: OnrService = _

  @Autowired
  var hakemusService: HakemusService = _

  final val esittelijaOidString = "1.2.246.562.24.00000006666"
  final val muokkaajaOidString  = "1.2.246.562.24.00000000003"

  // Asiakirja on pakollinen hakemuksen päivityspyynnössä
  val asiakirjaJson = """{
            "apHakemus": false,
            "suostumusVahvistamiselleSaatu": false,
            "pyydettavatAsiakirjat" : [ {
              "asiakirjanTyyppi" : "tutkintotodistustenjaljennokset"
            }, {
              "asiakirjanTyyppi" : "tyotodistukset"
            } ],
            "asiakirjamallitTutkinnoista" : {
              "ece" : {
                "lahde" : "ece",
                "vastaavuus" : true,
                "kuvaus" : "Jotain kuvausta"
              },
              "aacrao" : {
                "lahde" : "aacrao",
                "vastaavuus" : false,
                "kuvaus" : "Jotain muuta kuvausta"
              }
            }
          }"""

  val dummyUserAgent         = "User-Agent"
  val dummyUserAgentValue    = "DummyAgent/1.0"
  val xffOriginalHeaderName  = "XFF_ORIGINAL"
  val xffOriginalHeaderValue = "127.0.0.1"

  var esittelija: Option[DbEsittelija] = None
  var maakoodi: Option[DbMaakoodi]     = None
  var maakoodi2: Option[DbMaakoodi]    = None

  @BeforeAll def setup(): Unit = {
    val configurer: MockMvcConfigurer =
      SecurityMockMvcConfigurers.springSecurity()
    val intermediate: DefaultMockMvcBuilder =
      MockMvcBuilders.webAppContextSetup(context).apply(configurer)
    mockMvc = intermediate.build()

    esittelija = esittelijaRepository.insertEsittelija(UserOid(esittelijaOidString), "testi", "Esko", "Esittelijä")
    esittelijaRepository.insertEsittelija(UserOid(muokkaajaOidString), "testi", "Mikko", "Muokkaaja")

    maakoodi = maakoodiRepository.upsertMaakoodi(
      "maatjavaltiot2_752",
      "Ruotsi",
      "Sverige",
      "Sweden",
      "testi",
      Some(esittelija.get.esittelijaId)
    )
    maakoodi2 = maakoodiRepository.upsertMaakoodi(
      "maatjavaltiot2_834",
      "Tansania",
      "Tanzania",
      "Tarzania",
      "testi",
      Some(esittelija.get.esittelijaId)
    )
  }

  @BeforeEach
  def setupTest(): Unit = {
    when(perustelumuistioService.paivitaPerustelumuistio(any[HakemusOid], any[String]))
      .thenReturn(CompletableFuture.completedFuture(None))
    when(perustelumuistioService.paivitaPerustelumuistio(any[UUID], any[String]))
      .thenReturn(CompletableFuture.completedFuture(None))

    when(mockOnrService.haeAsiointikieli(any[String]))
      .thenReturn(Right("fi"))

    when(mockOnrService.haeHenkilo(esittelijaOidString))
      .thenReturn(
        Right(
          OnrUser(
            oidHenkilo = esittelijaOidString,
            kutsumanimi = "Esko",
            sukunimi = "Esittelijä",
            kansalaisuus = Seq(KansalaisuusKoodi("123")),
            hetu = Some("010170-789X"),
            yhteystiedotRyhma = Seq(),
            yksiloityVTJ = false
          )
        )
      )
  }

  @Test
  @WithMockUser(
    value = esittelijaOidString,
    authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)
  )
  def haeHakemusValidRequestReturns404WhenAtaruHakemusNotFound(): Unit = {
    when(
      hakemuspalveluService.haeHakemus(HakemusOid("1.2.246.562.11.00000000000002354670"))
    ).thenReturn(Left(NotFoundException()))

    mockMvc
      .perform(
        get("/tutu-backend/api/hakemus/1.2.246.562.11.00000000000002354670")
      )
      .andExpect(status().isNotFound)
      .andExpect(content().contentType(MediaType.valueOf("text/plain; charset=UTF-8")))
      .andExpect(
        content().json(
          """{"message":"Hakemusta ei löytynyt"}"""
        )
      )
  }

  @Test
  @WithMockUser(
    value = muokkaajaOidString,
    authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)
  )
  def paivitaHakemusMalformedJsonReturns400(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(
          userOid = muokkaajaOidString,
          authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)
        )
      )

    val hakemusOid  = "1.2.246.562.11.00000000000000006666"
    val requestJson = """{"invalid json structure"""

    mockMvc
      .perform(
        put(s"/tutu-backend/api/hakemus/$hakemusOid")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
      )
      .andExpect(status().isBadRequest)
  }

  @Test
  @Order(1)
  @WithMockUser(
    value = esittelijaOidString,
    authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)
  )
  def haeHakemuslistaReturns200AndArrayOfHakemusListItems(): Unit = {
    initAtaruHakemusRequests()
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )
    when(ataruHakemusParser.parseTutkinto1MaakoodiUri(any())).thenReturn(Some("maatjavaltiot2_834"))

    // Ylikirjoita eri hakijat
    when(hakemuspalveluService.haeHakemus(eqTo(HakemusOid("1.2.246.562.11.00000000000000006665"))))
      .thenReturn(Right(loadJson("ataruHakemus6665.json")))
    when(hakemuspalveluService.haeHakemus(eqTo(HakemusOid("1.2.246.562.11.00000000000000006666"))))
      .thenReturn(Right(loadJson("ataruHakemus6666.json")))
    when(hakemuspalveluService.haeHakemus(eqTo(HakemusOid("1.2.246.562.11.00000000000000006668"))))
      .thenReturn(Right(loadJson("ataruHakemus6668.json")))

    val saapumisPvmStr     = "2025-05-14T10:59:47.597Z"
    val saapumisPvmStr6665 = "2025-05-14T11:06:38.273Z"
    val expectedResult     = s"""{"items": [{
                                "asiatunnus" : null,
                                "hakija" : {"etunimet": "Testi Neljäs", "sukunimi": "Hakija"},
                                "saapumisPvm" : "$saapumisPvmStr",
                                "hakemusOid" : "1.2.246.562.11.00000000000000006668",
                                "hakemusKoskee" : 0,
                                "esittelijaOid" : "1.2.246.562.24.00000006666",
                                "esittelijaKutsumanimi": "Esko",
                                "esittelijaSukunimi": "Esittelijä",
                                "kasittelyVaihe": "AlkukasittelyKesken"
                              }, {
                                "asiatunnus" : null,
                                "hakija" : {"etunimet": "Testi", "sukunimi": "Hakija"},
                                "saapumisPvm" : "$saapumisPvmStr6665",
                                "hakemusOid" : "1.2.246.562.11.00000000000000006665",
                                "hakemusKoskee" : 0,
                                "esittelijaOid" : "1.2.246.562.24.00000006666",
                                "esittelijaKutsumanimi": "Esko",
                                "esittelijaSukunimi": "Esittelijä",
                                "kasittelyVaihe": "AlkukasittelyKesken"
                              }, {
                                "asiatunnus" : null,
                                "hakija" : {"etunimet": "Testi Toka", "sukunimi": "Hakija"},
                                "saapumisPvm" : "$saapumisPvmStr",
                                "hakemusOid" : "1.2.246.562.11.00000000000000006666",
                                "hakemusKoskee" : 1,
                                "esittelijaOid" : "1.2.246.562.24.00000006666",
                                "esittelijaKutsumanimi": "Esko",
                                "esittelijaSukunimi": "Esittelijä",
                                "kasittelyVaihe": "AlkukasittelyKesken"
                              }, {
                                "asiatunnus" : null,
                                "hakija" : {"etunimet": "Testi Kolmas", "sukunimi": "Hakija"},
                                "saapumisPvm" : "$saapumisPvmStr",
                                "hakemusOid" : "1.2.246.562.11.00000000000000006667",
                                "hakemusKoskee" : 1,
                                "esittelijaOid" : "1.2.246.562.24.00000006666",
                                "esittelijaKutsumanimi": "Esko",
                                "esittelijaSukunimi": "Esittelijä",
                                "kasittelyVaihe": "AlkukasittelyKesken"
                              }], "totalCount": 4, "page": 1, "pageSize": 20, "totalPages": 1}"""

    when(ataruHakemusParser.onkoApHakemus(any()))
      .thenReturn(None)
      .thenReturn(Some(false))
      .thenReturn(Some(false))
      .thenReturn(None)
    hakemusService.tallennaAtaruHakemus(UusiAtaruHakemus(HakemusOid("1.2.246.562.11.00000000000000006665"), 0))
    hakemusService.tallennaAtaruHakemus(UusiAtaruHakemus(HakemusOid("1.2.246.562.11.00000000000000006666"), 1))
    hakemusService.tallennaAtaruHakemus(UusiAtaruHakemus(HakemusOid("1.2.246.562.11.00000000000000006667"), 1))
    hakemusService.tallennaAtaruHakemus(UusiAtaruHakemus(HakemusOid("1.2.246.562.11.00000000000000006668"), 0))
    mockMvc
      .perform(
        get("/tutu-backend/api/hakemuslista")
      )
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(content().json(expectedResult))
    verify(auditLog, times(1)).logRead(any(), any(), eqTo(AuditOperation.ReadHakemukset), any())
  }

  @Test
  @Order(2)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemusValidRequestReturns200(): Unit = {
    val virkailijaOid = UserOid("1.2.246.562.24.00000006666")
    val hakemusOid    = HakemusOid("1.2.246.562.11.00000000000000006667")
    val asiakirjaId   = addAsiakirjaStuffToHakemus(virkailijaOid)
    val dbHakemus     = hakemusRepository.haeHakemus(hakemusOid).get
    hakemusRepository.paivitaHakemus(
      hakemusOid,
      dbHakemus.copy(asiakirjaId = Some(asiakirjaId)),
      virkailijaOid.toString
    )
    initAtaruHakemusRequests()

    val expectedResult = s"""{
                                "hakemusOid": "1.2.246.562.11.00000000000000006667",
                                "hakija": {
                                  "etunimet": "Testi Kolmas",
                                  "kutsumanimi": "Tatu",
                                  "sukunimi": "Hakija",
                                  "kansalaisuus": [{
                                    "fi": "Suomi",
                                    "sv": "Finland",
                                    "en": "Finland"
                                  }],
                                  "asuinmaa": {"fi": "Suomi", "sv": "Finland", "en": "Finland"},
                                  "kotikunta": {
                                    "fi": "Kajaani",
                                    "sv": "Kajana",
                                    "en": "Kanada"
                                  },
                                  "hetu": "180462-9981",
                                  "syntymaaika": "18.04.1962",
                                  "matkapuhelin": "+3584411222333",
                                  "katuosoite": "Sillitie 1",
                                  "postinumero": "00800",
                                  "postitoimipaikka": "HELSINKI",
                                  "sahkopostiosoite": "patu.kuusinen@riibasu.fi"
                                },
                                "asiatunnus": null,
                                "yhteistutkinto": false,
                                "saapumisPvm": "2025-05-14T10:59:47.597Z",
                                "esittelyPvm": null,
                                "paatosPvm": null,
                                "esittelijaOid": 1.2.246.562.24.00000006666,
                                "ataruHakemuksenTila": "KasittelyMaksettu",
                                "kasittelyVaihe": "AlkukasittelyKesken",
                                "muutosHistoria": [],
                                "taydennyspyyntoLahetetty": null,
                                "asiakirja": {
                                  "apHakemus": false,
                                  "suostumusVahvistamiselleSaatu": false,
                                  "pyydettavatAsiakirjat" : [ {
                                    "asiakirjanTyyppi" : "tutkintotodistustenjaljennokset"
                                  }, {
                                    "asiakirjanTyyppi" : "tyotodistukset"
                                  } ],
                                  "asiakirjamallitTutkinnoista" : {
                                    "ece" : {
                                      "lahde" : "ece",
                                      "vastaavuus" : true,
                                      "kuvaus" : "Jotain kuvausta"
                                    },
                                    "aacrao" : {
                                      "lahde" : "aacrao",
                                      "vastaavuus" : false,
                                      "kuvaus" : "Jotain muuta kuvausta"
                                    }
                                  }
                                },
                                "liitteidenTilat" : [ {
                                  "attachment" : "88d627a1-47d9-4bb2-aad2-16384a900352",
                                  "state" : "checked",
                                  "hakukohde" : "form",
                                  "updateTime" : "2025-12-17T09:30:00.000Z"
                                }, {
                                  "attachment" : "063912dd-2e57-4e69-a42c-35ff73d8953d",
                                  "state" : "not-checked",
                                  "hakukohde" : "form",
                                  "updateTime" : null
                                } ]
                              }"""

    mockMvc
      .perform(
        get("/tutu-backend/api/hakemus/1.2.246.562.11.00000000000000006667")
      )
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(content().json(expectedResult))

    verify(auditLog, times(1)).logRead(any(), any(), eqTo(AuditOperation.ReadHakemus), any())
  }

  @Test
  @Order(3)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuslistaReturns200AndArrayOfHakemusListItemsWithNaytaAndHakemuskoskeeQueryParameters(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )
    val hakemus     = hakemusRepository.haeHakemus(HakemusOid("1.2.246.562.11.00000000000000006667")).get
    val asiakirjaId = hakemus.asiakirjaId.get
    val asiakirja   = asiakirjaRepository.haeAsiakirjaTiedot(asiakirjaId).get
    asiakirjaRepository.paivitaAsiakirjaTiedot(
      asiakirjaId,
      new Asiakirja(asiakirja.copy(apHakemus = Some(true)), Seq.empty, Map.empty),
      UserOid(esittelijaOidString)
    )

    val expectedResult = s"""{"items": [{
                                "asiatunnus" : null,
                                "hakija" : {"etunimet": "Testi Kolmas", "sukunimi": "Hakija"},
                                "saapumisPvm" : "2025-05-14T10:59:47.597Z",
                                "hakemusOid" : "1.2.246.562.11.00000000000000006667",
                                "hakemusKoskee" : 1,
                                "apHakemus": true,
                                "esittelijaOid" : "1.2.246.562.24.00000006666",
                                "esittelijaKutsumanimi": "Esko",
                                "esittelijaSukunimi": "Esittelijä",
                                "kasittelyVaihe": "AlkukasittelyKesken",
                                "taydennyspyyntoLahetetty": null
                              }], "totalCount": 1, "page": 1, "pageSize": 20, "totalPages": 1}"""

    mockMvc
      .perform(
        get("/tutu-backend/api/hakemuslista?nayta=omat&hakemuskoskee=4")
      )
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(content().json(expectedResult))
    verify(auditLog, times(1)).logRead(any(), any(), eqTo(AuditOperation.ReadHakemukset), any())
  }

  @Test
  @Order(4)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeLiitteidenTiedotReturns200(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )
    when(hakemuspalveluService.haeLiitteidenTiedot(any[HakemusOid], any[Array[String]]))
      .thenReturn(Some("""[]"""))

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006667")

    mockMvc
      .perform(
        get(s"/tutu-backend/api/liite/metadata/${hakemusOid.toString}?avaimet=key1,key2")
      )
      .andExpect(status().isOk)
      .andExpect(content().string("[]"))

    verify(auditLog, times(1)).logRead(any(), any(), eqTo(AuditOperation.ReadLiitteenTiedot), any())
  }

  @Test
  @Order(6)
  @WithMockUser(
    value = muokkaajaOidString,
    authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)
  )
  def paivitaHakemusTimestampWithMillisReturns200(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(
          userOid = muokkaajaOidString,
          authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)
        )
      )
    initAtaruHakemusRequests("ataruHakemus6666.json")
    when(ataruHakemusParser.parseHakemusKoskee(any[Content])).thenReturn(0)

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006668")

    // Testataan että frontend toISOString()-muoto deserialisoidaan oikein.
    val requestJson =
      s"""{"peruutusPvm": "2026-04-01T21:00:00.000Z", "onkoPeruutettu": true,
          "asiakirja": $asiakirjaJson}"""

    mockMvc
      .perform(
        put(s"/tutu-backend/api/hakemus/$hakemusOid")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
      )
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.peruutusPvm").value("2026-04-01T21:00:00.000Z"))
  }

  @Test
  @Order(6)
  @WithMockUser(
    value = muokkaajaOidString,
    authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)
  )
  def peruutuksenPoistaminenTyhjentaaPeruutustiedot(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(
          userOid = muokkaajaOidString,
          authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)
        )
      )
    initAtaruHakemusRequests("ataruHakemus6666.json")
    when(ataruHakemusParser.parseHakemusKoskee(any[Content])).thenReturn(0)

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006668")
    val hakemusId  = hakemusRepository.haeHakemus(hakemusOid).get.id

    def paivitaPeruutus(requestJson: String): Unit =
      mockMvc
        .perform(
          put(s"/tutu-backend/api/hakemus/$hakemusOid")
            .`with`(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestJson)
        )
        .andExpect(status().isOk)

    paivitaPeruutus(
      s"""{"onkoPeruutettu": true, "peruutusPvm": "2026-04-01T21:00:00.000Z",
          "peruutusLisatieto": "Hakija peruutti", "asiakirja": $asiakirjaJson}"""
    )
    assertEquals(Ratkaisutyyppi.PeruutusTaiRaukeaminen, paatosRepository.haePaatos(hakemusId).get.ratkaisutyyppi.get)

    // Peruutuksen poisto tyhjentää päivämäärän ja lisätiedon, vaikka frontend lähettäisi vanhat arvot
    paivitaPeruutus(
      s"""{"onkoPeruutettu": false, "peruutusPvm": "2026-04-01T21:00:00.000Z",
          "peruutusLisatieto": "Hakija peruutti", "asiakirja": $asiakirjaJson}"""
    )

    val paivitettyHakemus = hakemusRepository.haeHakemus(hakemusOid).get
    assertFalse(paivitettyHakemus.onkoPeruutettu)
    assertEquals(None, paivitettyHakemus.peruutusPvm)
    assertEquals(None, paivitettyHakemus.peruutusLisatieto)
    assertEquals(None, paatosRepository.haePaatos(hakemusId).get.ratkaisutyyppi)
  }

  @Test
  @Order(7)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def paivitaAsiatunnusReturns204(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )
    initAtaruHakemusRequests()
    when(ataruHakemusParser.parseTutkinto1MaakoodiUri(any())).thenReturn(Some("maatjavaltiot2_834"))

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006667")

    val requestJson = """{"asiatunnus": "OPH-4321-2025"}"""

    mockMvc
      .perform(
        patch(s"/tutu-backend/api/hakemus/${hakemusOid.toString}/asiatunnus")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
          .header(dummyUserAgent, dummyUserAgentValue)
          .header(xffOriginalHeaderName, xffOriginalHeaderValue)
      )
      .andExpect(status().isNoContent)

    verify(auditLog, times(1)).logChanges(any(), any(), eqTo(AuditOperation.UpdateAsiatunnus), any())

    mockMvc
      .perform(
        get(s"/tutu-backend/api/hakemus/${hakemusOid.toString}")
      )
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(jsonPath("$.asiatunnus").value("OPH-4321-2025"))
  }

  @Test
  @Order(5)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def paivitaAsiatunnusReturns400(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006667")

    val requestJson = """{"asiatunnus": "ei toimi"}"""

    mockMvc
      .perform(
        patch(s"/tutu-backend/api/hakemus/${hakemusOid.toString}/asiatunnus")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
          .header(dummyUserAgent, dummyUserAgentValue)
          .header(xffOriginalHeaderName, xffOriginalHeaderValue)
      )
      .andExpect(status().isBadRequest)
  }

  @Test
  @Order(6)
  @WithMockUser(value = esittelijaOidString, authorities = Array("ROLE_APP_TUTU_NADA"))
  def paivitaAsiatunnusReturns403(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List("ROLE_APP_TUTU_NADA"))
      )

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006667")

    val requestJson = """{"asiatunnus": "OPH-4321-2025"}"""

    mockMvc
      .perform(
        patch(s"/tutu-backend/api/hakemus/${hakemusOid.toString}/asiatunnus")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
          .header(dummyUserAgent, dummyUserAgentValue)
          .header(xffOriginalHeaderName, xffOriginalHeaderValue)
      )
      .andExpect(status().isForbidden)
  }
  @Test
  @Order(7)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def paivitaHakemuksenTiedotAtarustaReturns200(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006667")

    val requestJson =
      s"""{
        "submitted" : "2026-01-02T20:30:45+02:00",
        "created" : "2026-02-14T10:59:47.597Z",
        "application-hakukohde-reviews" : [ ],
        "form_id" : 5,
        "information-request-timestamp" : "2026-01-11T18:30:45.597Z",
        "modified" : "2025-05-14T10:59:47.597Z",
        "content" : {
          "answers": [
            {
              "key": "337c0b08-03d3-4659-9309-aa1bbe731717",
              "value": "0",
              "fieldType": "singleChoice"
            }
          ]
        },
        "latest-attachment-reviews" : [ ]
        }"""

    val dbHakemus = hakemusRepository.haeHakemus(hakemusOid).get
    hakemusRepository.paivitaHakemus(
      hakemusOid,
      dbHakemus.copy(
        kasittelyVaihe = KasittelyVaihe.OdottaaTaydennysta,
        viimeisinTaydennyspyyntoPvm = Some(LocalDateTime.parse("2026-01-10T18:30:45.597"))
      ),
      "1.2.246.562.24.00000006666"
    )

    when(ataruHakemusParser.parseHakemusKoskee(any[Content])).thenReturn(2)
    when(ataruHakemusParser.onkoHakemusPeruutettu(any[Content])).thenReturn(true)
    when(ataruHakemusParser.parseTutkinnot(any[UUID], any[Content]))
      .thenAnswer { invocation =>
        val uuid = invocation.getArgument[UUID](0)
        createTutkinnotFixture(uuid)
      }

    mockMvc
      .perform(
        put(s"/tutu-backend/api/hakemus-update/$hakemusOid")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
      )
      .andExpect(status().isOk)

    val paivitettyHakemus = hakemusRepository.haeHakemus(hakemusOid).get
    assertEquals(2, paivitettyHakemus.hakemusKoskee)
    assertEquals(KasittelyVaihe.HakemustaTaydennetty, paivitettyHakemus.kasittelyVaihe)
    assertTrue(paivitettyHakemus.onkoPeruutettu)
    assertEquals(toLocalDateTime("2026-02-14T10:59:47.597Z"), paivitettyHakemus.peruutusPvm.get)
    assertEquals(Ratkaisutyyppi.PeruutusTaiRaukeaminen, paatosRepository.haePaatos(dbHakemus.id).get.ratkaisutyyppi.get)

    val tutkinnotFixture    = createTutkinnotFixture(dbHakemus.id)
    val paivitetytTutkinnot = tutkintoRepository.haeTutkinnotHakemusOidilla(hakemusOid)
    assertEquals(paivitetytTutkinnot.length, tutkinnotFixture.length)
    paivitetytTutkinnot.foreach(t =>
      assertEquals(ATARU_SERVICE, t.muokkaaja.get)
      assertEquals(
        tutkinnotFixture.find(ft => ft.jarjestys == t.jarjestys).get,
        t.copy(id = None, muokkaaja = None, muokattu = None)
      )
    )

    // Kentät siirretty hakemukseen: tarkistetaan oikeat tyypit ja arvot
    assertEquals(toLocalDateTime("2026-02-14T10:59:47.597Z"), paivitettyHakemus.ataruHakemusMuokattu.get)
    assertEquals(toLocalDateTime("2026-01-02T18:30:45Z"), paivitettyHakemus.saapumisPvm.get)
    assertEquals("Testi Kolmas", paivitettyHakemus.hakijaEtunimet.get)
    assertEquals("Hakija", paivitettyHakemus.hakijaSukunimi.get)
    // Ei päivity
    assertEquals(LocalDateTime.parse("2026-01-10T18:30:45.597"), paivitettyHakemus.viimeisinTaydennyspyyntoPvm.get)
  }

  @Test
  @Order(8)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def paivitaHakemuksenTilaAtarustaReturns200(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )

    val requestJson =
      s"""{
          "tila": "information-request",
          "submitted": "2026-08-01T10:59:47.597Z",
          "latestVersionCreated": "2026-08-15T10:59:47.597Z",
          "timestamp": "2026-08-30T10:59:47.597Z"
          }"""

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006667")

    mockMvc
      .perform(
        put(s"/tutu-backend/api/state-change/$hakemusOid")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
      )
      .andExpect(status().isOk)

    val paivitettyHakemus = hakemusRepository.haeHakemus(hakemusOid)
    assertEquals(KasittelyVaihe.OdottaaTaydennysta, paivitettyHakemus.get.kasittelyVaihe)
  }

  @Test
  @Order(9)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def paivitaHakemuksenTilaAtarustaPalauttaa400JosTilatietoVirheellinen(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )

    val requestJson =
      s"""{
          "tila": "virheellinen",
          "submitted": "2026-08-01T10:59:47.597Z",
          "latestVersionCreated": "2026-08-15T10:59:47.597Z",
          "timestamp": "2026-08-30T10:59:47.597Z"
          }"""

    mockMvc
      .perform(
        put(s"/tutu-backend/api/state-change/1.2.246.562.11.00000000000000006667")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
      )
      .andExpect(status().isBadRequest)
  }

  @Test
  @Order(10)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuslistaHakemusKoskee1And4ReturnsOnly1AndAp(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )

    // Ensure there's an AP flag set for one of the hakemukset
    val hakemus     = hakemusRepository.haeHakemus(HakemusOid("1.2.246.562.11.00000000000000006667")).get
    val asiakirjaId = hakemus.asiakirjaId.get
    val asiakirja   = asiakirjaRepository.haeAsiakirjaTiedot(asiakirjaId).get
    asiakirjaRepository.paivitaAsiakirjaTiedot(
      asiakirjaId,
      new Asiakirja(asiakirja.copy(apHakemus = Some(true)), Seq.empty, Map.empty),
      UserOid(esittelijaOidString)
    )

    mockMvc
      .perform(
        get("/tutu-backend/api/hakemuslista?hakemuskoskee=1&hakemuskoskee=4")
      )
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(jsonPath("$.items.length()").value(2))
      .andExpect(jsonPath("$.totalCount").value(2))
      .andExpect(
        jsonPath("$.items[*].hakemusOid").value(
          hasItems(
            "1.2.246.562.11.00000000000000006666",
            "1.2.246.562.11.00000000000000006667"
          )
        )
      )
      .andExpect(jsonPath("$.items[*].hakemusKoskee").value(hasItems(1, 1)))
      .andExpect(jsonPath("$.items[*].apHakemus").value(hasItems(true, false)))

    verify(auditLog, times(1)).logRead(any(), any(), eqTo(AuditOperation.ReadHakemukset), any())
  }

  @Test
  @Order(11)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuslistaHakuMatchesNameAndAsiatunnus(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )

    // Name hit: "Testi Kolmas Hakija" contains "Kolmas"
    mockMvc
      .perform(get("/tutu-backend/api/hakemuslista?haku=Kolmas"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006667"))

    // Asiatunnus hit: set to "OPH-4321-2025" for hakemus 6667 in Order 7
    mockMvc
      .perform(get("/tutu-backend/api/hakemuslista?haku=OPH-4321"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006667"))

    // No match
    mockMvc
      .perform(get("/tutu-backend/api/hakemuslista?haku=EiLöydyMitään"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(0))
  }

  @Test
  @Order(12)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def paivitaEsittelyPvmWithDateReturns204(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )
    initAtaruHakemusRequests()
    when(ataruHakemusParser.parseTutkinto1MaakoodiUri(any())).thenReturn(Some("maatjavaltiot2_834"))

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006667")

    val requestJson = """{"esittelyPvm": "2026-04-02T11:34:23.602Z"}"""

    mockMvc
      .perform(
        patch(s"/tutu-backend/api/hakemus/${hakemusOid.toString}/esittelypvm")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
          .header(dummyUserAgent, dummyUserAgentValue)
          .header(xffOriginalHeaderName, xffOriginalHeaderValue)
      )
      .andExpect(status().isNoContent)

    verify(auditLog, times(1)).logChanges(any(), any(), eqTo(AuditOperation.UpdateEsittelyPvm), any())

    mockMvc
      .perform(
        get(s"/tutu-backend/api/hakemus/${hakemusOid.toString}")
      )
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(jsonPath("$.esittelyPvm").value("2026-04-02T11:34:23.602Z"))
  }

  @Test
  @Order(13)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def paivitaEsittelyPvmWithoutDateReturns204(): Unit = {
    def isToday(dateString: String): Boolean = {
      val nowDate  = LocalDateTime.now.toLocalDate
      val testDate = toLocalDateTime(dateString).toLocalDate
      nowDate.isEqual(testDate)
    }

    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
      )
    initAtaruHakemusRequests()
    when(ataruHakemusParser.parseTutkinto1MaakoodiUri(any())).thenReturn(Some("maatjavaltiot2_834"))

    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006667")

    val requestJson = """{}"""

    mockMvc
      .perform(
        patch(s"/tutu-backend/api/hakemus/${hakemusOid.toString}/esittelypvm")
          .`with`(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(requestJson)
          .header(dummyUserAgent, dummyUserAgentValue)
          .header(xffOriginalHeaderName, xffOriginalHeaderValue)
      )
      .andExpect(status().isNoContent)

    verify(auditLog, times(1)).logChanges(any(), any(), eqTo(AuditOperation.UpdateEsittelyPvm), any())

    mockMvc
      .perform(
        get(s"/tutu-backend/api/hakemus/${hakemusOid.toString}")
      )
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(jsonPath("$.esittelyPvm").value(new CustomMatcher("Datestring represents today") {
        def matches(item: Object): Boolean = {
          val dateString = item.asInstanceOf[String]
          isToday(dateString)
        }
      }))
  }

  @Test
  @Order(14)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuksetHaullaLoytyy(): Unit = {
    // "Testi Toka Hakija"
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?haku=Toka"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006666"))

    verify(auditLog, times(1)).logRead(any(), any(), eqTo(AuditOperation.ReadHakemukset), any())

    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?haku=Testi Toka"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006666"))
  }

  @Test
  @Order(15)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuksetHaullaTutkintoFilterLoytyy(): Unit = {
    // Kaikille hakemuksille on luotu tutkinnot, joilla oppilaitos = "Butan Amattikoulu".
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?oppilaitos=Butan"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(4))

    // Yhdistetty: hakusana + oppilaitos-suodatin
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?haku=Toka&oppilaitos=Butan"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006666"))

    // Olematon oppilaitos ei tuota tuloksia
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?oppilaitos=EiOleOppilaitos"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(0))
  }

  @Test
  @Order(16)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuksetHaullaTyhjaHakuPalauttaaTyhjanTuloksen(): Unit = {
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?haku="))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(0))
      .andExpect(jsonPath("$.items.length()").value(0))
  }

  @Test
  @Order(17)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuksetHaullaNakymaMaaritteleeHakualueen(): Unit = {
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?haku=Toka&nakyma=perustiedot"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006666"))

    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?haku=Toka&nakyma=tutkinnot"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(0))
  }

  private var paatostiedotInitialized = false

  private def ensurePaatostiedotData(): Unit = {
    if (!paatostiedotInitialized) {
      // Hakemus 6666: paatostieto tutkintoId:llä + kelpoisuus myönteinen
      val hakemus6666   = hakemusRepository.haeHakemus(HakemusOid("1.2.246.562.11.00000000000000006666")).get
      val paatos6666    = paatosRepository.haePaatos(hakemus6666.id).get
      val tutkinnot6666 =
        tutkintoRepository.haeTutkinnotHakemusOidilla(HakemusOid("1.2.246.562.11.00000000000000006666"))
      val tutkintoId6666 =
        tutkinnot6666.find(_.maakoodiUri.contains("maatjavaltiot2_762")).flatMap(_.id).get
      paatosRepository.suoritaPaatosTietojenModifiointi(
        paatos6666.id.get,
        PaatosTietoModifyData(uudet =
          Seq(
            PaatosTieto(
              tutkintoId = Some(tutkintoId6666),
              kelpoisuudet = Seq(
                Kelpoisuus(
                  kelpoisuus = Some("Opetusalan ammatit_Aineenopettaja perusopetuksessa"),
                  opetettavaAine = Some("Opetusalan ammatit_Aineenopettaja perusopetuksessa_vieras kieli_portugali"),
                  myonteinenPaatos = Some(true)
                )
              )
            )
          )
        ),
        esittelijaOidString
      )

      // Hakemus 6665: paatostieto ilman tutkintoId:tä + kelpoisuus kielteinen
      val hakemus6665 = hakemusRepository.haeHakemus(HakemusOid("1.2.246.562.11.00000000000000006665")).get
      val paatos6665  = paatosRepository.haePaatos(hakemus6665.id).get
      paatosRepository.suoritaPaatosTietojenModifiointi(
        paatos6665.id.get,
        PaatosTietoModifyData(uudet =
          Seq(
            PaatosTieto(
              kelpoisuudet = Seq(
                Kelpoisuus(
                  kelpoisuus = Some("Opetusalan ammatit_Aineenopettaja lukiossa"),
                  opetettavaAine = Some("Opetusalan ammatit_Aineenopettaja lukiossa_vieras kieli_englanti"),
                  myonteinenPaatos = Some(false)
                )
              )
            )
          )
        ),
        esittelijaOidString
      )

      paatostiedotInitialized = true
    }
  }

  @Test
  @Order(18)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuksetSuoritusmaaFilter(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)))

    // Kaikilla 4 hakemuksella on 3 tutkintoa joilla maakoodiuri = "maatjavaltiot2_762",
    // jokainen hakemus palautuu silti vain kerran
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_762"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(4))

    // Lista maita
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_000&suoritusmaa=maatjavaltiot2_762"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(4))

    // Tuntematon suoritusmaa -> 0 tulosta
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_000"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(0))
  }

  @Test
  @Order(19)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuksetMyonteinenJaKielteinenPaatosFilter(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)))
    ensurePaatostiedotData()

    // Myönteinen päätös -> vain hakemus 6666 (kelpoisuuden myonteinenPaatos=true)
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?myonteinen=true"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006666"))

    // Kielteinen päätös -> vain hakemus 6665 (kelpoisuuden myonteinenPaatos=false)
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?kielteinen=true"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006665"))

    // Molemmat valittu -> hakemukset joilla on jokin päätös (6665 ja 6666)
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?myonteinen=true&kielteinen=true"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(2))
      .andExpect(
        jsonPath("$.items[*].hakemusOid").value(
          hasItems("1.2.246.562.11.00000000000000006666", "1.2.246.562.11.00000000000000006665")
        )
      )
  }

  @Test
  @Order(20)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuksetKelpoisuusJaOpetettavatAineetFilter(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)))
    ensurePaatostiedotData()

    // Kelpoisuushaku
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?kelpoisuus=Opetusalan ammatit_Aineenopettaja perusopetuksessa"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006666"))

    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?kelpoisuus=Opetusalan ammatit_Aineenopettaja lukiossa"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006665"))

    // Tuntematon kelpoisuus -> 0 tulosta
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?kelpoisuus=tuntematonKelpoisuus"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(0))

    // Opetettava aine -haku
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?opetettavatAineet=vieras kieli_portugali"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006666"))

    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?opetettavatAineet=vieras kieli_englanti"))
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006665"))

    // Molemmat valittu
    mockMvc
      .perform(
        get(
          "/tutu-backend/api/hakemus/haku?opetettavatAineet=vieras kieli_portugali&opetettavatAineet=vieras kieli_englanti"
        )
      )
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(2))
      .andExpect(
        jsonPath("$.items[*].hakemusOid").value(
          hasItems("1.2.246.562.11.00000000000000006666", "1.2.246.562.11.00000000000000006665")
        )
      )
  }

  @Test
  @Order(21)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuksetSuoritusmaaJaKelpoisuusFilter(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)))
    ensurePaatostiedotData()

    // Hakemus 6666: paatostieto on linkitetty 762-tutkintoon, lisätään toinen tutkinto Ruotsista
    val hakemus6666 = hakemusRepository.haeHakemus(HakemusOid("1.2.246.562.11.00000000000000006666")).get
    tutkintoRepository.suoritaLisaaTutkinto(
      Tutkinto(
        id = None,
        hakemusId = hakemus6666.id,
        jarjestys = "9",
        nimi = Some("Ruotsalainen tutkinto"),
        maakoodiUri = Some("maatjavaltiot2_752")
      ),
      esittelijaOidString
    )

    // Päätöstiedon linkitetty tutkinto ei vaikuta hakuun: riittää että hakemuksella on tutkinto haetusta maasta
    mockMvc
      .perform(
        get(
          "/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_752&kelpoisuus=Opetusalan ammatit_Aineenopettaja perusopetuksessa"
        )
      )
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006666"))

    mockMvc
      .perform(
        get(
          "/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_762&kelpoisuus=Opetusalan ammatit_Aineenopettaja perusopetuksessa"
        )
      )
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006666"))

    // Hakemus 6665: paatostiedolla ei tutkintoId:tä
    mockMvc
      .perform(
        get(
          "/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_762&kelpoisuus=Opetusalan ammatit_Aineenopettaja lukiossa"
        )
      )
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006665"))

    mockMvc
      .perform(
        get("/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_762&opetettavatAineet=vieras kieli_englanti")
      )
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(1))
      .andExpect(jsonPath("$.items[0].hakemusOid").value("1.2.246.562.11.00000000000000006665"))

    // Hakemuksella 6665 ei ole tutkintoa haetusta suoritusmaasta -> 0 tulosta
    mockMvc
      .perform(
        get(
          "/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_000&kelpoisuus=Opetusalan ammatit_Aineenopettaja lukiossa"
        )
      )
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(0))

    // Väärä suoritusmaa + oikea kelpoisuus -> 0 tulosta
    mockMvc
      .perform(
        get(
          "/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_000&kelpoisuus=Opetusalan ammatit_Aineenopettaja perusopetuksessa"
        )
      )
      .andExpect(status().isOk)
      .andExpect(jsonPath("$.totalCount").value(0))
  }

  @Test
  @Order(21)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeMuutHakemuksetReturns200AndFiltersOutHakemusItselfWhenSameHakijaOid(): Unit = {
    initAtaruHakemusRequests()
    val hakijaOid   = PersonOid("1.2.246.562.24.00000000991")
    val hakemusOid1 = HakemusOid("1.2.246.562.11.00000000000000006680")
    val hakemusOid2 = HakemusOid("1.2.246.562.11.00000000000000006681")

    when(hakemuspalveluService.haeHakemus(eqTo(hakemusOid1)))
      .thenReturn(Right(loadJson("ataruHakemus6680.json")))
    when(hakemuspalveluService.haeHakemus(eqTo(hakemusOid2)))
      .thenReturn(Right(loadJson("ataruHakemus6681.json")))
    when(ataruHakemusParser.parseTutkinto1MaakoodiUri(any())).thenReturn(Some("maatjavaltiot2_834"))
    when(ataruHakemusParser.onkoApHakemus(any())).thenReturn(None)

    hakemusService.tallennaAtaruHakemus(UusiAtaruHakemus(hakemusOid1, 0))
    hakemusService.tallennaAtaruHakemus(UusiAtaruHakemus(hakemusOid2, 0))

    when(mockOnrService.haeLinkedOids(eqTo(hakijaOid)))
      .thenReturn(Right(Seq(hakijaOid)))

    // Haetaan hakemusOid1:n "muut hakemukset" - pitäisi löytyä vain hakemusOid2, ei hakemusOid1 itseään
    mockMvc
      .perform(get(s"/tutu-backend/api/hakemus/${hakemusOid1.s}/muut/"))
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(jsonPath("$.length()").value(1))
      .andExpect(jsonPath("$[0].hakemusOid").value(hakemusOid2.s))
      .andExpect(jsonPath("$[0].hakijaEtunimet").value("Testi Kuudes"))
      .andExpect(jsonPath("$[0].hakijaSukunimi").value("Hakija"))

    verify(auditLog, times(1)).logRead(any(), any(), eqTo(AuditOperation.ReadMuutHakemukset), any())
  }

  @Test
  @Order(22)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeMuutHakemuksetMergesHakemuksetAcrossLinkedDuplikaattiHakijaOids(): Unit = {
    initAtaruHakemusRequests()
    val hakijaOid1  = PersonOid("1.2.246.562.198.00000000992")
    val hakijaOid2  = PersonOid("1.2.246.562.24.00000000996")
    val hakemusOid1 = HakemusOid("1.2.246.562.11.00000000000000006682")
    val hakemusOid2 = HakemusOid("1.2.246.562.11.00000000000000006683")

    when(hakemuspalveluService.haeHakemus(eqTo(hakemusOid1)))
      .thenReturn(Right(loadJson("ataruHakemus6682.json")))
    when(hakemuspalveluService.haeHakemus(eqTo(hakemusOid2)))
      .thenReturn(Right(loadJson("ataruHakemus6683.json")))
    when(ataruHakemusParser.parseTutkinto1MaakoodiUri(any())).thenReturn(Some("maatjavaltiot2_834"))
    when(ataruHakemusParser.onkoApHakemus(any())).thenReturn(None)

    // Hakijalla on kaksi eri henkilö-oidia (duplikaatti), ja kummallakin oidilla omat hakemuksensa
    hakemusService.tallennaAtaruHakemus(UusiAtaruHakemus(hakemusOid1, 0))
    hakemusService.tallennaAtaruHakemus(UusiAtaruHakemus(hakemusOid2, 0))

    when(mockOnrService.haeLinkedOids(eqTo(hakijaOid1)))
      .thenReturn(Right(Seq(hakijaOid1, hakijaOid2)))

    // Haetaan hakemusOid1:n "muut hakemukset" - pitäisi löytyä duplikaattioidin hakemusOid2, ei hakemusOid1 itseään
    mockMvc
      .perform(get(s"/tutu-backend/api/hakemus/${hakemusOid1.s}/muut/"))
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(jsonPath("$.length()").value(1))
      .andExpect(jsonPath("$[0].hakemusOid").value(hakemusOid2.s))
  }

  @Test
  @Order(23)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeMuutHakemuksetReturns500WhenOnrServiceEpaonnistuu(): Unit = {
    // Käytetään order(21):ssä jo tallennettua hakemusta ja hakijaOidia
    val hakemusOid = HakemusOid("1.2.246.562.11.00000000000000006680")
    val hakijaOid  = PersonOid("1.2.246.562.24.00000000991")

    when(mockOnrService.haeLinkedOids(eqTo(hakijaOid)))
      .thenReturn(Left(OnrServiceException("Duplikaattien haku epäonnistui")))

    mockMvc
      .perform(get(s"/tutu-backend/api/hakemus/${hakemusOid.s}/muut/"))
      .andExpect(status().isInternalServerError)
      .andExpect(content().contentType(MediaType.valueOf("application/json;charset=UTF-8")))
      .andExpect(
        content().json(
          """{"origin":"oppijanumerorekisteri","message":"Duplikaattien haku epäonnistui"}"""
        )
      )
  }

  @Test
  @Order(24)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeMuutHakemuksetReturns500WhenHakemustaEiLoydy(): Unit = {
    val tuntematonHakemusOid = HakemusOid("1.2.246.562.11.00000000000000006699")

    when(hakemuspalveluService.haeHakemus(eqTo(tuntematonHakemusOid)))
      .thenReturn(Left(NotFoundException()))

    mockMvc
      .perform(get(s"/tutu-backend/api/hakemus/${tuntematonHakemusOid.s}/muut/"))
      .andExpect(status().isInternalServerError)
      .andExpect(content().contentType(MediaType.valueOf("application/json;charset=UTF-8")))
      .andExpect(
        content().json(
          """{"origin":"","message":"Hakemus ei löytynyt"}"""
        )
      )
  }

  @Test
  @Order(25)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def listaaHakemuksetReturns400WhenParametersAreInvalid(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)))

    val invalidQueries = Seq(
      "page=0",
      "pagesize=-1",
      "pagesize=10001",
      "sort=saapumisPvm:desK",
      "sort=virheellinen:desc",
      "nayta=virheellinen",
      "hakemuskoskee=virheellinen",
      "hakemuskoskee=999",
      "nayta=kaikki&esittelija=virheellinen",
      "nayta=kaikki&esittelija=1.2.246.562.24.00000000991,1.2.246.562.111.00000000992",
      "vaihe=virheellinen"
    )
    invalidQueries.foreach { query =>
      mockMvc
        .perform(get(s"/tutu-backend/api/hakemuslista?$query"))
        .andExpect(status().isBadRequest)
    }
  }

  @Test
  @Order(26)
  @WithMockUser(value = esittelijaOidString, authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def haeHakemuksetHaullaReturns400WhenParametersAreInvalid(): Unit = {
    when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(User(userOid = esittelijaOidString, authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)))

    val invalidQueries = Seq(
      "page=0",
      "pagesize=-1",
      "pagesize=10001",
      "suoritusmaa=maatjavaltiot2_abc",
      "suoritusmaa=maatjavaltiot2_",
      "suoritusmaa=foo_762",
      "suoritusmaa=maatjavaltiot2_762&suoritusmaa=virheellinen",
      "esittelijaOid=virheellinen",
      "paattymisVuosi=abc",
      "todistusVuosi=abc",
      "ratkaisutyyppi=virheellinen",
      "paatostyyppi=virheellinen",
      "sovellettuLaki=virheellinen",
      "tutkinnonTaso=virheellinen"
    )
    invalidQueries.foreach { query =>
      mockMvc
        .perform(get(s"/tutu-backend/api/hakemus/haku?$query"))
        .andExpect(status().isBadRequest)
    }

    // Etunollallinen maakoodi on validi
    mockMvc
      .perform(get("/tutu-backend/api/hakemus/haku?suoritusmaa=maatjavaltiot2_000"))
      .andExpect(status().isOk)
  }
}
