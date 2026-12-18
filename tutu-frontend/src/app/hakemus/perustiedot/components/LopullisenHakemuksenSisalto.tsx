import { Divider, Stack } from '@mui/material';
import { OphInputFormField } from '@opetushallitus/oph-design-system';
import React from 'react';

import { SuoritetutToimenpiteetKelpoisuuskoeComponent } from '@/src/app/hakemus/perustiedot/components/SuoritetutToimenpiteetKelpoisuuskoeComponent';
import { SuoritetutToimenpiteetSopeutumisaikaComponent } from '@/src/app/hakemus/perustiedot/components/SuoritetutToimenpiteetSopeutumisaikaComponent';
import { SuoritetutToimenpiteetTaydentavatOpinnotComponent } from '@/src/app/hakemus/perustiedot/components/SuoritetutToimenpiteetTaydentavatOpinnotComponent';
import { OphSelectFormFieldPatched } from '@/src/components/OphSelectFormFieldPatched';
import { useKoodistoOptions } from '@/src/hooks/useKoodistoOptions';
import { TFunction } from '@/src/lib/localization/hooks/useTranslations';
import { Hakemus } from '@/src/lib/types/hakemus';
import { SuoritetutToimenpiteet } from '@/src/lib/types/suoritetutToimenpiteet';

const onTyhja = (obj?: object | null | undefined): boolean =>
  !obj ||
  Object.values(obj).every(
    (value) =>
      value == null ||
      value === '' ||
      (Array.isArray(value) && value.every((item) => item === '')),
  );

export type LopullisenHakemuksenSisaltoProps = {
  hakemus: Hakemus;
  updateHakemus: (newData: Partial<Hakemus>) => void;
  suoritetutToimenpiteet?: SuoritetutToimenpiteet;
  updateSuoritetutToimenpiteet: (
    newData: Partial<SuoritetutToimenpiteet>,
  ) => void;
  t: TFunction;
};

export const LopullisenHakemuksenSisalto = ({
  hakemus,
  updateHakemus,
  suoritetutToimenpiteet,
  updateSuoritetutToimenpiteet,
  t,
}: LopullisenHakemuksenSisaltoProps) => {
  const { maatJaValtiotOptions } = useKoodistoOptions();

  return (
    <Stack spacing={2}>
      <Divider orientation={'horizontal'} />
      <OphInputFormField
        label={t(
          `hakemus.perustiedot.lopullinenPaatos.vastaavaEhdollinenPaatos`,
        )}
        sx={{ width: '50%' }}
        value={hakemus.lopullinenPaatosVastaavaEhdollinenAsiatunnus || ''}
        onChange={(e) =>
          updateHakemus({
            lopullinenPaatosVastaavaEhdollinenAsiatunnus: e.target.value,
          })
        }
        inputProps={{
          'data-testid': `vastaavaEhdollinenPaatos-input`,
        }}
      />
      <OphSelectFormFieldPatched
        placeholder={t('yleiset.valitse')}
        label={t('hakemus.perustiedot.lopullinenPaatos.suoritusmaa')}
        sx={{ width: '50%' }}
        options={maatJaValtiotOptions}
        value={
          hakemus.lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUri || ''
        }
        onChange={(event) =>
          updateHakemus({
            lopullinenPaatosVastaavaEhdollinenSuoritusmaaKoodiUri:
              event.target.value,
          })
        }
        inputProps={{
          'aria-label': t('hakemus.perustiedot.lopullinenPaatos.suoritusmaa'),
        }}
        data-testid={'suoritusmaa-select'}
      />
      <Divider orientation={'horizontal'} />
      {suoritetutToimenpiteet?.sopeutumisaika &&
        !onTyhja(suoritetutToimenpiteet.sopeutumisaika) && (
          <>
            <SuoritetutToimenpiteetSopeutumisaikaComponent
              sopeutumisaika={suoritetutToimenpiteet.sopeutumisaika}
              onChange={(sopeutumisaika) =>
                updateSuoritetutToimenpiteet({ sopeutumisaika })
              }
              t={t}
            />
            <Divider orientation={'horizontal'} />
          </>
        )}
      {suoritetutToimenpiteet?.kelpoisuuskoe &&
        !onTyhja(suoritetutToimenpiteet.kelpoisuuskoe) && (
          <>
            <SuoritetutToimenpiteetKelpoisuuskoeComponent
              kelpoisuuskoe={suoritetutToimenpiteet.kelpoisuuskoe}
              onChange={(kelpoisuuskoe) =>
                updateSuoritetutToimenpiteet({ kelpoisuuskoe })
              }
              t={t}
            />
            <Divider orientation={'horizontal'} />
          </>
        )}
      {suoritetutToimenpiteet?.taydentavatOpinnot &&
        !onTyhja(suoritetutToimenpiteet.taydentavatOpinnot) && (
          <>
            <SuoritetutToimenpiteetTaydentavatOpinnotComponent
              taydentavatOpinnot={suoritetutToimenpiteet.taydentavatOpinnot}
              onChange={(taydentavatOpinnot) =>
                updateSuoritetutToimenpiteet({ taydentavatOpinnot })
              }
              t={t}
            />
            <Divider orientation={'horizontal'} />
          </>
        )}
    </Stack>
  );
};
