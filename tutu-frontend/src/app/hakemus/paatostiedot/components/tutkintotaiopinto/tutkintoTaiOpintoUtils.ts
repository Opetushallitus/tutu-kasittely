import { SovellettuTilanneOption } from '@/src/app/hakemus/paatostiedot/components/tutkintotaiopinto/SovellettuTilanneSelection';
import {
  ERITYISOPETUS_OPINNOT_KEY,
  KASVATUSTIETEEN_TUTKINTO_KEY,
  KoulutusEroModel,
  KoulutusEroTarkennukset,
  MONIALAISET_OPINNOT_KEY,
  OHJAUS_TEHTAVA_OPINNOT_KEY,
  OIKEUSTIETEEN_MAISTERI_KEY,
  OPETETTAVAN_AINEEN_OPINNOT_KEY,
  OPETTAJAN_PEDAGOGISET_OPINNOT_KEY,
  SOSIAALI_JA_TERVEYSALAN_TUTKINTO_KEY,
  VARHAISKASVATUKSEN_LASTENHOITAJA_OPINNOT_KEY,
  VARHAISKASVATUS_JA_ESIOPETUS_VALMIUS_OPINNOT_KEY,
} from '@/src/app/hakemus/paatostiedot/constants';
import {
  emptyErotKoulutuksessaForModel,
  emptyMyonteisenPaatoksenLisavaatimukset,
  initOrUpdateErotKoulutuksessa,
  initOrUpdateKorvaavaToimenpide,
  shouldShowKorvaavaToimenpide,
} from '@/src/app/hakemus/paatostiedot/paatostietoUtils';
import { TFunction } from '@/src/lib/localization/hooks/useTranslations';
import {
  MyonteisenPaatoksenLisavaatimukset,
  OikeustieteenMaisteriLisavaatimukset,
  OikeustieteenSuomiOpintojenAihealue,
} from '@/src/lib/types/paatos';

export enum ResolvedEntity {
  oikeustieteenMaisteri,
  opetettavaAine,
  opettajanPedagogisetOpinnot,
  erityisopetus,
  oppilasJaOpintoOhjaus,
  kasvatustieteellinenAla,
  sosiaaliJaTerveysAla,
  monialaisetOpinnot,
  ammatillisetValmiudet,
  vakaLastenhoitajaOpinnot,
  muu,
}

export const KEYWORDS_BY_TUTKINTO_TAI_OPINTO = [
  {
    tutkintoTaiOpinto: ResolvedEntity.oikeustieteenMaisteri,
    keyword: OIKEUSTIETEEN_MAISTERI_KEY,
  },
  {
    tutkintoTaiOpinto: ResolvedEntity.opetettavaAine,
    keyword: OPETETTAVAN_AINEEN_OPINNOT_KEY,
  },
  {
    tutkintoTaiOpinto: ResolvedEntity.opettajanPedagogisetOpinnot,
    keyword: OPETTAJAN_PEDAGOGISET_OPINNOT_KEY,
  },
  {
    tutkintoTaiOpinto: ResolvedEntity.erityisopetus,
    keyword: ERITYISOPETUS_OPINNOT_KEY,
  },
  {
    tutkintoTaiOpinto: ResolvedEntity.oppilasJaOpintoOhjaus,
    keyword: OHJAUS_TEHTAVA_OPINNOT_KEY,
  },
  {
    tutkintoTaiOpinto: ResolvedEntity.kasvatustieteellinenAla,
    keyword: KASVATUSTIETEEN_TUTKINTO_KEY,
  },
  {
    tutkintoTaiOpinto: ResolvedEntity.sosiaaliJaTerveysAla,
    keyword: SOSIAALI_JA_TERVEYSALAN_TUTKINTO_KEY,
  },
  {
    tutkintoTaiOpinto: ResolvedEntity.monialaisetOpinnot,
    keyword: MONIALAISET_OPINNOT_KEY,
  },
  {
    tutkintoTaiOpinto: ResolvedEntity.ammatillisetValmiudet,
    keyword: VARHAISKASVATUS_JA_ESIOPETUS_VALMIUS_OPINNOT_KEY,
  },
  {
    tutkintoTaiOpinto: ResolvedEntity.vakaLastenhoitajaOpinnot,
    keyword: VARHAISKASVATUKSEN_LASTENHOITAJA_OPINNOT_KEY,
  },
  { tutkintoTaiOpinto: ResolvedEntity.muu, keyword: '' },
];

export const resolveEntity = (tutkintoTaiOpinto?: string): ResolvedEntity =>
  KEYWORDS_BY_TUTKINTO_TAI_OPINTO.find(
    (item) => item.keyword && (tutkintoTaiOpinto ?? '').includes(item.keyword),
  )?.tutkintoTaiOpinto ?? ResolvedEntity.muu;

export const MUU_SOVELLETTU_TILANNE = 'muu';
export const MUU_KK_SOVELLETTU_TILANNE = 'muuKK';
export const MUU_KM_SOVELLETTU_TILANNE = 'muuKM';
const MUU_SOVELLETUT_TILANTEET = [
  MUU_SOVELLETTU_TILANNE,
  MUU_KK_SOVELLETTU_TILANNE,
  MUU_KM_SOVELLETTU_TILANNE,
];

export const SOVELLETTU_TILANNE_BY_ENTITY: Record<
  ResolvedEntity,
  SovellettuTilanneOption[]
> = {
  [ResolvedEntity.oikeustieteenMaisteri]: [
    { value: '1' },
    { value: '1a' },
    { value: '1b' },
    { value: '2' },
    { value: '2a' },
    { value: '3' },
    { value: '4' },
    { value: '4a' },
    { value: MUU_SOVELLETTU_TILANNE, tKey: 'muuOikeustieteenMaisteri' },
  ],
  [ResolvedEntity.opetettavaAine]: [
    { value: 'aine1', tKey: 'aine', ordinal: '1' },
    { value: 'aine2', tKey: 'aine', ordinal: '2' },
    { value: 'aine3', tKey: 'aine', ordinal: '3' },
    { value: 'aine4', tKey: 'aine', ordinal: '4' },
    { value: 'aine5', tKey: 'aine', ordinal: '5' },
    { value: 'aine6', tKey: 'aine', ordinal: '6' },
  ],
  [ResolvedEntity.opettajanPedagogisetOpinnot]: [
    { value: 'pedagogiset1', tKey: 'pedagogiset', ordinal: '1' },
    { value: 'pedagogiset2', tKey: 'pedagogiset', ordinal: '2' },
    { value: 'pedagogiset3', tKey: 'pedagogiset', ordinal: '3' },
    { value: 'pedagogiset0', tKey: 'pedagogiset', ordinal: '0' },
    { value: MUU_SOVELLETTU_TILANNE, tKey: 'muuPedagogiset' },
  ],
  [ResolvedEntity.erityisopetus]: [
    { value: 'erityisopetus1', tKey: 'erityisopetus', ordinal: '1' },
    { value: 'erityisopetus234', tKey: 'erityisopetus', ordinal: '2/3/4' },
    { value: 'erityisopetus0', tKey: 'erityisopetus', ordinal: '0' },
    { value: MUU_SOVELLETTU_TILANNE, tKey: 'muuErityisopetus' },
  ],
  [ResolvedEntity.oppilasJaOpintoOhjaus]: [],
  [ResolvedEntity.kasvatustieteellinenAla]: [
    { value: 'KK0', tKey: 'KK', ordinal: '0' },
    { value: 'KK1', tKey: 'KK', ordinal: '1' },
    { value: 'KM0', tKey: 'KM', ordinal: '0' },
    { value: 'KM1', tKey: 'KM', ordinal: '1' },
    { value: MUU_KK_SOVELLETTU_TILANNE, tKey: 'muuKK' },
    { value: MUU_KM_SOVELLETTU_TILANNE, tKey: 'muuKM' },
  ],
  [ResolvedEntity.sosiaaliJaTerveysAla]: [
    { value: 'sote1', tKey: 'sote', ordinal: '1' },
    { value: 'sote2', tKey: 'sote', ordinal: '2' },
    { value: 'sote3', tKey: 'sote', ordinal: '3' },
  ],
  [ResolvedEntity.monialaisetOpinnot]: [
    { value: 'monialaiset1', tKey: 'monialaiset', ordinal: '1' },
    { value: 'monialaiset2', tKey: 'monialaiset', ordinal: '2' },
    { value: 'monialaiset3', tKey: 'monialaiset', ordinal: '3' },
    { value: 'monialaiset0', tKey: 'monialaiset', ordinal: '0' },
    { value: MUU_SOVELLETTU_TILANNE, tKey: 'muuMonialaiset' },
  ],
  [ResolvedEntity.ammatillisetValmiudet]: [
    { value: 'vaka1', tKey: 'vaka', ordinal: '1' },
    { value: 'vaka2', tKey: 'vaka', ordinal: '2' },
    { value: 'vaka3', tKey: 'vaka', ordinal: '3' },
    { value: 'vaka0', tKey: 'vaka', ordinal: '0' },
    { value: MUU_SOVELLETTU_TILANNE, tKey: 'muuVaka' },
  ],
  [ResolvedEntity.vakaLastenhoitajaOpinnot]: [
    { value: 'vakaLastenhoitaja1', tKey: 'vakaLastenhoitaja', ordinal: '1' },
    { value: 'vakaLastenhoitaja2', tKey: 'vakaLastenhoitaja', ordinal: '2' },
    { value: 'vakaLastenhoitaja3', tKey: 'vakaLastenhoitaja', ordinal: '3' },
    { value: 'vakaLastenhoitaja0', tKey: 'vakaLastenhoitaja', ordinal: '0' },
    { value: MUU_SOVELLETTU_TILANNE, tKey: 'muuVakaLastenhoitaja' },
  ],
  [ResolvedEntity.muu]: [],
};

const eroModel = (
  eroLkm: number,
  tarkennukset?: KoulutusEroTarkennukset,
): KoulutusEroModel => {
  return {
    id: '',
    yleisetErot: [],
    sisaltaaMuuEro: false,
    kelpoisuusKohtainenEroLkm: eroLkm,
    kelpoisuusKohtainenEroTarkennukset: tarkennukset,
  };
};

export const EROT_KOULUTUKSESSA_BY_ENTITY: Record<
  ResolvedEntity,
  KoulutusEroModel | undefined
> = {
  [ResolvedEntity.oikeustieteenMaisteri]: undefined,
  [ResolvedEntity.opetettavaAine]: eroModel(4, [
    { parentIdx: 1, lkm: 2 },
    { parentIdx: 2, lkm: 2 },
    { parentIdx: 3, lkm: 2 },
    { parentIdx: 4, lkm: 2 },
  ]),
  [ResolvedEntity.opettajanPedagogisetOpinnot]: eroModel(2),
  [ResolvedEntity.erityisopetus]: eroModel(4),
  [ResolvedEntity.oppilasJaOpintoOhjaus]: eroModel(4),
  [ResolvedEntity.kasvatustieteellinenAla]: eroModel(2),
  [ResolvedEntity.sosiaaliJaTerveysAla]: eroModel(4),
  [ResolvedEntity.monialaisetOpinnot]: eroModel(2),
  [ResolvedEntity.ammatillisetValmiudet]: eroModel(2),
  [ResolvedEntity.vakaLastenhoitajaOpinnot]: eroModel(2),
  [ResolvedEntity.muu]: undefined,
};

export const TILANNEKUVAUS_KUVAILU_KEYS_BY_ENTITY: Partial<
  Record<ResolvedEntity, string[]>
> = {
  [ResolvedEntity.erityisopetus]: [
    'hakemus.paatos.paatostyyppi.kelpoisuus.uo.muu.kuvaile.erot',
    'hakemus.paatos.paatostyyppi.kelpoisuus.uo.muu.kuvaile.lahtokohtaisetTaydennysTavat',
    'hakemus.paatos.paatostyyppi.kelpoisuus.uo.muu.kuvaile.ammattikokemuksenHuomioiminen',
    'hakemus.paatos.paatostyyppi.kelpoisuus.uo.muu.kuvaile.suomessaSuoritettujenOpintojenHuomioiminen',
  ],
};

const SOVELLETUT_TILANTEET_WO_EROT_BY_ENTITY: Partial<
  Record<ResolvedEntity, string[]>
> = {
  [ResolvedEntity.opetettavaAine]: ['aine1', 'aine4'],
  [ResolvedEntity.erityisopetus]: ['erityisopetus0'],
  [ResolvedEntity.monialaisetOpinnot]: ['monialaiset0'],
  [ResolvedEntity.ammatillisetValmiudet]: ['vaka0'],
  [ResolvedEntity.opettajanPedagogisetOpinnot]: ['pedagogiset0'],
  [ResolvedEntity.kasvatustieteellinenAla]: ['KK0', 'KM0'],
  [ResolvedEntity.vakaLastenhoitajaOpinnot]: ['vakaLastenhoitaja0'],
};

export const shouldShowLisavalinnat = (
  entity: ResolvedEntity,
  sovellettuTilanne?: string | null,
) => {
  if (
    sovellettuTilanne &&
    SOVELLETUT_TILANTEET_WO_EROT_BY_ENTITY[entity]?.includes(sovellettuTilanne)
  ) {
    return false;
  }
  return entity !== ResolvedEntity.oikeustieteenMaisteri;
};

const ENTITIES_WITH_MUU_TILANNEKUVAUS = [
  ResolvedEntity.erityisopetus,
  ResolvedEntity.monialaisetOpinnot,
  ResolvedEntity.ammatillisetValmiudet,
  ResolvedEntity.kasvatustieteellinenAla,
  ResolvedEntity.opettajanPedagogisetOpinnot,
  ResolvedEntity.vakaLastenhoitajaOpinnot,
];

export const shouldShowTilannekuvaus = (
  entity: ResolvedEntity,
  sovellettuTilanne?: string | null,
) =>
  ENTITIES_WITH_MUU_TILANNEKUVAUS.includes(entity) &&
  !!sovellettuTilanne &&
  MUU_SOVELLETUT_TILANTEET.includes(sovellettuTilanne);

export const shouldShowTaydentavienOpintojenAiheet = (entity: ResolvedEntity) =>
  entity === ResolvedEntity.ammatillisetValmiudet;

const KOULUTUSERO_TARKENNUS_KIINTEAT_KAANNOSAVAIMET: Record<
  string,
  string | undefined
> = {
  'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.ero1.tarkennus1':
    'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.laajuus',
  'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.ero1.tarkennus2':
    'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.sisalto',
  'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.ero2.tarkennus1':
    'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.laajuus',
  'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.ero2.tarkennus2':
    'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.sisalto',
  'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.ero3.tarkennus1':
    'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.laajuus',
  'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.ero3.tarkennus2':
    'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.sisalto',
  'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.ero4.tarkennus1':
    'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.laajuus',
  'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.ero4.tarkennus2':
    'hakemus.paatos.myonteinenPaatos.uo.erotKoulutuksessa.opetettavaAine.sisalto',
};

export const translationForEroTarkennus = (t: TFunction, tKey: string) => {
  const fixedKey = KOULUTUSERO_TARKENNUS_KIINTEAT_KAANNOSAVAIMET[tKey];
  return fixedKey ? t(fixedKey) : t(tKey);
};

export const newLaajuusValue = (
  currentValue?: number | null,
  numberValue?: number | null,
): number | null | undefined => {
  if (numberValue === undefined) return currentValue;
  return numberValue;
};

export const emptyOikeustieteenMaisterinOpinnot =
  (): OikeustieteenMaisteriLisavaatimukset => ({
    tallinnassaSuoritettujaOpintoja: false,
    isTallinnaOpintojenLaajuusModified: false,
    eurooppaOpintojaSisallossa: false,
    eurooppaOpintojaKokonaismaarassa: false,
    suomiOpintojaSisallossa: false,
    suomiOpintojaLaajuudessa: false,
  });

export const presetSuomiOpintojenAihealue = (
  val: boolean,
): OikeustieteenSuomiOpintojenAihealue => ({
  velvoiteOikeus: val,
  esineOikeus: val,
  perheJaJaamistooikeus: val,
  rikosoikeus: val,
  prosessiOikeus: val,
  valtioSaantooikeus: val,
  hallintoOikeus: val,
});

export const initOrUpdateOikeustieteenMaisteriOpinnot = (
  lisavaatimukset?: OikeustieteenMaisteriLisavaatimukset,
): OikeustieteenMaisteriLisavaatimukset => {
  const tobe = lisavaatimukset
    ? lisavaatimukset
    : emptyOikeustieteenMaisterinOpinnot();
  if (tobe.tallinnassaSuoritettujaOpintoja) {
    if (!tobe.isTallinnaOpintojenLaajuusModified) {
      tobe.tallinnaOpintojenLaajuus = 10;
    }
  } else {
    tobe.tallinnaOpintojenLaajuus = null;
    tobe.isTallinnaOpintojenLaajuusModified = false;
  }

  if (!tobe.eurooppaOpintojaSisallossa) {
    tobe.eurooppaOpintojenSisallonLisatieto = null;
  }
  if (!tobe.eurooppaOpintojaKokonaismaarassa) {
    tobe.eurooppaOpintojenLaajuus = null;
  }

  if (tobe.suomiOpintojaSisallossa) {
    tobe.suomiOpintojenAihealueet =
      tobe.suomiOpintojenAihealueet ?? presetSuomiOpintojenAihealue(false);
  } else {
    tobe.suomiOpintojenAihealueet = null;
    tobe.suomiOpintojenSisallonLisatieto = null;
  }

  if (!tobe.suomiOpintojaLaajuudessa) {
    tobe.suomiOpintojenLaajuus = null;
  }

  return tobe;
};

export const initOrUpdateTutkintoTaiOpintoMyonteinenUo = (
  currentEntity: ResolvedEntity,
  updated: Partial<MyonteisenPaatoksenLisavaatimukset>,
  current?: MyonteisenPaatoksenLisavaatimukset,
): MyonteisenPaatoksenLisavaatimukset => {
  if (
    updated.sovellettuTilanne &&
    (current?.sovellettuTilanne ?? null) !== updated.sovellettuTilanne
  ) {
    return initOrUpdateTutkintoTaiOpintoMyonteinenUo(
      currentEntity,
      {},
      {
        ...emptyMyonteisenPaatoksenLisavaatimukset(),
        sovellettuTilanne: updated.sovellettuTilanne,
      },
    );
  }

  if (currentEntity === ResolvedEntity.oikeustieteenMaisteri) {
    return {
      ...emptyMyonteisenPaatoksenLisavaatimukset(),
      sovellettuTilanne: current?.sovellettuTilanne ?? null,
      oikeustieteenMaisteriLisavaatimukset:
        initOrUpdateOikeustieteenMaisteriOpinnot({
          ...emptyOikeustieteenMaisterinOpinnot(),
          ...current?.oikeustieteenMaisteriLisavaatimukset,
          ...updated.oikeustieteenMaisteriLisavaatimukset,
        }),
    };
  }

  if (shouldShowTilannekuvaus(currentEntity, current?.sovellettuTilanne)) {
    return {
      ...emptyMyonteisenPaatoksenLisavaatimukset(),
      sovellettuTilanne: current?.sovellettuTilanne ?? null,
      muuTilannekuvaus:
        updated.muuTilannekuvaus ?? current?.muuTilannekuvaus ?? null,
    };
  }

  const tobe = {
    ...emptyMyonteisenPaatoksenLisavaatimukset(),
    ...current,
    ...updated,
  };

  if (EROT_KOULUTUKSESSA_BY_ENTITY[currentEntity]) {
    tobe.erotKoulutuksessa = initOrUpdateErotKoulutuksessa(
      {
        ...emptyErotKoulutuksessaForModel(
          EROT_KOULUTUKSESSA_BY_ENTITY[currentEntity],
        ),
        ...current?.erotKoulutuksessa,
      },
      updated.erotKoulutuksessa,
    );
  } else {
    tobe.erotKoulutuksessa = null;
  }
  tobe.lahtokohtaisetOsaamisenTaydentamisenTavat =
    initOrUpdateKorvaavaToimenpide(
      tobe.lahtokohtaisetOsaamisenTaydentamisenTavat,
    );
  if (shouldShowKorvaavaToimenpide(tobe)) {
    tobe.korvaavaToimenpide = initOrUpdateKorvaavaToimenpide(
      tobe.korvaavaToimenpide,
    );
  } else {
    tobe.korvaavaToimenpide = null;
  }
  if (!tobe.ammattikokemusJaOpinnotYhdessaKorvaavatKokonaan) {
    tobe.ammattikokemusJaOpinnotYhdessaTasmennys = null;
  }
  return tobe;
};
