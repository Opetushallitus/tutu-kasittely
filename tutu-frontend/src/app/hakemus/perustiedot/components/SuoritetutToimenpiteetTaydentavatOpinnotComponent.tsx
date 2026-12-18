import { Stack } from '@mui/material';
import {
  OphInputFormField,
  OphTypography,
} from '@opetushallitus/oph-design-system';
import React from 'react';

import { TFunction } from '@/src/lib/localization/hooks/useTranslations';
import { SuoritetutToimenpiteetTaydentavatOpinnot } from '@/src/lib/types/suoritetutToimenpiteet';

export type SuoritetutToimenpiteetTaydentavatOpinnotProps = {
  taydentavatOpinnot: SuoritetutToimenpiteetTaydentavatOpinnot;
  onChange: (
    taydentavatOpinnot: SuoritetutToimenpiteetTaydentavatOpinnot,
  ) => void;
  t: TFunction;
};

export const SuoritetutToimenpiteetTaydentavatOpinnotComponent = ({
  taydentavatOpinnot,
  onChange,
  t,
}: SuoritetutToimenpiteetTaydentavatOpinnotProps) => (
  <Stack spacing={2} data-testid="suoritetut-toimenpiteet-taydentavat-opinnot">
    <OphTypography variant="h3">
      {t('hakemus.perustiedot.lopullinenPaatos.taydentavatOpinnot.otsikko')}
    </OphTypography>
    <OphInputFormField
      label={t(
        'hakemus.perustiedot.lopullinenPaatos.taydentavatOpinnot.jarjestaja',
      )}
      sx={{ width: '50%' }}
      value={taydentavatOpinnot.jarjestaja ?? ''}
      onChange={(e) =>
        onChange({ ...taydentavatOpinnot, jarjestaja: e.target.value })
      }
      inputProps={{ 'data-testid': 'taydentavat-opinnot-jarjestaja-input' }}
    />
    <OphInputFormField
      label={t('hakemus.perustiedot.lopullinenPaatos.todistusPvm')}
      sx={{ width: '50%' }}
      value={taydentavatOpinnot.todistusPvm ?? ''}
      onChange={(e) =>
        onChange({ ...taydentavatOpinnot, todistusPvm: e.target.value })
      }
      inputProps={{ 'data-testid': 'taydentavat-opinnot-todistuspvm-input' }}
    />
  </Stack>
);
