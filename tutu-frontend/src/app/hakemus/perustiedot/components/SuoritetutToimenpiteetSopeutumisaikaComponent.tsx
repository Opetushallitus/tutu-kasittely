import { Stack } from '@mui/material';
import {
  OphButton,
  OphInputFormField,
  OphTypography,
} from '@opetushallitus/oph-design-system';
import React from 'react';

import { TFunction } from '@/src/lib/localization/hooks/useTranslations';
import { SuoritetutToimenpiteetSopeutumisaika } from '@/src/lib/types/suoritetutToimenpiteet';

export type SuoritetutToimenpiteetSopeutumisaikaProps = {
  sopeutumisaika: SuoritetutToimenpiteetSopeutumisaika;
  onChange: (sopeutumisaika: SuoritetutToimenpiteetSopeutumisaika) => void;
  t: TFunction;
};

export const SuoritetutToimenpiteetSopeutumisaikaComponent = ({
  sopeutumisaika,
  onChange,
  t,
}: SuoritetutToimenpiteetSopeutumisaikaProps) => {
  const tehtavat = sopeutumisaika.tehtavat ?? [];
  const ajanjaksot = sopeutumisaika.ajanjaksot ?? [];
  const rivit = Math.max(tehtavat.length, ajanjaksot.length);

  const setRivi = (index: number, tehtava: string, ajanjakso: string) => {
    const uudetTehtavat = Array.from(
      { length: rivit },
      (_, i) => tehtavat[i] ?? '',
    );
    const uudetAjanjaksot = Array.from(
      { length: rivit },
      (_, i) => ajanjaksot[i] ?? '',
    );
    uudetTehtavat[index] = tehtava;
    uudetAjanjaksot[index] = ajanjakso;
    onChange({
      ...sopeutumisaika,
      tehtavat: uudetTehtavat,
      ajanjaksot: uudetAjanjaksot,
    });
  };

  const lisaaRivi = () =>
    onChange({
      ...sopeutumisaika,
      tehtavat: [...tehtavat, ''],
      ajanjaksot: [...ajanjaksot, ''],
    });

  const poistaRivi = (index: number) =>
    onChange({
      ...sopeutumisaika,
      tehtavat: tehtavat.filter((_, i) => i !== index),
      ajanjaksot: ajanjaksot.filter((_, i) => i !== index),
    });

  const tekstikentta = (
    key: 'tyonantaja' | 'tyonantajaYhteystiedot' | 'valvoja' | 'todistusPvm',
    label: string,
  ) => (
    <OphInputFormField
      label={label}
      sx={{ width: '50%' }}
      value={sopeutumisaika[key] ?? ''}
      onChange={(e) => onChange({ ...sopeutumisaika, [key]: e.target.value })}
      inputProps={{ 'data-testid': `sopeutumisaika-${key}-input` }}
    />
  );

  return (
    <Stack spacing={2} data-testid="suoritetut-toimenpiteet-sopeutumisaika">
      <OphTypography variant="h3">
        {t('hakemus.perustiedot.lopullinenPaatos.sopeutumisaika.otsikko')}
      </OphTypography>
      {Array.from({ length: rivit }, (_, index) => (
        <Stack key={index} direction="row" spacing={2} alignItems="flex-end">
          <OphInputFormField
            label={t(
              'hakemus.perustiedot.lopullinenPaatos.sopeutumisaika.tehtava',
            )}
            sx={{ width: '40%' }}
            value={tehtavat[index] ?? ''}
            onChange={(e) =>
              setRivi(index, e.target.value, ajanjaksot[index] ?? '')
            }
            inputProps={{ 'data-testid': `sopeutumisaika-tehtava-${index}` }}
          />
          <OphInputFormField
            label={t(
              'hakemus.perustiedot.lopullinenPaatos.sopeutumisaika.ajanjakso',
            )}
            sx={{ width: '40%' }}
            value={ajanjaksot[index] ?? ''}
            onChange={(e) =>
              setRivi(index, tehtavat[index] ?? '', e.target.value)
            }
            inputProps={{ 'data-testid': `sopeutumisaika-ajanjakso-${index}` }}
          />
          <OphButton
            variant="outlined"
            onClick={() => poistaRivi(index)}
            data-testid={`sopeutumisaika-poista-${index}`}
          >
            {t('yleiset.poista')}
          </OphButton>
        </Stack>
      ))}
      <OphButton
        variant="outlined"
        sx={{ alignSelf: 'flex-start' }}
        onClick={lisaaRivi}
        data-testid="sopeutumisaika-lisaa-rivi"
      >
        {t('hakemus.perustiedot.lopullinenPaatos.sopeutumisaika.lisaaRivi')}
      </OphButton>
      {tekstikentta(
        'tyonantaja',
        t('hakemus.perustiedot.lopullinenPaatos.sopeutumisaika.tyonantaja'),
      )}
      {tekstikentta(
        'tyonantajaYhteystiedot',
        t(
          'hakemus.perustiedot.lopullinenPaatos.sopeutumisaika.tyonantajaYhteystiedot',
        ),
      )}
      {tekstikentta(
        'valvoja',
        t('hakemus.perustiedot.lopullinenPaatos.sopeutumisaika.valvoja'),
      )}
      {tekstikentta(
        'todistusPvm',
        t('hakemus.perustiedot.lopullinenPaatos.todistusPvm'),
      )}
    </Stack>
  );
};
