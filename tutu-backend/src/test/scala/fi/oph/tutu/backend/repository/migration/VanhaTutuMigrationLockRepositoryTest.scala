package fi.oph.tutu.backend.repository.migration

import fi.oph.tutu.backend.IntegrationTestBase
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.TestInstance.Lifecycle
import org.junit.jupiter.api.{AfterEach, DisplayName, Test, TestInstance}
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.test.context.ActiveProfiles

import java.util.UUID

@AutoConfigureMockMvc
@TestInstance(Lifecycle.PER_CLASS)
@ActiveProfiles(Array("test"))
class VanhaTutuMigrationLockRepositoryTest extends IntegrationTestBase {
  @Autowired
  var migrationRepository: VanhaTutuMigrationRepository = _

  private val ownerA = UUID.randomUUID().toString
  private val ownerB = UUID.randomUUID().toString

  @AfterEach
  def cleanup(): Unit = {
    migrationRepository.releaseMigrationLock(ownerA)
    migrationRepository.releaseMigrationLock(ownerB)
  }

  @Test
  @DisplayName("Lukon voi ottaa vain yksi kerrallaan")
  def testLockIsExclusive(): Unit = {
    assertTrue(migrationRepository.tryAcquireMigrationLock(ownerA, 120))
    assertFalse(migrationRepository.tryAcquireMigrationLock(ownerB, 120))
    assertFalse(migrationRepository.tryAcquireMigrationLock(ownerA, 120), "lukkoa ei oteta uudelleen kesken ajon")
  }

  @Test
  @DisplayName("Vain lukon haltija voi päivittää ja vapauttaa lukon")
  def testOnlyOwnerCanRefreshAndRelease(): Unit = {
    assertTrue(migrationRepository.tryAcquireMigrationLock(ownerA, 120))

    assertTrue(migrationRepository.refreshMigrationLock(ownerA))
    assertFalse(migrationRepository.refreshMigrationLock(ownerB))

    assertEquals(0, migrationRepository.releaseMigrationLock(ownerB))
    assertFalse(migrationRepository.tryAcquireMigrationLock(ownerB, 120), "vieras vapautus ei saa avata lukkoa")

    assertEquals(1, migrationRepository.releaseMigrationLock(ownerA))
    assertTrue(migrationRepository.tryAcquireMigrationLock(ownerB, 120))
  }

  @Test
  @DisplayName("Vanhentuneen heartbeatin lukon voi ottaa uudelleen")
  def testStaleLockCanBeTakenOver(): Unit = {
    assertTrue(migrationRepository.tryAcquireMigrationLock(ownerA, 120))
    Thread.sleep(50)

    // Heartbeat on vanhempi kuin 0 sekuntia, eli ajo katsotaan kaatuneeksi
    assertTrue(migrationRepository.tryAcquireMigrationLock(ownerB, 0))

    // Alkuperäinen haltija huomaa menettäneensä lukon
    assertFalse(migrationRepository.refreshMigrationLock(ownerA))
    assertTrue(migrationRepository.refreshMigrationLock(ownerB))
  }

  @Test
  @DisplayName("Tuore heartbeat pitää lukon voimassa")
  def testFreshHeartbeatKeepsLock(): Unit = {
    assertTrue(migrationRepository.tryAcquireMigrationLock(ownerA, 120))
    Thread.sleep(50)
    assertTrue(migrationRepository.refreshMigrationLock(ownerA))
    assertFalse(migrationRepository.tryAcquireMigrationLock(ownerB, 120))
  }
}
