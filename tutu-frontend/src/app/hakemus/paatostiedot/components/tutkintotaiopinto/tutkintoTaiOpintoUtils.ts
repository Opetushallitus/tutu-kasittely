import {
  SovellettuTilanneKind,
  SovellettuTilanneOption,
} from '@/src/app/hakemus/paatostiedot/components/tutkintotaiopinto/SovellettuTilanneSelection';
import {
  ERITYISOPETUS_OPINNOT_KEY,
  KASVATUSTIETEEN_TUTKINTO_KEY,
  KoulutusEroModel,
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
    // Oikeustieteen maisterilla on oma käsittelypolkunsa, joten 'muu' ei ole tilannekuvaus
    { value: 'muu', tKey: 'muuOikeustieteenMaisteri' },
  ],
  [ResolvedEntity.opetettavaAine]: [
    { value: 'aine60', tKey: 'aine', ordinal: '60', kind: 'eiEroja' },
    { value: 'aine60A', tKey: 'aine', ordinal: '60 A' },
    { value: 'aine60B', tKey: 'aine', ordinal: '60 B' },
    { value: 'muuAine60', tKey: 'muuAine60', kind: 'tilannekuvaus' },
    { value: 'aine120', tKey: 'aine', ordinal: '120', kind: 'eiEroja' },
    { value: 'aine120A', tKey: 'aine', ordinal: '120 A' },
    { value: 'muuAine120', tKey: 'muuAine120', kind: 'tilannekuvaus' },
  ],
  [ResolvedEntity.opettajanPedagogisetOpinnot]: [
    { value: 'pedagogiset1', tKey: 'pedagogiset', ordinal: '1' },
    { value: 'pedagogiset2', tKey: 'pedagogiset', ordinal: '2' },
    { value: 'pedagogiset3', tKey: 'pedagogiset', ordinal: '3' },
    {
      value: 'pedagogiset0',
      tKey: 'pedagogiset',
      ordinal: '0',
      kind: 'eiEroja',
    },
    { value: 'muu', tKey: 'muuPedagogiset', kind: 'tilannekuvaus' },
  ],
  [ResolvedEntity.erityisopetus]: [
    { value: 'erityisopetus1', tKey: 'erityisopetus', ordinal: '1' },
    { value: 'erityisopetus234', tKey: 'erityisopetus', ordinal: '2/3/4' },
    {
      value: 'erityisopetus0',
      tKey: 'erityisopetus',
      ordinal: '0',
      kind: 'eiEroja',
    },
    { value: 'muu', tKey: 'muuErityisopetus', kind: 'tilannekuvaus' },
  ],
  [ResolvedEntity.oppilasJaOpintoOhjaus]: [],
  [ResolvedEntity.kasvatustieteellinenAla]: [
    { value: 'KK0', tKey: 'KK', ordinal: '0', kind: 'eiEroja' },
    { value: 'KK1', tKey: 'KK', ordinal: '1' },
    { value: 'KM0', tKey: 'KM', ordinal: '0', kind: 'eiEroja' },
    { value: 'KM1', tKey: 'KM', ordinal: '1' },
    { value: 'muuKK', tKey: 'muuKK', kind: 'tilannekuvaus' },
    { value: 'muuKM', tKey: 'muuKM', kind: 'tilannekuvaus' },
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
    {
      value: 'monialaiset0',
      tKey: 'monialaiset',
      ordinal: '0',
      kind: 'eiEroja',
    },
    { value: 'muu', tKey: 'muuMonialaiset', kind: 'tilannekuvaus' },
  ],
  [ResolvedEntity.ammatillisetValmiudet]: [
    { value: 'vaka1', tKey: 'vaka', ordinal: '1' },
    { value: 'vaka2', tKey: 'vaka', ordinal: '2' },
    { value: 'vaka3', tKey: 'vaka', ordinal: '3' },
    { value: 'vaka0', tKey: 'vaka', ordinal: '0', kind: 'eiEroja' },
    { value: 'muu', tKey: 'muuVaka', kind: 'tilannekuvaus' },
  ],
  [ResolvedEntity.vakaLastenhoitajaOpinnot]: [
    { value: 'vakaLastenhoitaja1', tKey: 'vakaLastenhoitaja', ordinal: '1' },
    { value: 'vakaLastenhoitaja2', tKey: 'vakaLastenhoitaja', ordinal: '2' },
    { value: 'vakaLastenhoitaja3', tKey: 'vakaLastenhoitaja', ordinal: '3' },
    {
      value: 'vakaLastenhoitaja0',
      tKey: 'vakaLastenhoitaja',
      ordinal: '0',
      kind: 'eiEroja',
    },
    { value: 'muu', tKey: 'muuVakaLastenhoitaja', kind: 'tilannekuvaus' },
  ],
  [ResolvedEntity.muu]: [],
};

const eroModel = (
  eroLkm: number,
  yleisetErot: string[] = [],
): KoulutusEroModel => {
  return {
    id: '',
    yleisetErot,
    sisaltaaMuuEro: false,
    kelpoisuusKohtainenEroLkm: eroLkm,
  };
};

export const EROT_KOULUTUKSESSA_BY_ENTITY: Record<
  ResolvedEntity,
  KoulutusEroModel | undefined
> = {
  [ResolvedEntity.oikeustieteenMaisteri]: undefined,
  [ResolvedEntity.opetettavaAine]: eroModel(0, [
    'laajuus',
    'vaativuus',
    'sisalto',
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

const KUVAILU_KEYS_WITH_HUOMIOIMISET = [
  'hakemus.paatos.paatostyyppi.kelpoisuus.uo.muu.kuvaile.erot',
  'hakemus.paatos.paatostyyppi.kelpoisuus.uo.muu.kuvaile.lahtokohtaisetTaydennysTavat',
  'hakemus.paatos.paatostyyppi.kelpoisuus.uo.muu.kuvaile.ammattikokemuksenHuomioiminen',
  'hakemus.paatos.paatostyyppi.kelpoisuus.uo.muu.kuvaile.suomessaSuoritettujenOpintojenHuomioiminen',
];

export const TILANNEKUVAUS_KUVAILU_KEYS_BY_ENTITY: Partial<
  Record<ResolvedEntity, string[]>
> = {
  [ResolvedEntity.erityisopetus]: KUVAILU_KEYS_WITH_HUOMIOIMISET,
  [ResolvedEntity.opetettavaAine]: KUVAILU_KEYS_WITH_HUOMIOIMISET,
};

const sovellettuTilanneKind = (
  entity: ResolvedEntity,
  sovellettuTilanne?: string | null,
): SovellettuTilanneKind | undefined =>
  SOVELLETTU_TILANNE_BY_ENTITY[entity].find(
    (option) => option.value === sovellettuTilanne,
  )?.kind;

export const shouldShowLisavalinnat = (
  entity: ResolvedEntity,
  sovellettuTilanne?: string | null,
) =>
  entity !== ResolvedEntity.oikeustieteenMaisteri &&
  sovellettuTilanneKind(entity, sovellettuTilanne) !== 'eiEroja';

export const shouldShowTilannekuvaus = (
  entity: ResolvedEntity,
  sovellettuTilanne?: string | null,
) => sovellettuTilanneKind(entity, sovellettuTilanne) === 'tilannekuvaus';

export const shouldShowTaydentavienOpintojenAiheet = (entity: ResolvedEntity) =>
  entity === ResolvedEntity.ammatillisetValmiudet;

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
