package fi.oph.tutu.backend.domain

import java.time.LocalDateTime
import java.util.UUID

case class Paatos(
  id: Option[UUID] = None,
  hakemusId: Option[UUID] = None,
  ratkaisutyyppi: Option[Ratkaisutyyppi] = None,
  peruutuksenTaiRaukeamisenSyy: PeruutuksenTaiRaukeamisenSyy = PeruutuksenTaiRaukeamisenSyy(),
  paatosTiedot: Seq[PaatosTieto] = Seq(),
  paatosTietoOptions: Option[PaatosTietoOptions] = None,
  hyvaksymispaiva: Option[LocalDateTime] = None,
  lahetyspaiva: Option[LocalDateTime] = None,
  paatostekstiVahvistettu: Option[LocalDateTime] = None,
  luotu: Option[LocalDateTime] = None,
  luoja: Option[String] = None,
  muokattu: Option[LocalDateTime] = None,
  muokkaaja: Option[String] = None
)

case class PeruutuksenTaiRaukeamisenSyy(
  eiSaaHakemaansaEikaHaluaPaatostaJonkaVoisiSaada: Boolean = false,
  muutenTyytymatonRatkaisuun: Boolean = false,
  eiApMukainenTutkintoTaiHaettuaPatevyytta: Boolean = false,
  eiTasoltaanVastaaSuomessaSuoritettavaaTutkintoa: Boolean = false,
  epavirallinenKorkeakouluTaiTutkinto: Boolean = false,
  eiEdellytyksiaRoEikaTasopaatokselle: Boolean = false,
  eiEdellytyksiaRinnastaaTiettyihinKkOpintoihin: Boolean = false,
  hakijallaJoPaatosSamastaKoulutusKokonaisuudesta: Boolean = false,
  muuSyy: Boolean = false
)

case class PaatosTieto(
  id: Option[UUID] = None,
  paatosId: Option[UUID] = None,
  paatosTyyppi: Option[PaatosTyyppi] = None,
  sovellettuLaki: Option[SovellettuLaki] = None,
  tutkintoId: Option[UUID] = None,
  lisaaTutkintoPaatostekstiin: Boolean = false,
  myonteinenPaatos: Option[Boolean] = None,
  kielteisenPaatoksenPerustelut: KielteisenPaatoksenPerustelut = KielteisenPaatoksenPerustelut(),
  tutkintoTaso: Option[TutkintoTaso] = None,
  perusteTutkinnonSijoittuminen: Boolean = false,
  perusteOpintojenLaajuusJaVaativuus: Boolean = false,
  rinnastettavatTutkinnotTaiOpinnot: Seq[TutkintoTaiOpinto] = Seq(),
  kelpoisuudet: Seq[Kelpoisuus] = Seq(),
  esittelijanHuomioitaToimenpiteista: Option[String] = None,
  luotu: Option[LocalDateTime] = None,
  luoja: Option[String] = None,
  muokkaaja: Option[String] = None
) {
  def containsTutkinnotOrKelpoisuudet: Boolean =
    rinnastettavatTutkinnotTaiOpinnot.nonEmpty || kelpoisuudet.nonEmpty
}

case class TutkintoTaiOpinto(
  id: Option[UUID] = None,
  paatostietoId: Option[UUID] = None,
  tutkintoTaiOpinto: Option[String] = None,
  opetuskieli: Option[String] = None,
  myonteinenPaatos: Option[Boolean] = None,
  myonteisenPaatoksenLisavaatimukset: MyonteisenPaatoksenLisavaatimukset = MyonteisenPaatoksenLisavaatimukset(),
  kielteisenPaatoksenPerustelut: KielteisenPaatoksenPerustelut = KielteisenPaatoksenPerustelut(),
  luotu: Option[LocalDateTime] = None,
  luoja: Option[String] = None,
  muokkaaja: Option[String] = None
)

case class OikeustieteenSuomiOpintojenAihealue(
  velvoiteOikeus: Boolean = false,
  esineOikeus: Boolean = false,
  perheJaJaamistooikeus: Boolean = false,
  rikosoikeus: Boolean = false,
  prosessiOikeus: Boolean = false,
  valtioSaantooikeus: Boolean = false,
  hallintoOikeus: Boolean = false
)

case class OikeustieteenMaisteriLisavaatimukset(
  muuSovellettuTilanneLisatieto: Option[String] = None,
  tallinnassaSuoritettujaOpintoja: Boolean = false,
  tallinnaOpintojenLaajuus: Option[Int] = None,
  isTallinnaOpintojenLaajuusModified: Boolean = false,
  eurooppaOpintojaSisallossa: Boolean = false,
  eurooppaOpintojenSisallonLisatieto: Option[String] = None,
  eurooppaOpintojaKokonaismaarassa: Boolean = false,
  eurooppaOpintojenLaajuus: Option[Int] = None,
  suomiOpintojaSisallossa: Boolean = false,
  suomiOpintojenSisallonLisatieto: Option[String] = None,
  suomiOpintojenAihealueet: Option[OikeustieteenSuomiOpintojenAihealue] = None,
  suomiOpintojaLaajuudessa: Boolean = false,
  suomiOpintojenLaajuus: Option[Int] = None
)

case class MyonteisenPaatoksenLisavaatimukset(
  taydentavatOpinnot: Boolean = false,
  kelpoisuuskoe: Boolean = false,
  sopeutumisaika: Boolean = false,
  opettajuuttaTutkimassa: Boolean = false,
  suomalainenKoulu: Boolean = false,
  opetusNayte: Boolean = false,
  sovellettuTilanne: Option[String] = None,
  erotKoulutuksessa: Option[ErotKoulutuksessa] = None,
  lahtokohtaisetOsaamisenTaydentamisenTavat: Option[KorvaavaToimenpide] = None,
  ammattikokemuksenHuomioiminen: Option[AmmattikokemuksenHuomioiminen] = None,
  suomessaSuoritettujenOpintojenHuomioiminen: Option[SuomessaSuoritettujenOpintojenHuomioiminen] = None,
  korvaavaToimenpide: Option[KorvaavaToimenpide] = None,
  ammattikokemusJaOpinnotYhdessaKorvaavatKokonaan: Boolean = false,
  ammattikokemusJaOpinnotYhdessaTasmennys: Option[String] = None,
  oikeustieteenMaisteriLisavaatimukset: Option[OikeustieteenMaisteriLisavaatimukset] = None,
  muuTilannekuvaus: Option[String] = None
)

case class NamedBoolean(name: String, value: Boolean)

case class ErotKoulutuksessa(
  erot: Seq[NamedBoolean] = Seq(),
  eroTarkennukset: Map[String, Seq[NamedBoolean]] = Map(),
  muuEro: Boolean = false,
  muuEroKuvaus: Option[String] = None
)

case class KelpoisuuskoeSisalto(
  aihealue1: Boolean = false,
  aihealue2: Boolean = false,
  aihealue3: Boolean = false
)

case class TaydentavienOpintojenAiheet(
  kielikasvatus: Boolean = false,
  matematiikka: Boolean = false,
  alle3VuotiaidenKasvatus: Boolean = false,
  ilmaisuJaTaidekasvatus: Boolean = false,
  ymparistokasvatus: Boolean = false,
  esiJaAlkuopetus: Boolean = false,
  katsomusJaEettinenKasvatus: Boolean = false,
  teknologiakasvatus: Boolean = false
)

case class KorvaavaToimenpide(
  taydentavatOpinnot: Boolean = false,
  taydentavienOpintojenAiheet: Option[TaydentavienOpintojenAiheet] = None,
  kelpoisuuskoe: Boolean = false,
  kelpoisuuskoeSisalto: Option[KelpoisuuskoeSisalto] = None,
  sopeutumisaika: Boolean = false,
  sopeutumiusaikaKestoKk: Option[String] = None,
  kelpoisuuskoeJaSopeutumisaika: Boolean = false,
  kelpoisuuskoeJaSopeutumisaikaSisalto: Option[KelpoisuuskoeSisalto] = None,
  kelpoisuuskoeJaSopeutumisaikaKestoKk: Option[String] = None
)

case class AmmattikokemusJaElinikainenOppiminen(
  lisatieto: Option[String] = None,
  korvaavuusAmmattikokemus: Option[AmmattikokemusElinikainenOppiminenKorvaavuus] = None,
  korvaavuusElinikainenOppiminen: Option[AmmattikokemusElinikainenOppiminenKorvaavuus] = None,
  korvaavuusAmmattikokemusJaElinikainenOppiminenYhdessa: Boolean = false,
  korvaavaToimenpide: Option[KorvaavaToimenpide] = None
)

case class KelpoisuudenLisavaatimukset(
  olennaisiaEroja: Option[Boolean] = None,
  erotKoulutuksessa: Option[ErotKoulutuksessa] = None,
  korvaavaToimenpide: Option[KorvaavaToimenpide] = None,
  ammattikokemusJaElinikainenOppiminen: Option[AmmattikokemusJaElinikainenOppiminen] = None,
  lahtokohtaisetOsaamisenTaydentamisenTavat: Option[KorvaavaToimenpide] = None,
  sovellettuTilanne: Option[String] = None,
  ammattikokemuksenHuomioiminen: Option[AmmattikokemuksenHuomioiminen] = None,
  suomessaSuoritettujenOpintojenHuomioiminen: Option[SuomessaSuoritettujenOpintojenHuomioiminen] = None,
  ammattikokemusJaOpinnotYhdessaKorvaavatKokonaan: Boolean = false,
  ammattikokemusJaOpinnotYhdessaTasmennys: Option[String] = None,
  muuAmmattiTilannekuvaus: Option[String] = None
)

case class KielteisenPaatoksenPerustelut(
  epavirallinenKorkeakoulu: Boolean = false,
  epavirallinenTutkinto: Boolean = false,
  eiVastaaSuomessaSuoritettavaaTutkintoa: Boolean = false,
  tutkintoEiVastaaTasoltaanSuomessaSuoritettavaaTutkintoa: Boolean = false,
  tutkintoEiVastaaSisalloltaanSuomessaSuoritettavaaTutkintoa: Boolean = false,
  opinnotEiVastaaTasoltaanSuomessaSuoritettaviaOpintoja: Boolean = false,
  opinnotEiVastaaSisalloltaanSuomessaSuoritettaviaOpintoja: Boolean = false,
  eiEuTaiEtaKansalainenEikaRinnastettavaaAsiakirjaa: Boolean = false,
  eiApMukainenTutkintoTaiHaettuaPatevyytta: Boolean = false,
  koulutusEiVastaaApMukaistaTutkintoaEikaTaydennettavissaKorvaavillaToimenpiteilla: Boolean = false,
  muuPerustelu: Boolean = false,
  muuPerusteluKuvaus: Option[String] = None
)

case class PaatosTietoModifyData(
  uudet: Seq[PaatosTieto] = Seq.empty,
  muutetut: Seq[PaatosTieto] = Seq.empty,
  poistetut: Seq[UUID] = Seq.empty
)

case class Kelpoisuus(
  id: Option[UUID] = None,
  paatostietoId: Option[UUID] = None,
  kelpoisuus: Option[String] = None,
  opetettavaAine: Option[String] = None,
  muuAmmattiKuvaus: Option[String] = None,
  direktiivitaso: Option[Direktiivitaso] = None,
  kansallisestiVaadittavaDirektiivitaso: Option[Direktiivitaso] = None,
  direktiivitasoLisatiedot: Option[String] = None,
  myonteinenPaatos: Option[Boolean] = None,
  myonteisenPaatoksenLisavaatimukset: KelpoisuudenLisavaatimukset = KelpoisuudenLisavaatimukset(),
  kielteisenPaatoksenPerustelut: KielteisenPaatoksenPerustelut = KielteisenPaatoksenPerustelut(),
  luotu: Option[LocalDateTime] = None,
  luoja: Option[String] = None,
  muokkaaja: Option[String] = None
)

case class Paatosteksti(
  id: Option[UUID] = None,
  hakemusId: UUID,
  sisalto: String,
  vahvistettu: Option[LocalDateTime] = None,
  luotu: Option[LocalDateTime] = None,
  luoja: Option[String] = None,
  muokattu: Option[LocalDateTime] = None,
  muokkaaja: Option[String] = None,
  kieli: Option[Kieli] = None
)
