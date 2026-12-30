export type HakemuspalveluSisaltoId = {
  generatedId: string;
  definedIds: string[];
};

const createId = (
  generatedId: string,
  ...definedIds: string[]
): HakemuspalveluSisaltoId => {
  return { generatedId, definedIds };
};

export const paatosJaAsiointikieli: HakemuspalveluSisaltoId = createId(
  '0d23f1d1-1aa5-4dcb-9234-28c593441935',
  'paatos-ja-asiointikieli',
);
export const paatosKieli: HakemuspalveluSisaltoId = createId(
  '82c7260d-ebf0-4521-8f18-ad37e5490670',
  'paatos-kieli',
);
export const asiointiKieli: HakemuspalveluSisaltoId = createId(
  '9b5f4057-0b3e-45ae-827d-12d877822d4a',
  'asiointi-kieli',
);

// Tietojen oikeellisuus ja todistusten aitous
export const oikeellisuusJaAitous: HakemuspalveluSisaltoId = createId(
  '9e94bfe6-5855-43fc-bd80-d5b74741decb',
  'oikeellisuus-ja-aitous',
);

export const tutkintoTaiKoulutus: HakemuspalveluSisaltoId = createId(
  '89e89dff-25b2-4177-b078-fcaf0c9d2589',
  'tutkinto-tai-koulutus',
);

export const ylinTutkinto: HakemuspalveluSisaltoId = createId(
  'f1882e83-2836-440d-a197-4950571e798a',
  'ylin-tutkinto',
);

export const alemmatTutkinnot: HakemuspalveluSisaltoId = createId(
  '216fb38b-7864-4eec-84be-356b420c9167',
  'alemmat-tutkinnot',
);

export const muutTutkinnot: HakemuspalveluSisaltoId = createId(
  '142b4364-1b26-4c95-a98c-d500edf2fcfa',
  'muut-tutkinnot',
);

export const paaTutkinto: HakemuspalveluSisaltoId = createId(
  'b079137e-c594-4dd6-ad3c-4633f7eb0e3f',
  'paa-tutkinto',
);

export const muutSuoritetutTutkinnot: HakemuspalveluSisaltoId = createId(
  '6ce0c6b8-2e66-409f-bc02-dbbe15466bdc',
  'muut-suoritetut-tutkinnot',
);

export const muutOpinnot: HakemuspalveluSisaltoId = createId(
  'e6a876c0-7069-484e-b5b5-dea7c3f5f1eb',
  'muut-opinnot',
);

// Tutkinto field IDs for extracting original Ataru form values
export const tutkintoNimiKeys = {
  tutkinto1: createId(
    'ea25df4f-52a8-4540-83b7-19dffdd353f7',
    'tutu-first-degree-name',
  ),
  tutkinto2: createId(
    'd7eb503d-44f0-4445-8eb1-5e65c22fe764',
    'tutu-second-degree-name',
  ),
  tutkinto3: createId(
    '8a75125b-0677-4695-b76a-ed058a602b0a',
    'tutu-third-degree-name',
  ),
};

export const tutkintoOppilaitosKeys = {
  tutkinto1: createId(
    'f79acf0e-d410-4948-9e0a-84596b092d32',
    'tutu-first-degree-school',
  ),
  tutkinto2: createId(
    'f369367d-300a-4b36-b19b-91f3f72c841d',
    'tutu-second-degree-school',
  ),
  tutkinto3: createId(
    '3feb11ad-354e-443f-9bcf-4cb23ca8079f',
    'tutu-third-degree-school',
  ),
};

export const tutkintoMaaKeys = {
  tutkinto1: createId(
    '6e43a241-a3bd-4625-8035-40768a109461',
    'tutu-first-degree-country',
    'hakemus-maakoodi',
  ),
  tutkinto2: createId(
    '38a35cad-743b-43b8-96d1-e75c9674cc5e',
    'tutu-second-degree-country',
  ),
  tutkinto3: createId(
    'cd00fb20-b4de-4a6a-888e-0aae2c0fb49d',
    'tutu-third-degree-country',
  ),
};

export const muuTutkintoTietoKey: HakemuspalveluSisaltoId = createId(
  '743fd221-6ec7-40d8-9758-7786e7ff2458',
  'tutu-other-degree-text',
);

export const perustiedot: HakemuspalveluSisaltoId = createId(
  '68afefd2-daff-4d74-857c-1736a54eab1b',
  'hakemuksen-perustiedot',
);

export const lopullinenPaatosSuoritukset: HakemuspalveluSisaltoId = createId(
  //'42d23ef4-7e1e-4de6-8d4d-a35d5ef0d786',
  'adfb7a3d-d05c-477b-8d00-820ef2ed7328',
  'lopullinen-paatos-suoritukset',
);
//TODO tähän saattaa tulla myöhemmin muutakin.
export const perustietoOsiot = [perustiedot];

export const todistusAitoustarkistusLupa: HakemuspalveluSisaltoId = createId(
  'c20bb2dc-fc8c-41a9-8897-b08fbfc3c705',
  'todistus-aitoustarkistus-lupa',
);

export const henkilotietojenLiitteet: HakemuspalveluSisaltoId = createId(
  'c3b22d35-514f-4cf6-9a89-dcdba6aedb55',
  'henkilotietojen-liitteet',
);

export const eupatevyys: HakemuspalveluSisaltoId = createId(
  '1d4bb273-0889-401e-aae1-5134a12cf238',
  'eu-patevyys',
);

export const hakemusKoskeeYlataso: HakemuspalveluSisaltoId = createId(
  '68afefd2-daff-4d74-857c-1736a54eab1b',
  'hakemus-koskee-ylataso',
);

export const tutuApplyReason: HakemuspalveluSisaltoId = createId(
  '97840c6c-3642-48d0-9f47-adf9ee1793cc',
  'tutu-apply-reason',
);
