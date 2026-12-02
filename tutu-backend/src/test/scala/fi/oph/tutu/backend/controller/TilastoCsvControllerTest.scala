package fi.oph.tutu.backend.controller

import fi.oph.tutu.backend.IntegrationTestBase
import fi.oph.tutu.backend.domain.*
import fi.oph.tutu.backend.fixture.onrUserFixture
import fi.oph.tutu.backend.security.SecurityConstants
import fi.oph.tutu.backend.service.*
import fi.oph.tutu.backend.utils.{AuditLog, AuditOperation}
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.*
import org.junit.jupiter.api.Assertions.{assertEquals, assertTrue}
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito
import org.mockito.Mockito.{never, times, verify}
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.security.test.context.support.{WithAnonymousUser, WithMockUser}
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.`override`.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.test.web.servlet.setup.{DefaultMockMvcBuilder, MockMvcBuilders, MockMvcConfigurer}
import org.springframework.web.context.WebApplicationContext

import java.nio.charset.StandardCharsets
import java.time.LocalDateTime
import java.util.UUID

@AutoConfigureMockMvc
@TestInstance(Lifecycle.PER_CLASS)
@ActiveProfiles(Array("test"))
class TilastoCsvControllerTest extends IntegrationTestBase {

  @Autowired
  private val context: WebApplicationContext = null
  private var mockMvc: MockMvc               = null

  @MockitoBean
  var auditLog: AuditLog = _

  @MockitoBean
  var userService: UserService = _

  @MockitoBean
  var onrService: OnrService = _

  @MockitoBean
  var koodistoService: KoodistoService = _

  val url      = "/tutu-backend/api/tilastot/tilastokeskus-csv"
  val lomakeId = 1527182L

  val csvHeader: String =
    "hyväksymispvm:n vuosi,hakijan henkilötunnus,tutkinto 1:n suoritusmaa,tutkinto 1:n todistuksen pvm," +
      "tutkinto 1:n koulutusala,tutkinnon tunnustettu taso"

  // Hakemus A: hyväksytty 2024, ylempi korkeakoulu, Ruotsi
  val hakijaOidA = "1.2.246.562.24.00000000001"
  val hetuA      = "010170-789X"
  // Hakemus B: hyväksytty 2025-03, alempi korkeakoulu, Tansania
  val hakijaOidB = "1.2.246.562.24.00000000002"
  val hetuB      = "020280-123A"
  // Hakemus C: hyväksytty 2025-11, hakijalla ei hetua ONR:ssä, koulutusala 00 (yleissivistävä) raportoidaan koodina 99
  val hakijaOidC = "1.2.246.562.24.00000000003"

  // Hakemus D: hyväksytty 2025-08, päätöksellä useita päätöstietoja, joista valitaan aakkosjärjestyksessä suurin tutkintotaso
  val hakijaOidD = "1.2.246.562.24.00000000004"
  val hetuD      = "030390-456B"

  // Hakemus E: hyväksytty 2023-02, päätöksen kaikkien päätöstietojen tutkintotaso on null
  val hakijaOidE = "1.2.246.562.24.00000000005"
  val hetuE      = "040491-111C"
  // Hakemus F: hyväksytty 2023-05, päätöstiedoista toisen tutkintotaso on null ja toisen YlempiKorkeakoulu
  val hakijaOidF = "1.2.246.562.24.00000000006"
  val hetuF      = "050592-222D"

  val rowA = s"""2024,$hetuA,Ruotsi,1.6.2010,"72",5"""
  val rowB = s"""2025,$hetuB,Tansania,2.2.2015,"34",4"""
  val rowC = "2025,\"\",Ruotsi,3.3.2020,\"99\",4"
  val rowD = s"""2025,$hetuD,Tansania,5.5.2022,"34",5"""
  val rowE = "2023," + hetuE + ",Ruotsi,6.6.2018,\"34\",\"\""
  val rowF = s"""2023,$hetuF,Tansania,7.7.2019,"72",5"""

  @BeforeAll def setup(): Unit = {
    val configurer: MockMvcConfigurer =
      SecurityMockMvcConfigurers.springSecurity()
    val intermediate: DefaultMockMvcBuilder =
      MockMvcBuilders.webAppContextSetup(context).apply(configurer)
    mockMvc = intermediate.build()

    luoHakemusPaatosJaTutkinto(
      "1.2.246.562.11.00000000000000007001",
      hakijaOidA,
      Some(LocalDateTime.parse("2024-06-15T12:00:00")),
      "maatjavaltiot2_752",
      "1.6.2010",
      "koulutusalaoph2002_72",
      Some(TutkintoTaso.YlempiKorkeakoulu)
    )
    luoHakemusPaatosJaTutkinto(
      "1.2.246.562.11.00000000000000007002",
      hakijaOidB,
      Some(LocalDateTime.parse("2025-03-10T12:00:00")),
      "maatjavaltiot2_834",
      "2.2.2015",
      "koulutusalaoph2002_34",
      Some(TutkintoTaso.AlempiKorkeakoulu)
    )
    luoHakemusPaatosJaTutkinto(
      "1.2.246.562.11.00000000000000007003",
      hakijaOidC,
      Some(LocalDateTime.parse("2025-11-20T12:00:00")),
      "maatjavaltiot2_752",
      "3.3.2020",
      "koulutusalaoph2002_00",
      Some(TutkintoTaso.AlempiKorkeakoulu)
    )
    // Useita päätöstietoja: AlempiKorkeakoulu, YlempiKorkeakoulu ja AlempiTaiYlempiKorkeakoulu.
    // Aakkosjärjestyksessä suurin on YlempiKorkeakoulu (koodi 5)
    luoHakemusPaatosJaTutkinto(
      "1.2.246.562.11.00000000000000007005",
      hakijaOidD,
      Some(LocalDateTime.parse("2025-08-15T12:00:00")),
      "maatjavaltiot2_834",
      "5.5.2022",
      "koulutusalaoph2002_34",
      Some(TutkintoTaso.AlempiKorkeakoulu),
      Seq(Some(TutkintoTaso.YlempiKorkeakoulu), Some(TutkintoTaso.AlempiTaiYlempiKorkeakoulu))
    )
    // Kaikkien päätöstietojen tutkintotaso on null, jolloin tunnustettu taso jää CSV:ssä tyhjäksi
    luoHakemusPaatosJaTutkinto(
      "1.2.246.562.11.00000000000000007006",
      hakijaOidE,
      Some(LocalDateTime.parse("2023-02-10T12:00:00")),
      "maatjavaltiot2_752",
      "6.6.2018",
      "koulutusalaoph2002_34",
      None,
      Seq(None)
    )
    // Osa päätöstiedoista null, osa YlempiKorkeakoulu: MAX ohittaa nullit
    luoHakemusPaatosJaTutkinto(
      "1.2.246.562.11.00000000000000007007",
      hakijaOidF,
      Some(LocalDateTime.parse("2023-05-10T12:00:00")),
      "maatjavaltiot2_834",
      "7.7.2019",
      "koulutusalaoph2002_72",
      None,
      Seq(Some(TutkintoTaso.YlempiKorkeakoulu), None)
    )
    // Päätöstä ei ole hyväksytty, joten tämän ei pitäisi koskaan päätyä CSV:hen
    luoHakemusPaatosJaTutkinto(
      "1.2.246.562.11.00000000000000007004",
      hakijaOidA,
      None,
      "maatjavaltiot2_834",
      "4.4.2021",
      "koulutusalaoph2002_99",
      Some(TutkintoTaso.YlempiKorkeakoulu)
    )
  }

  @BeforeEach
  def setupEach(): Unit = {
    Mockito.reset(auditLog, onrService, koodistoService)
    Mockito
      .when(userService.getEnrichedUserDetails(any[Boolean]))
      .thenReturn(
        User(
          userOid = "1.2.246.562.24.00000006666",
          authorities = List(SecurityConstants.SECURITY_ROOLI_CRUD_FULL)
        )
      )
    Mockito
      .when(onrService.haeHenkilot(any[Seq[String]]))
      .thenAnswer { invocation =>
        val henkilot = Map(
          hakijaOidA -> onrUserFixture.copy(oidHenkilo = hakijaOidA, hetu = Some(hetuA)),
          hakijaOidB -> onrUserFixture.copy(oidHenkilo = hakijaOidB, hetu = Some(hetuB)),
          hakijaOidC -> onrUserFixture.copy(oidHenkilo = hakijaOidC, hetu = None),
          hakijaOidD -> onrUserFixture.copy(oidHenkilo = hakijaOidD, hetu = Some(hetuD)),
          hakijaOidE -> onrUserFixture.copy(oidHenkilo = hakijaOidE, hetu = Some(hetuE)),
          hakijaOidF -> onrUserFixture.copy(oidHenkilo = hakijaOidF, hetu = Some(hetuF))
        )
        Right(invocation.getArgument[Seq[String]](0).flatMap(henkilot.get))
      }
    Mockito
      .when(koodistoService.getKoodisto("maatjavaltiot2"))
      .thenReturn(
        Seq(
          KoodistoItem("maatjavaltiot2_752", "752", Map(Kieli.fi -> "Ruotsi")),
          KoodistoItem("maatjavaltiot2_834", "834", Map(Kieli.fi -> "Tansania"))
        )
      )
  }

  private def luoHakemusPaatosJaTutkinto(
    hakemusOid: String,
    hakijaOid: String,
    hyvaksymispaiva: Option[LocalDateTime],
    maakoodiUri: String,
    todistuksenPaivamaara: String,
    koulutusalaKoodiUri: String,
    tutkintoTaso: Option[TutkintoTaso],
    lisaTutkintoTasot: Seq[Option[TutkintoTaso]] = Seq.empty
  ): UUID = {
    val hakemusId = hakemusRepository.db.run(
      hakemusRepository.tallennaHakemusAction(
        HakemusOid(hakemusOid),
        1,
        lomakeId,
        None,
        asiakirjaRepository.tallennaUudetAsiakirjatiedot(Asiakirja(), "testi"),
        None,
        None,
        "testi",
        hakijaOid = Some(hakijaOid)
      ),
      "luo_tilasto_testihakemus"
    )
    tutkintoRepository.suoritaLisaaTutkinto(
      Tutkinto(
        id = None,
        hakemusId = hakemusId,
        jarjestys = "1",
        maakoodiUri = Some(maakoodiUri),
        todistuksenPaivamaara = Some(todistuksenPaivamaara),
        koulutusalaKoodiUri = Some(koulutusalaKoodiUri)
      ),
      "testi"
    )
    val paatos = paatosRepository.tallennaPaatos(
      hakemusId,
      Paatos(
        ratkaisutyyppi = Some(Ratkaisutyyppi.Paatos),
        hyvaksymispaiva = hyvaksymispaiva
      ),
      "testi"
    )
    paatosRepository.tallennaPaatosTieto(
      paatos.id.get,
      PaatosTieto(
        paatosTyyppi = Some(PaatosTyyppi.Taso),
        myonteinenPaatos = Some(true),
        tutkintoTaso = tutkintoTaso
      ),
      "testi"
    )
    lisaTutkintoTasot.foreach { taso =>
      paatosRepository.tallennaPaatosTieto(
        paatos.id.get,
        PaatosTieto(
          paatosTyyppi = Some(PaatosTyyppi.Taso),
          myonteinenPaatos = Some(true),
          tutkintoTaso = taso
        ),
        "testi"
      )
    }
    hakemusId
  }

  private def csvLines(body: String): Seq[String] =
    body.split("\n").toSeq

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvReturns200WithCsvFromDatabase(): Unit = {
    val result = mockMvc
      .perform(get(url).param("alkuPvm", "2024-01-01T00:00:00Z").param("loppuPvm", "2025-12-31T23:59:59Z"))
      .andExpect(status().isOk)
      .andExpect(header().string("Content-Disposition", "attachment; filename=\"tilastokeskus.csv\""))
      .andExpect(content().contentTypeCompatibleWith("text/csv"))
      .andReturn()

    assertTrue(result.getResponse.getContentType.toLowerCase.contains("charset=utf-8"))

    val body = new String(result.getResponse.getContentAsByteArray, StandardCharsets.UTF_8)
    assertTrue(body.endsWith("\n"))
    val lines = csvLines(body)
    assertEquals(csvHeader, lines.head)
    // Rivien järjestys ei ole taattu. Päätös ilman hyväksymispäivää ei saa olla mukana.
    assertEquals(Set(rowA, rowB, rowC, rowD), lines.tail.toSet)
    assertEquals(4, lines.tail.size)

    verify(onrService, times(1)).haeHenkilot(any[Seq[String]])
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvMapsYleissivistavaKoulutusalaToMuu(): Unit = {
    val result = mockMvc
      .perform(get(url).param("alkuPvm", "2025-11-01T00:00:00Z"))
      .andExpect(status().isOk)
      .andReturn()

    val lines = csvLines(new String(result.getResponse.getContentAsByteArray, StandardCharsets.UTF_8))
    // Koulutusala 00 (yleissivistävä koulutus) raportoidaan koodina 99 (muu)
    assertEquals(Seq(rowC), lines.tail)
    assertTrue(lines.tail.head.contains(""","99","""))
    assertTrue(!lines.tail.head.contains(""","00","""))
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvWithoutParamsReturnsAllApprovedPaatokset(): Unit = {
    val result = mockMvc
      .perform(get(url))
      .andExpect(status().isOk)
      .andReturn()

    val lines = csvLines(new String(result.getResponse.getContentAsByteArray, StandardCharsets.UTF_8))
    assertEquals(csvHeader, lines.head)
    assertEquals(Set(rowA, rowB, rowC, rowD, rowE, rowF), lines.tail.toSet)
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvFiltersByAlkuPvmAndLoppuPvm(): Unit = {
    val result = mockMvc
      .perform(get(url).param("alkuPvm", "2025-01-01T00:00:00Z").param("loppuPvm", "2025-12-31T23:59:59Z"))
      .andExpect(status().isOk)
      .andReturn()

    val lines = csvLines(new String(result.getResponse.getContentAsByteArray, StandardCharsets.UTF_8))
    assertEquals(Set(rowB, rowC, rowD), lines.tail.toSet)
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvFiltersByOnlyAlkuPvm(): Unit = {
    val result = mockMvc
      .perform(get(url).param("alkuPvm", "2025-06-01T00:00:00Z"))
      .andExpect(status().isOk)
      .andReturn()

    val lines = csvLines(new String(result.getResponse.getContentAsByteArray, StandardCharsets.UTF_8))
    assertEquals(Set(rowC, rowD), lines.tail.toSet)
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvSelectsAlphabeticallyHighestTutkintoTasoFromMultiplePaatostieto(): Unit = {
    val result = mockMvc
      .perform(get(url).param("alkuPvm", "2025-08-01T00:00:00Z").param("loppuPvm", "2025-08-31T23:59:59Z"))
      .andExpect(status().isOk)
      .andReturn()

    val lines = csvLines(new String(result.getResponse.getContentAsByteArray, StandardCharsets.UTF_8))
    // Päätöksellä on kolme päätöstietoa (Alempi, Ylempi, AlempiTaiYlempi). Aakkosjärjestyksessä
    // suurin on YlempiKorkeakoulu, jonka koodi on 5.
    assertEquals(Seq(rowD), lines.tail)
    assertTrue(lines.tail.head.endsWith(",5"))
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvLeavesTutkintoTasoEmptyWhenAllPaatostietoValuesAreNull(): Unit = {
    val result = mockMvc
      .perform(get(url).param("alkuPvm", "2023-01-01T00:00:00Z").param("loppuPvm", "2023-03-31T23:59:59Z"))
      .andExpect(status().isOk)
      .andReturn()

    val lines = csvLines(new String(result.getResponse.getContentAsByteArray, StandardCharsets.UTF_8))
    assertEquals(Seq(rowE), lines.tail)
    // Viimeinen sarake (tunnustettu taso) on tyhjä, esitetään muodossa ""
    assertTrue(lines.tail.head.endsWith(",\"34\",\"\""))
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvIgnoresNullTutkintoTasoWhenOtherPaatostietoHasValue(): Unit = {
    val result = mockMvc
      .perform(get(url).param("alkuPvm", "2023-04-01T00:00:00Z").param("loppuPvm", "2023-06-30T23:59:59Z"))
      .andExpect(status().isOk)
      .andReturn()

    val lines = csvLines(new String(result.getResponse.getContentAsByteArray, StandardCharsets.UTF_8))
    assertEquals(Seq(rowF), lines.tail)
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvFiltersByOnlyLoppuPvm(): Unit = {
    val result = mockMvc
      .perform(get(url).param("loppuPvm", "2024-12-31T23:59:59Z"))
      .andExpect(status().isOk)
      .andReturn()

    val lines = csvLines(new String(result.getResponse.getContentAsByteArray, StandardCharsets.UTF_8))
    assertEquals(Set(rowA, rowE, rowF), lines.tail.toSet)
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvReturnsHeaderOnlyWhenNoDataInRange(): Unit = {
    mockMvc
      .perform(get(url).param("alkuPvm", "2020-01-01T00:00:00Z").param("loppuPvm", "2020-12-31T23:59:59Z"))
      .andExpect(status().isOk)
      .andExpect(content().bytes(s"$csvHeader\n".getBytes(StandardCharsets.UTF_8)))
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvWritesAuditLogOnSuccess(): Unit = {
    mockMvc
      .perform(get(url).param("alkuPvm", "2025-01-01T00:00:00Z").param("loppuPvm", "2025-12-31T23:59:59Z"))
      .andExpect(status().isOk)

    val tunniste = ArgumentCaptor.forClass(classOf[String])
    verify(auditLog, times(1)).logRead(
      eqTo("tilastokeskus-csv"),
      tunniste.capture(),
      eqTo(AuditOperation.ReadTilastokeskusCsv),
      any()
    )
    assertTrue(tunniste.getValue.contains("2025-01-01T00:00:00Z"))
    assertTrue(tunniste.getValue.contains("2025-12-31T23:59:59Z"))
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvReturns500WhenOnrFails(): Unit = {
    Mockito
      .doReturn(Left(OnrServiceException("ONR virhe")))
      .when(onrService)
      .haeHenkilot(any[Seq[String]])

    mockMvc
      .perform(get(url))
      .andExpect(status().isInternalServerError)
      .andExpect(jsonPath("$.origin").value("oppijanumerorekisteri"))
      .andExpect(jsonPath("$.message").value("ONR virhe"))

    verify(auditLog, never()).logRead(any(), any(), any(), any())
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvReturns500WhenUnexpectedExceptionThrown(): Unit = {
    Mockito
      .doThrow(new RuntimeException("boom"))
      .when(koodistoService)
      .getKoodisto("maatjavaltiot2")

    mockMvc
      .perform(get(url))
      .andExpect(status().isInternalServerError)
      .andExpect(jsonPath("$.origin").value(""))
      .andExpect(jsonPath("$.message").value("boom"))

    verify(auditLog, never()).logRead(any(), any(), any(), any())
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvReturns400WhenAlkuPvmInvalid(): Unit = {
    mockMvc
      .perform(get(url).param("alkuPvm", "not-a-date").param("loppuPvm", "2025-12-31T23:59:59Z"))
      .andExpect(status().isBadRequest)
      .andExpect(jsonPath("$.message").value(containsString("alkuPvm")))

    verifyNoExternalCallsOrAudit()
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvReturns400WhenLoppuPvmInvalid(): Unit = {
    mockMvc
      .perform(get(url).param("alkuPvm", "2025-01-01T00:00:00Z").param("loppuPvm", "2025-13-45T00:00:00Z"))
      .andExpect(status().isBadRequest)
      .andExpect(jsonPath("$.message").value(containsString("loppuPvm")))

    verifyNoExternalCallsOrAudit()
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvReturns400WhenAlkuPvmAfterLoppuPvm(): Unit = {
    mockMvc
      .perform(get(url).param("alkuPvm", "2025-12-31T23:59:59Z").param("loppuPvm", "2025-01-01T00:00:00Z"))
      .andExpect(status().isBadRequest)
      .andExpect(jsonPath("$.message").value(containsString("alkuPvm")))

    verifyNoExternalCallsOrAudit()
  }

  @Test
  @WithMockUser(value = "kayttaja", authorities = Array(SecurityConstants.SECURITY_ROOLI_CRUD_FULL))
  def downloadTilastokeskusCsvReturns400WhenDateHasNoTimeOrIsEmpty(): Unit = {
    mockMvc
      .perform(get(url).param("alkuPvm", "2025-01-01"))
      .andExpect(status().isBadRequest)

    mockMvc
      .perform(get(url).param("alkuPvm", ""))
      .andExpect(status().isBadRequest)

    verifyNoExternalCallsOrAudit()
  }

  @Test
  @WithAnonymousUser
  def downloadTilastokeskusCsvReturns401ForAnonymousUser(): Unit = {
    mockMvc
      .perform(get(url).param("alkuPvm", "2025-01-01T00:00:00Z").param("loppuPvm", "2025-12-31T23:59:59Z"))
      .andExpect(status().isUnauthorized)

    verifyNoExternalCallsOrAudit()
  }

  private def verifyNoExternalCallsOrAudit(): Unit = {
    verify(onrService, never()).haeHenkilot(any[Seq[String]])
    verify(auditLog, never()).logRead(any(), any(), any(), any())
  }
}
