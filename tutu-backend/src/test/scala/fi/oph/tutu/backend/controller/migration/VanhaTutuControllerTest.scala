package fi.oph.tutu.backend.controller.migration

import fi.oph.tutu.backend.IntegrationTestBase
import fi.oph.tutu.backend.domain.*
import fi.oph.tutu.backend.repository.migration.VanhaTutuRepository
import fi.oph.tutu.backend.service.UserService
import fi.oph.tutu.backend.service.migration.{MigrationAlreadyRunningException, MigrationService}
import fi.oph.tutu.backend.utils.{AuditLog, AuditOperation}
import fi.vm.sade.auditlog.User as AuditUser
import jakarta.servlet.http.HttpServletRequest
import org.junit.jupiter.api.*
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito
import org.mockito.Mockito.{times, verify}
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.{WithAnonymousUser, WithMockUser}
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.`override`.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.test.web.servlet.setup.{DefaultMockMvcBuilder, MockMvcBuilders, MockMvcConfigurer}
import org.springframework.web.context.WebApplicationContext

import scala.util.{Failure, Success}

@AutoConfigureMockMvc
@TestInstance(Lifecycle.PER_CLASS)
@ActiveProfiles(Array("test"))
class VanhaTutuControllerTest extends IntegrationTestBase {

  @Autowired
  private val context: WebApplicationContext = null
  private var mockMvc: MockMvc               = _

  @Autowired
  var vanhaTutuRepository: VanhaTutuRepository = _

  @MockitoBean
  var auditLog: AuditLog = _

  @MockitoBean
  var migrationService: MigrationService = _

  @MockitoBean
  var userService: UserService = _

  final val esittelijaOid: String = "1.2.246.562.24.00000000000000006666"
  val mockUser: User              = User(esittelijaOid, List("ROLE_USER"), Some("fi"))

  @BeforeAll
  def setup(): Unit = {
    val configurer: MockMvcConfigurer =
      SecurityMockMvcConfigurers.springSecurity()
    val intermediate: DefaultMockMvcBuilder =
      MockMvcBuilders.webAppContextSetup(context).apply(configurer)
    mockMvc = intermediate.build()
  }

  @BeforeEach
  def setupTest(): Unit = {
    Mockito
      .when(userService.getEnrichedUserDetails(any()))
      .thenReturn(mockUser)

    try {
      vanhaTutuRepository.deleteAll
    } catch {
      case _: Exception =>
    }
  }

  @Test
  @DisplayName("Käynnistää migraation taustalla ja palauttaa 202")
  @WithMockUser(username = "testuser", roles = Array("APP_TUTU_CRUD"))
  def testStartMigrationSuccess(): Unit = {
    Mockito
      .`when`(migrationService.startMigrationInBackground(eqTo("test-key")))
      .thenReturn(Success(()))

    mockMvc
      .perform(
        get("/tutu-backend/api/migration/start")
          .param("key", "test-key")
          .accept(MediaType.APPLICATION_JSON)
      )
      .andExpect(status().isAccepted)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(jsonPath("$.status").value("started"))

    verify(migrationService).startMigrationInBackground(eqTo("test-key"))
    verify(auditLog).logChanges(
      any[AuditUser],
      eqTo(Map("key" -> "test-key")),
      eqTo(AuditOperation.StartMigration),
      any()
    )
  }

  @Test
  @DisplayName("Hylkää migraation aloituksen ilman autentikointia")
  @WithAnonymousUser
  def testStartMigrationUnauthorized(): Unit = {
    mockMvc
      .perform(
        get("/tutu-backend/api/migration/start")
          .param("key", "test-key")
          .accept(MediaType.APPLICATION_JSON)
      )
      .andExpect(status().isUnauthorized)

    verify(migrationService, times(0)).startMigrationInBackground(any[String])
    verify(auditLog, times(0)).logChanges(any(), any(), any(), any())
  }

  @Test
  @DisplayName("Käsittelee migraation aloituksen virheen")
  @WithMockUser(username = "testuser", roles = Array("APP_TUTU_CRUD"))
  def testStartMigrationServerError(): Unit = {
    val exception = new RuntimeException("Service error")

    Mockito
      .`when`(migrationService.startMigrationInBackground(eqTo("test-key")))
      .thenReturn(Failure(exception))

    mockMvc
      .perform(
        get("/tutu-backend/api/migration/start")
          .param("key", "test-key")
          .accept(MediaType.APPLICATION_JSON)
      )
      .andExpect(status().isInternalServerError)

    verify(migrationService).startMigrationInBackground(eqTo("test-key"))
    verify(auditLog, times(0)).logChanges(any(), any(), any(), any())
  }

  @Test
  @DisplayName("Palauttaa 409 kun migraatio on jo käynnissä")
  @WithMockUser(username = "testuser", roles = Array("APP_TUTU_CRUD"))
  def testStartMigrationAlreadyRunning(): Unit = {
    Mockito
      .`when`(migrationService.startMigrationInBackground(eqTo("test-key")))
      .thenReturn(Failure(new MigrationAlreadyRunningException("Migration is already running")))

    mockMvc
      .perform(
        get("/tutu-backend/api/migration/start")
          .param("key", "test-key")
          .accept(MediaType.APPLICATION_JSON)
      )
      .andExpect(status().isConflict)

    verify(auditLog, times(0)).logChanges(any(), any(), any(), any())
  }

  @Test
  @DisplayName("Palauttaa 400 virheellisellä avaimella")
  @WithMockUser(username = "testuser", roles = Array("APP_TUTU_CRUD"))
  def testStartMigrationInvalidKey(): Unit = {
    Mockito
      .`when`(migrationService.startMigrationInBackground(eqTo("test-key")))
      .thenReturn(Failure(new IllegalArgumentException("Migration key cannot be null or empty")))

    mockMvc
      .perform(
        get("/tutu-backend/api/migration/start")
          .param("key", "test-key")
          .accept(MediaType.APPLICATION_JSON)
      )
      .andExpect(status().isBadRequest)

    verify(auditLog, times(0)).logChanges(any(), any(), any(), any())
  }

  @Test
  @DisplayName("Hakee vanha tutu -tiedot ID:n perusteella onnistuneesti")
  @WithMockUser(username = "testuser", roles = Array("APP_TUTU_CRUD"))
  def testGetVanhaTutuByIdSuccess(): Unit = {
    val testData1 = Map(
      "name"        -> "John Doe",
      "age"         -> 30,
      "city"        -> "Helsinki",
      "migrationId" -> "test-migration-1"
    )

    val id = vanhaTutuRepository.create(mapper.writeValueAsString(testData1))

    mockMvc
      .perform(
        get(s"/tutu-backend/api/vanha-tutu/$id")
          .accept(MediaType.APPLICATION_JSON)
      )
      .andExpect(status().isOk)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(jsonPath("$.name").value("John Doe"))
      .andExpect(jsonPath("$.age").value(30))
      .andExpect(jsonPath("$.city").value("Helsinki"))
      .andExpect(jsonPath("$.migrationId").value("test-migration-1"))

    verify(auditLog).logRead(
      eqTo("vanha-tutu"),
      eqTo(s"vanha-tutu/$id"),
      eqTo(AuditOperation.ReadVanhaTutu),
      any[HttpServletRequest]
    )
  }

  @Test
  @DisplayName("Hylkää vanha tutu -tietojen haun ilman autentikointia")
  @WithAnonymousUser
  def testGetVanhaTutuByIdUnauthorized(): Unit = {
    val testId = java.util.UUID.randomUUID()
    mockMvc
      .perform(
        get(s"/tutu-backend/api/vanha-tutu/$testId")
          .accept(MediaType.APPLICATION_JSON)
      )
      .andExpect(status().isUnauthorized)

    verify(auditLog, times(0)).logRead(any(), any(), any(), any[HttpServletRequest])
  }

  @Test
  @DisplayName("Palauttaa 404 kun tietuetta ei löydy")
  @WithMockUser(username = "testuser", roles = Array("APP_TUTU_CRUD"))
  def testGetVanhaTutuByIdNotFound(): Unit = {
    val nonExistentId = java.util.UUID.randomUUID()
    mockMvc
      .perform(
        get(s"/tutu-backend/api/vanha-tutu/$nonExistentId")
          .accept(MediaType.APPLICATION_JSON)
      )
      .andExpect(status().isNotFound)
      .andExpect(content().contentType(MediaType.APPLICATION_JSON))
      .andExpect(jsonPath("$.error").value("Tietuetta ei löytynyt"))

    verify(auditLog, times(0)).logRead(any(), any(), any(), any[HttpServletRequest])
  }

  @Test
  @DisplayName("Palauttaa 500 kun ID-muoto on virheellinen")
  @WithMockUser(username = "testuser", roles = Array("APP_TUTU_CRUD"))
  def testGetVanhaTutuByIdInvalidId(): Unit = {
    mockMvc
      .perform(
        get("/tutu-backend/api/vanha-tutu/invalid-id")
          .accept(MediaType.APPLICATION_JSON)
      )
      .andExpect(status().isInternalServerError)

    verify(auditLog, times(0)).logRead(any(), any(), any(), any[HttpServletRequest])
  }

}
