import { Stack } from '@mui/material';
import {
  OphInputFormField,
  OphTypography,
} from '@opetushallitus/oph-design-system';
import React from 'react';

import { TFunction } from '@/src/lib/localization/hooks/useTranslations';
import { SuoritetutToimenpiteetKelpoisuuskoe } from '@/src/lib/types/suoritetutToimenpiteet';

export type SuoritetutToimenpiteetKelpoisuuskoeProps = {
  kelpoisuuskoe: SuoritetutToimenpiteetKelpoisuuskoe;
  onChange: (kelpoisuuskoe: SuoritetutToimenpiteetKelpoisuuskoe) => void;
  t: TFunction;
};

export const SuoritetutToimenpiteetKelpoisuuskoeComponent = ({
  kelpoisuuskoe,
  onChange,
  t,
}: SuoritetutToimenpiteetKelpoisuuskoeProps) => (
  <Stack spacing={2} data-testid="suoritetut-toimenpiteet-kelpoisuuskoe">
    <OphTypography variant="h3">
      {t('hakemus.perustiedot.lopullinenPaatos.kelpoisuuskoe.otsikko')}
    </OphTypography>
    <OphInputFormField
      label={t('hakemus.perustiedot.lopullinenPaatos.kelpoisuuskoe.jarjestaja')}
      sx={{ width: '50%' }}
      value={kelpoisuuskoe.jarjestaja ?? ''}
      onChange={(e) =>
        onChange({ ...kelpoisuuskoe, jarjestaja: e.target.value })
      }
      inputProps={{ 'data-testid': 'kelpoisuuskoe-jarjestaja-input' }}
    />
    <OphInputFormField
      label={t('hakemus.perustiedot.lopullinenPaatos.todistusPvm')}
      sx={{ width: '50%' }}
      value={kelpoisuuskoe.todistusPvm ?? ''}
      onChange={(e) =>
        onChange({ ...kelpoisuuskoe, todistusPvm: e.target.value })
      }
      inputProps={{ 'data-testid': 'kelpoisuuskoe-todistuspvm-input' }}
    />
  </Stack>
);
