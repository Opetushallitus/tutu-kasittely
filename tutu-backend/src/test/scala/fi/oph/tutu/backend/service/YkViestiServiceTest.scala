package fi.oph.tutu.backend.service

import fi.oph.tutu.backend.IntegrationTestBase
import fi.oph.tutu.backend.domain.*
import org.junit.jupiter.api.*
import org.junit.jupiter.api.Assertions.{assertEquals, assertThrows, assertTrue}
import org.mockito.MockitoAnnotations
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.test.context.ActiveProfiles
import fi.oph.tutu.backend.repository.YkViestiAiheRepository
import org.springframework.beans.factory.annotation.Autowired

@AutoConfigureMockMvc
@ActiveProfiles(Array("test"))
class YkViestiServiceTest extends IntegrationTestBase {

  var ykViestiService: YkViestiService = _
  @Autowired
  var ykViestiAiheRepository: YkViestiAiheRepository = _

  @BeforeAll
  def setupOnce(): Unit = {
    val esittelijaIdMaybe = esittelijaRepository
      .insertEsittelija(
        esittelijaOid = UserOid("EsittelijaOid-1"),
        muokkaajaTaiLuoja = "testiajuri"
      )
      .map(_.esittelijaId)
    val asiakirjaId = asiakirjaRepository.tallennaUudetAsiakirjatiedot(
      Asiakirja(),
      "testiajuri"
    )
    hakemusRepository.tallennaHakemus(
      hakemusOid = HakemusOid("HakemusOid-1"),
      hakemusKoskee = 4,
      formId = 5,
      esittelijaId = esittelijaIdMaybe,
      asiakirjaId = asiakirjaId,
      lopullinenPaatosVastaavaEhdollinenAsiatunnus = None,
      lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUri = None,
      luoja = "testiajuri"
    )
  }

  @BeforeEach
  def setup(): Unit = {
    MockitoAnnotations.openMocks(this)
    ykViestiService = new YkViestiService(
      ykViestiRepository = ykViestiRepository,
      ykViestiAiheRepository = ykViestiAiheRepository
    )
  }

  @Test
  def luoHakemuksenYkViestiMerkitseeLuojanJaAjan(): Unit = {

    // Setup
    val hakemusOid = "HakemusOid-1"
    val user       = User(
      userOid = "LahettajaOid-1",
      authorities = List.empty,
      asiointikieli = None
    )
    val ykKysymysDto = YkKysymysDTO(
      viesti = Some("Kysymys"),
      vastaanottajaOid = Some("VastaanottajaOid-1"),
      tyyppi = YkViestiTyyppi.kysymys
    )

    // Act
    ykViestiService.tallennaHakemuksenYkViesti(
      hakemusOid = hakemusOid,
      user = user,
      ykKysymys = ykKysymysDto
    )

    // Verify
    val result = ykViestiRepository.haeHakemuksenYkViestit(hakemusOid).head

    assert(result.luoja.get == "LahettajaOid-1")
    assert(result.luotu.nonEmpty)
  }

  @Test
  def vastaaHakemuksenYkViestiinMerkitseeMuokkaajanJaAjan(): Unit = {
    // Setup
    val hakemusOid = "HakemusOid-1"
    val user       = User(
      userOid = "VastaanottajaOid-1",
      authorities = List.empty,
      asiointikieli = None
    )
    val existingYkViestiId = ykViestiRepository.tallennaHakemuksenYkViesti(
      YkViesti(
        id = null,
        hakemusOid = HakemusOid(hakemusOid),
        lahettajaOid = Some("UserOid-1"),
        vastaanottajaOid = Some("VastaanottajaOid-1"),
        viesti = Some("Kysymys"),
        luoja = Some("LahettajaOid-1"),
        hakija = null,
        tyyppi = YkViestiTyyppi.kysymys
      )
    )
    val ykVastausDto = YkVastausDTO(
      id = Some(existingYkViestiId.toString),
      vastaus = Some("Vastaus"),
      laheta = Some(true),
      tyyppi = YkViestiTyyppi.vastaus
    )

    // Act
    ykViestiService.vastaaHakemuksenYkViestiin(
      hakemusOid = hakemusOid,
      user = user,
      ykVastaus = ykVastausDto
    )

    // Verify
    val result = ykViestiRepository.haeYkViesti(hakemusOid, existingYkViestiId.toString).get

    assert(result.muokkaaja.get == "VastaanottajaOid-1")
    assert(result.muokattu.nonEmpty)
  }

  @Test
  def merkitseYkViestiLuetuksiMerkitseeMuokkaajanJaAjan(): Unit = {
    // Setup
    val hakemusOid = "HakemusOid-1"
    val user       = User(
      userOid = "VastaanottajaOid-1",
      authorities = List.empty,
      asiointikieli = None
    )
    val existingYkViestiId = ykViestiRepository.tallennaHakemuksenYkViesti(
      YkViesti(
        id = null,
        hakemusOid = HakemusOid(hakemusOid),
        lahettajaOid = Some("UserOid-1"),
        vastaanottajaOid = Some("VastaanottajaOid-1"),
        viesti = Some("Kysymys"),
        luoja = Some("LahettajaOid-1"),
        hakija = null,
        tyyppi = YkViestiTyyppi.kysymys
      )
    )

    // Act
    ykViestiService.merkitseYkViestiLuetuksi(
      hakemusOid = hakemusOid,
      viestiId = existingYkViestiId.toString,
      user = user
    )

    // Verify
    val result = ykViestiRepository.haeYkViesti(hakemusOid, existingYkViestiId.toString).get

    assert(result.muokkaaja.get == "VastaanottajaOid-1")
    assert(result.muokattu.nonEmpty)
  }

  @Test
  def vastausOhjautuuKysymyksenLahettajalleJaNakyyUutenaVastauksena(): Unit = {
    val hakemusOid  = "HakemusOid-1"
    val kysyjaOid   = "Kysyja-vastaanottaja-testi"
    val vastaajaOid = "Vastaaja-vastaanottaja-testi"
    val kysymysId   = ykViestiRepository.tallennaHakemuksenYkViesti(
      YkViesti(
        id = null,
        hakemusOid = HakemusOid(hakemusOid),
        lahettajaOid = Some(kysyjaOid),
        vastaanottajaOid = Some(vastaajaOid),
        viesti = Some("Kysymys"),
        luoja = Some(kysyjaOid),
        hakija = null,
        lahetetty = Some(java.time.LocalDateTime.now()),
        aihe = ykViestiAiheRepository.haeYkViestinAiheet().headOption.map(_.id.toString),
        tyyppi = YkViestiTyyppi.kysymys
      )
    )

    ykViestiService.tallennaHakemuksenYkViesti(
      hakemusOid = hakemusOid,
      user = User(userOid = vastaajaOid, authorities = List.empty, asiointikieli = None),
      ykKysymys = YkKysymysDTO(
        parentId = Some(kysymysId.toString),
        viesti = Some("Vastaus"),
        laheta = Some(true),
        tyyppi = YkViestiTyyppi.vastaus
      )
    )

    val vastaus = ykViestiRepository
      .haeHakemuksenYkViestit(hakemusOid)
      .find(_.parentId.contains(kysymysId))
      .get
    assertEquals(Some(kysyjaOid), vastaus.vastaanottajaOid)

    val lahetetytKysymykset = ykViestiService.haeYkLahetetytViestit(kysyjaOid, None)
    assertEquals(ViestinTila.uusiVastaus, lahetetytKysymykset.find(_.id == kysymysId).get.status)
  }

  @Test
  def merkitseYkViestiLuetuksiToimiiViestilleJollaOnAihe(): Unit = {
    val hakemusOid = "HakemusOid-1"
    val lukijaOid  = "Lukija-aihe-testi"
    val viestiId   = ykViestiRepository.tallennaHakemuksenYkViesti(
      YkViesti(
        id = null,
        hakemusOid = HakemusOid(hakemusOid),
        lahettajaOid = Some("Lahettaja-aihe-testi"),
        vastaanottajaOid = Some(lukijaOid),
        viesti = Some("Kysymys"),
        luoja = Some("Lahettaja-aihe-testi"),
        hakija = null,
        lahetetty = Some(java.time.LocalDateTime.now()),
        aihe = ykViestiAiheRepository.haeYkViestinAiheet().headOption.map(_.id.toString),
        tyyppi = YkViestiTyyppi.kysymys
      )
    )

    ykViestiService.merkitseYkViestiLuetuksi(
      hakemusOid = hakemusOid,
      viestiId = viestiId.toString,
      user = User(userOid = lukijaOid, authorities = List.empty, asiointikieli = None)
    )

    val result = ykViestiRepository.haeYkViesti(hakemusOid, viestiId.toString).get
    assertEquals(Seq(lukijaOid), result.luettu)
  }

  @Test
  def ykViestinPoistoEstetaanKunPoistajaOnEriKuinViestinLuoja(): Unit = {
    ////////
    // Setup
    val ykViestiId = ykViestiRepository.tallennaHakemuksenYkViesti(
      YkViesti(
        id = null,
        parentId = None,
        hakemusOid = HakemusOid("HakemusOid-1"),
        lahettajaOid = Some("lahettaja-oid"),
        luoja = Some("lahettaja-oid"),
        vastaanottajaOid = Some("vastaanottaja-oid"),
        viesti = Some("Kysymys body"),
        hakija = null,
        tyyppi = YkViestiTyyppi.kysymys
      )
    )

    //////
    // Act
    assertThrows(
      classOf[Exception],
      () => {
        ykViestiService.poistaYkViesti(
          HakemusOid("HakemusOid-1"),
          ykViestiId.toString,
          UserOid("epa-lahettaja-oid")
        )
      }
    )

    /////////
    // Verify
    val viesti = ykViestiRepository.haeYkViesti("HakemusOid-1", ykViestiId.toString)
    assertTrue(viesti.nonEmpty)
  }

  @Test
  @Disabled("Feature not fully implemented")
  def ykViestinPoistoEstetaanKunVietiOnJoLahetetty(): Unit = {
    ////////
    // Setup
    val ykViestiId = ykViestiRepository.tallennaHakemuksenYkViesti(
      YkViesti(
        // lahetetty = true,  // NOT IMPLEMENTED
        id = null,
        parentId = None,
        hakemusOid = HakemusOid("HakemusOid-1"),
        lahettajaOid = Some("lahettaja-oid"),
        luoja = Some("lahettaja-oid"),
        vastaanottajaOid = Some("vastaanottaja-oid"),
        viesti = Some("Kysymys body"),
        hakija = null,
        tyyppi = YkViestiTyyppi.kysymys
      )
    )

    //////
    // Act
    assertThrows(
      classOf[Exception],
      () => {
        ykViestiService.poistaYkViesti(
          HakemusOid("HakemusOid-1"),
          ykViestiId.toString,
          UserOid("lahettaja-oid")
        )
      }
    )

    /////////
    // Verify
    val viesti = ykViestiRepository.haeYkViesti("HakemusOid-1", ykViestiId.toString)
    assertTrue(viesti.nonEmpty)
  }
}
