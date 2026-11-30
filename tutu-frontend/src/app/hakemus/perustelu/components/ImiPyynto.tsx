import { Stack } from '@mui/material';
import {
  OphInputFormField,
  OphTypography,
} from '@opetushallitus/oph-design-system';
import React from 'react';

import { CalendarComponent } from '@/src/components/calendar-component';
import { useTranslations } from '@/src/lib/localization/hooks/useTranslations';
import { ImiPyynto } from '@/src/lib/types/APSisalto';

interface ImiPyyntoProps {
  imiPyynto?: ImiPyynto | null;
  updateAction: (imiPyynto: ImiPyynto) => void;
}

export const ImiPyyntoComponent = ({
  imiPyynto,
  updateAction,
}: ImiPyyntoProps) => {
  const { t } = useTranslations();

  const currentImiPyynto = imiPyynto;

  const setField = <K extends keyof ImiPyynto>(key: K, value: ImiPyynto[K]) => {
    const updatedImiPyynto = { ...currentImiPyynto, [key]: value } as ImiPyynto;
    updateAction(updatedImiPyynto);
  };

  const updateImiPyyntoLahetetty = (date: Date | null) => {
    setField('imiPyyntoLahetetty', date ? date.toISOString() : '');
  };

  const updateImiPyyntoVastattu = (date: Date | null) => {
    setField('imiPyyntoVastattu', date ? date.toISOString() : '');
  };

  const pyyntoLahetetty = currentImiPyynto?.imiPyyntoLahetetty
    ? new Date(currentImiPyynto.imiPyyntoLahetetty)
    : null;
  const pyyntoVastattu = currentImiPyynto?.imiPyyntoVastattu
    ? new Date(currentImiPyynto.imiPyyntoVastattu)
    : null;

  return (
    <Stack direction="column" spacing={2}>
      <OphInputFormField
        label={t('hakemus.asiakirjat.imiPyynnot.imiPyyntoNumero')}
        data-testid="imiPyyntoNumero-input"
        sx={{ width: '95%' }}
        value={currentImiPyynto?.imiPyyntoNumero || ''}
        onChange={(e) => setField('imiPyyntoNumero', e.target.value)}
      />
      <Stack direction="row" spacing={2}>
        <CalendarComponent
          setDate={updateImiPyyntoLahetetty}
          selectedValue={pyyntoLahetetty}
          maxDate={pyyntoVastattu}
          label={t('hakemus.asiakirjat.imiPyynnot.imiPyyntoLahetetty')}
          dataTestId="imiPyyntoLahetetty-calendar"
        />
        <OphTypography variant="label"></OphTypography>
        <CalendarComponent
          dataTestId="imiPyyntoVastattu-calendar"
          setDate={updateImiPyyntoVastattu}
          selectedValue={pyyntoVastattu}
          minDate={pyyntoLahetetty}
          label={t('hakemus.asiakirjat.imiPyynnot.imiPyyntoVastattu')}
        />
      </Stack>
    </Stack>
  );
};
