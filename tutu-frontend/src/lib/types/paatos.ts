import { TranslatedName } from '@/src/lib/localization/localizationTypes';
import { TreeOption } from '@/src/lib/localization/translationUtils';
import { NamedBoolean } from '@/src/lib/types/common';

export type Ratkaisutyyppi =
  | 'Paatos'
  | 'PeruutusTaiRaukeaminen'
  | 'Oikaisu'
  | 'JatetaanTutkimatta'
  | 'Siirto';

export type Paatostyyppi =
  | 'Taso'
  | 'Kelpoisuus'
  | 'TiettyTutkintoTaiOpinnot'
  | 'RiittavatOpinnot'
  | 'LopullinenPaatos';

export type SovellettuLaki = 'uo' | 'ap' | 'ap_seut' | 'ro';

export type TutkintoTaso =
  | 'AlempiKorkeakoulu'
  | 'YlempiKorkeakoulu'
  | 'AlempiTaiYlempiKorkeakoulu';

export type PeruutuksenTaiRaukeamisenSyy = {
  eiSaaHakemaansaEikaHaluaPaatostaJonkaVoisiSaada?: boolean;
  muutenTyytymatonRatkaisuun?: boolean;
  eiApMukainenTutkintoTaiHaettuaPatevyytta?: boolean;
  eiTasoltaanVastaaSuomessaSuoritettavaaTutkintoa?: boolean;
  epavirallinenKorkeakouluTaiTutkinto?: boolean;
  eiEdellytyksiaRoEikaTasopaatokselle?: boolean;
  eiEdellytyksiaRinnastaaTiettyihinKkOpintoihin?: boolean;
  hakijallaJoPaatosSamastaKoulutusKokonaisuudesta?: boolean;
  muuSyy?: boolean;
};

export type MyonteinenTaiKielteinenPaatos = {
  myonteinenPaatos?: boolean | null;
  kielteisenPaatoksenPerustelut?: KielteisenPaatoksenPerustelut;
};

export type PaatosTieto = {
  id?: string;
  paatosId: string;
  paatosTyyppi?: Paatostyyppi;
  sovellettuLaki?: SovellettuLaki;
  tutkintoId?: string;
  lisaaTutkintoPaatostekstiin?: boolean;
  tutkintoTaso?: TutkintoTaso | null;
  perusteTutkinnonSijoittuminen?: boolean;
  perusteOpintojenLaajuusJaVaativuus?: boolean;
  rinnastettavatTutkinnotTaiOpinnot: TutkintoTaiOpinto[];
  kelpoisuudet: Kelpoisuus[];
  esittelijanHuomioitaToimenpiteista?: string;
} & MyonteinenTaiKielteinenPaatos;

export type Paatos = {
  id?: string;
  ratkaisutyyppi?: Ratkaisutyyppi | null;
  peruutuksenTaiRaukeamisenSyy?: PeruutuksenTaiRaukeamisenSyy;
  paatosTiedot?: PaatosTieto[];
  paatosTietoOptions: PaatosTietoOptionGroup;
  hyvaksymispaiva: string | null;
  lahetyspaiva: string | null;
  paatostekstiVahvistettu: string | null;
  luotu: string | null;
  luoja: string | null;
  muokattu: string | null;
  muokkaaja: string | null;
};

export type TutkintoTaiOpinto = {
  id?: string;
  tutkintoTaiOpinto?: string;
  opetuskieli?: string;
  myonteisenPaatoksenLisavaatimukset?: MyonteisenPaatoksenLisavaatimukset;
} & MyonteinenTaiKielteinenPaatos;

export type OikeustieteenSuomiOpintojenAihealue = {
  velvoiteOikeus: boolean;
  esineOikeus: boolean;
  perheJaJaamistooikeus: boolean;
  rikosoikeus: boolean;
  prosessiOikeus: boolean;
  valtioSaantooikeus: boolean;
  hallintoOikeus: boolean;
};

export type OikeustieteenMaisteriLisavaatimukset = {
  muuSovellettuTilanneLisatieto?: string;
  tallinnassaSuoritettujaOpintoja: boolean;
  tallinnaOpintojenLaajuus?: number | null;
  isTallinnaOpintojenLaajuusModified: boolean;
  eurooppaOpintojaSisallossa: boolean;
  eurooppaOpintojenSisallonLisatieto?: string | null;
  eurooppaOpintojaKokonaismaarassa: boolean;
  eurooppaOpintojenLaajuus?: number | null;
  suomiOpintojaSisallossa: boolean;
  suomiOpintojenSisallonLisatieto?: string | null;
  suomiOpintojenAihealueet?: OikeustieteenSuomiOpintojenAihealue | null;
  suomiOpintojaLaajuudessa: boolean;
  suomiOpintojenLaajuus?: number | null;
};

export type MyonteisenPaatoksenLisavaatimukset = {
  taydentavatOpinnot: boolean;
  kelpoisuuskoe: boolean;
  sopeutumisaika: boolean;
  opettajuuttaTutkimassa: boolean;
  suomalainenKoulu: boolean;
  opetusNayte: boolean;
  sovellettuTilanne?: string | null;
  erotKoulutuksessa?: ErotKoulutuksessa | null;
  lahtokohtaisetOsaamisenTaydentamisenTavat?: KorvaavaToimenpide | null;
  ammattikokemuksenHuomioiminen?: AmmattikokemuksenHuomioiminen | null;
  suomessaSuoritettujenOpintojenHuomioiminen?: SuomessaSuoritettujenOpintojenHuomioiminen | null;
  korvaavaToimenpide?: KorvaavaToimenpide | null;
  ammattikokemusJaOpinnotYhdessaKorvaavatKokonaan?: boolean;
  ammattikokemusJaOpinnotYhdessaTasmennys?: string | null;
  oikeustieteenMaisteriLisavaatimukset?: OikeustieteenMaisteriLisavaatimukset | null;
  muuTilannekuvaus?: string | null;
};

export type MyonteisenPaatoksenLisavaatimusUpdateCallback = (
  lisavaatimukset: Partial<MyonteisenPaatoksenLisavaatimukset>,
) => void;

export type KelpoisuudenLisavaatimusUpdateCallback = (
  lisavaatimukset: KelpoisuudenLisavaatimukset,
) => void;

export type KelpoisuudenLisavaatimukset = {
  olennaisiaEroja?: boolean | null;
  erotKoulutuksessa?: ErotKoulutuksessa | null;
  korvaavaToimenpide?: KorvaavaToimenpide | null;
  ammattikokemusJaElinikainenOppiminen?: AmmattikokemusJaElinikainenOppiminen | null;
  lahtokohtaisetOsaamisenTaydentamisenTavat?: KorvaavaToimenpide | null;
  sovellettuTilanne?: string | null;
  ammattikokemuksenHuomioiminen?: AmmattikokemuksenHuomioiminen | null;
  suomessaSuoritettujenOpintojenHuomioiminen?: SuomessaSuoritettujenOpintojenHuomioiminen | null;
  ammattikokemusJaOpinnotYhdessaKorvaavatKokonaan?: boolean;
  ammattikokemusJaOpinnotYhdessaTasmennys?: string | null;
  muuAmmattiTilannekuvaus?: string | null;
};

export type ErotKoulutuksessa = {
  erot?: NamedBoolean[];
  eroTarkennukset?: Record<string, NamedBoolean[]>;
  muuEro?: boolean;
  muuEroKuvaus?: string | null;
};

export type KelpoisuuskoeSisalto = {
  aihealue1?: boolean;
  aihealue2?: boolean;
  aihealue3?: boolean;
};

export type TaydentavienOpintojenAiheet = {
  kielikasvatus?: boolean;
  matematiikka?: boolean;
  alle3VuotiaidenKasvatus?: boolean;
  ilmaisuJaTaidekasvatus?: boolean;
  ymparistokasvatus?: boolean;
  esiJaAlkuopetus?: boolean;
  katsomusJaEettinenKasvatus?: boolean;
  teknologiakasvatus?: boolean;
};

export type KorvaavaToimenpide = {
  taydentavatOpinnot?: boolean;
  taydentavienOpintojenAiheet?: TaydentavienOpintojenAiheet | null;
  kelpoisuuskoe?: boolean;
  kelpoisuuskoeSisalto?: KelpoisuuskoeSisalto | null;
  sopeutumisaika?: boolean;
  sopeutumiusaikaKestoKk?: string | null;
  kelpoisuuskoeJaSopeutumisaika?: boolean;
  kelpoisuuskoeJaSopeutumisaikaSisalto?: KelpoisuuskoeSisalto | null;
  kelpoisuuskoeJaSopeutumisaikaKestoKk?: string | null;
};

export type AmmattikokemuksenHuomioiminen =
  | 'SuomessaHankittuKokonaan'
  | 'SuomessaHankittuOsittain'
  | 'UlkomaillaHankittuKokonaan'
  | 'UlkomaillaHankittuOsittain'
  | 'SuomessaJaUlkomaillaHankittuKokonaan'
  | 'SuomessaJaUlkomaillaHankittuOsittain'
  | 'EiHuomioida';

export type SuomessaSuoritettujenOpintojenHuomioiminen =
  | 'EiHuomioida'
  | 'KorvaavatOsittain'
  | 'KorvaavatKokonaan';

export type AmmattikokemusJaElinikainenOppiminenKorvaavuus =
  | 'Taysi'
  | 'Osittainen'
  | 'Ei';

export type AmmattikokemusJaElinikainenOppiminen = {
  lisatieto?: string | null;
  korvaavuusAmmattikokemus?: AmmattikokemusJaElinikainenOppiminenKorvaavuus | null;
  korvaavuusElinikainenOppiminen?: AmmattikokemusJaElinikainenOppiminenKorvaavuus | null;
  korvaavuusAmmattikokemusJaElinikainenOppiminenYhdessa?: boolean;
  korvaavaToimenpide?: KorvaavaToimenpide | null;
};

export type KielteisenPaatoksenPerustelut = {
  epavirallinenKorkeakoulu?: boolean;
  epavirallinenTutkinto?: boolean;
  eiVastaaSuomessaSuoritettavaaTutkintoa?: boolean;
  tutkintoEiVastaaTasoltaanSuomessaSuoritettavaaTutkintoa?: boolean;
  tutkintoEiVastaaSisalloltaanSuomessaSuoritettavaaTutkintoa?: boolean;
  opinnotEiVastaaTasoltaanSuomessaSuoritettaviaOpintoja?: boolean;
  opinnotEiVastaaSisalloltaanSuomessaSuoritettaviaOpintoja?: boolean;
  eiEuTaiEtaKansalainenEikaRinnastettavaaAsiakirjaa?: boolean;
  eiApMukainenTutkintoTaiHaettuaPatevyytta?: boolean;
  koulutusEiVastaaApMukaistaTutkintoaEikaTaydennettavissaKorvaavillaToimenpiteilla?: boolean;
  muuPerustelu?: boolean;
  muuPerusteluKuvaus?: string | null;
};

export type PaatosTietoOptionGroup = {
  kelpoisuusOptions: TreeOption<TranslatedName>[];
  riittavatOpinnotOptions: TreeOption<TranslatedName>[];
  tiettyTutkintoTaiOpinnotOptions: TreeOption<TranslatedName>[];
};

export type Direktiivitaso =
  | 'a_1384_2015_patevyystaso_1'
  | 'b_1384_2015_patevyystaso_2'
  | 'c_1384_2015_patevyystaso_3'
  | 'd_1384_2015_patevyystaso_4'
  | 'e_1384_2015_patevyystaso_5';

export type KelpoisuusUpdateCallback = (
  kelpoisuus: Partial<Kelpoisuus>,
) => void;

export type Kelpoisuus = {
  id?: string;
  kelpoisuus?: string;
  muuAmmattiKuvaus?: string;
  opetettavaAine?: string;
  direktiivitaso?: Direktiivitaso | null;
  kansallisestiVaadittavaDirektiivitaso?: Direktiivitaso | null;
  direktiivitasoLisatiedot?: string | null;
  myonteisenPaatoksenLisavaatimukset?: KelpoisuudenLisavaatimukset;
} & MyonteinenTaiKielteinenPaatos;

export type KorvaavaToimenpideDto = {
  suoritusTila?: 'myonteinen' | 'kielteinen' | 'peruttu' | 'nollattu';
  esittelijanHuomioita?: string;
};
