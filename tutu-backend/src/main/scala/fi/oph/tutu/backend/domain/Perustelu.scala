package fi.oph.tutu.backend.domain

import java.time.LocalDateTime
import java.util.UUID

case class Perustelu(
  id: Option[UUID] = None,
  hakemusId: Option[UUID] = None,
  virallinenTutkinnonMyontaja: Option[Boolean] = None,
  virallinenTutkinto: Option[Boolean] = None,
  lahdeLahtomaanKansallinenLahde: Boolean = false,
  lahdeLahtomaanVirallinenVastaus: Boolean = false,
  lahdeKansainvalinenHakuteosTaiVerkkosivusto: Boolean = false,
  selvitysTutkinnonMyontajastaJaTutkinnonVirallisuudesta: String = "",
  ylimmanTutkinnonAsemaLahtomaanJarjestelmassa: Option[String] = None,
  selvitysTutkinnonAsemastaLahtomaanJarjestelmassa: String = "",
  aikaisemmatPaatokset: Option[Boolean] = None,
  jatkoOpintoKelpoisuus: Option[String] = None,
  jatkoOpintoKelpoisuusLisatieto: Option[String] = None,
  muuPerustelu: Option[String] = None,
  lausuntoPyyntojenLisatiedot: Option[String] = None,
  lausunnonSisalto: Option[String] = None,
  lausuntopyynnot: Seq[Lausuntopyynto] = Seq.empty,
  luotu: Option[LocalDateTime] = None,
  luoja: Option[String] = None,
  muokattu: Option[LocalDateTime] = None,
  muokkaaja: Option[String] = None,
  uoRoSisalto: UoRoSisalto = UoRoSisalto(),
  apSisalto: APSisalto = APSisalto(),
  tarkempiaSelvityksia: Option[String] = None
)

case class UoRoSisalto(
  opettajatEroMonialaisetOpinnotSisalto: Option[Boolean] = None,
  opettajatEroMonialaisetOpinnotLaajuus: Option[Boolean] = None,
  opettajatEroPedagogisetOpinnotSisalto: Option[Boolean] = None,
  opettajatEroPedagogisetOpinnotLaajuus: Option[Boolean] = None,
  opettajatEroKasvatustieteellisetOpinnotSisalto: Option[Boolean] = None,
  opettajatEroKasvatustieteellisetOpinnotVaativuus: Option[Boolean] = None,
  opettajatEroKasvatustieteellisetOpinnotLaajuus: Option[Boolean] = None,
  opettajatEroOpetettavatAineetOpinnotSisalto: Option[Boolean] = None,
  opettajatEroOpetettavatAineetOpinnotVaativuus: Option[Boolean] = None,
  opettajatEroOpetettavatAineetOpinnotLaajuus: Option[Boolean] = None,
  opettajatEroErityisopettajanOpinnotSisalto: Option[Boolean] = None,
  opettajatEroErityisopettajanOpinnotLaajuus: Option[Boolean] = None,
  opettajatMuuEro: Option[Boolean] = None,
  opettajatMuuEroSelite: Option[String] = None,
  vkOpettajatEroKasvatustieteellisetOpinnotSisalto: Option[Boolean] = None,
  vkOpettajatEroKasvatustieteellisetOpinnotLaajuus: Option[Boolean] = None,
  vkOpettajatEroVarhaiskasvatusEsiopetusOpinnotSisalto: Option[Boolean] = None,
  vkOpettajatEroVarhaiskasvatusEsiopetusOpinnotLaajuus: Option[Boolean] = None,
  vkOpettajatMuuEro: Option[Boolean] = None,
  vkOpettajatMuuEroSelite: Option[String] = None,
  otmEroOpinnotSisalto: Option[Boolean] = None,
  otmEroOpinnotVaativuus: Option[Boolean] = None,
  otmEroOpinnotLaajuus: Option[Boolean] = None,
  otmMuuEro: Option[Boolean] = None,
  otmMuuEroSelite: Option[String] = None,
  sovellettuOpettajanPedagogisetOpinnot: SovellettuTilanne = SovellettuTilanne(),
  sovellettuOpetettavanAineenOpinnot: SovellettuTilanneOpetettavatAineet = SovellettuTilanneOpetettavatAineet(),
  sovellettuMonialaisetOpinnot: SovellettuTilanne = SovellettuTilanne(),
  sovellettuErityisopetus: SovellettuTilanne = SovellettuTilanne(),
  sovellettuVarhaiskasvatus: SovellettuTilanne = SovellettuTilanne(),
  sovellettuRinnastaminenKasvatustieteelliseenTutkintoon: SovellettuTilanneKasvatustieteellinen =
    SovellettuTilanneKasvatustieteellinen(),
  sovellettuRiittavatOpinnot: SovellettuTilanne = SovellettuTilanne(),
  sovellettuRinnastaminenOtmTutkintoon: SovellettuTilanne = SovellettuTilanne(),
  sovellettuLuokanopettaja: SovellettuTilanne = SovellettuTilanne(),
  sovellettuMuuTilanne: Option[Boolean] = None,
  sovellettuMuuTilanneSelite: Option[String] = None,
  koulutuksenSisalto: Option[String] = None,
  muuTutkinto: Option[String] = None
)

case class Aine(
  aine: String,
  value: String
)

case class SovellettuTilanneKasvatustieteellinen(
  checked: Option[Boolean] = None,
  values: Option[Seq[String]] = None
)

case class SovellettuTilanneOpetettavatAineet(
  checked: Option[Boolean] = None,
  kieliAine: Option[Seq[String]] = None,
  aineet: Option[Seq[Aine]] = None
)

case class SovellettuTilanne(
  checked: Option[Boolean] = None,
  value: Option[String] = None
)

case class Lausuntopyynto(
  id: Option[UUID] = None,
  perusteluId: Option[UUID] = None,
  jarjestys: Option[Int] = None,
  lausunnonAntajaKoodiUri: Option[String] = None,
  lausunnonAntajaMuu: Option[String] = None,
  lahetetty: Option[LocalDateTime] = None,
  saapunut: Option[LocalDateTime] = None
)

case class LausuntopyyntoModifyData(
  uudet: Seq[Lausuntopyynto] = Seq.empty,
  muutetut: Seq[Lausuntopyynto] = Seq.empty,
  poistetut: Seq[UUID] = Seq.empty
)

case class APSisalto(
  lakiperusteToisessaJasenmaassaSaannelty: Boolean = false,
  lakiperustePatevyysLahtomaanOikeuksilla: Boolean = false,
  lakiperusteToinenEUmaaTunnustanut: Boolean = false,
  lakiperusteLahtomaassaSaantelematon: Boolean = false,
  todistusEUKansalaisuuteenRinnasteisestaAsemasta: Option[String] = None,
  ammattiJohonPatevoitynyt: Option[String] = None,
  ammattitoiminnanPaaAsiallinenSisalto: Option[String] = None,
  koulutuksenKestoJaSisalto: Option[String] = None,
  selvityksetLahtomaanViranomaiselta: Boolean = false,
  selvityksetLahtomaanLainsaadannosta: Boolean = false,
  selvityksetAikaisempiTapaus: Boolean = false,
  selvityksetAikaisemmanTapauksenAsiaTunnus: Option[String] = None,
  selvityksetIlmeneeAsiakirjoista: Boolean = false,
  lisatietoja: Option[String] = None,
  imiPyynto: Option[ImiPyynto] = None,
  IMIHalytysTarkastettu: Boolean = false,
  muutAPPerustelut: Option[String] = None,
  SEUTArviointiTehty: Boolean = false,
  SEUTArviointi: Option[String] = None
)

case class Perustelumuistio(
  id: UUID,
  hakemusId: UUID,
  sisalto: String,
  luotu: LocalDateTime,
  luoja: String,
  muokattu: Option[LocalDateTime] = None,
  muokkaaja: Option[String] = None
)
