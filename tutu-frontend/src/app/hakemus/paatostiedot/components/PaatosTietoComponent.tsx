import { Stack } from '@mui/material';
import { OphCheckbox } from '@opetushallitus/oph-design-system';
import React, { useEffect, useState } from 'react';

import { KelpoisuusList } from '@/src/app/hakemus/paatostiedot/components/kelpoisuus/KelpoisuusList';
import { MyonteinenTaiKielteinenPaatosComponent } from '@/src/app/hakemus/paatostiedot/components/MyonteinenTaiKielteinenPaatosComponent';
import { SovellettuLakiComponent } from '@/src/app/hakemus/paatostiedot/components/SovellettuLakiComponent';
import { TasoPaatoksenPerusteetComponent } from '@/src/app/hakemus/paatostiedot/components/TasoPaatoksenPerusteetComponent';
import { RinnastettavatTutkinnotTaiOpinnotList } from '@/src/app/hakemus/paatostiedot/components/tutkintotaiopinto/RinnastettavatTutkinnotTaiOpinnotList';
import {
  kielteisenPaatoksenTutkinnonTasoOptions,
  paatostyyppiOptions,
  tutkinnonTasoOptions,
  tutkintoOptions,
} from '@/src/app/hakemus/paatostiedot/constants';
import { emptyKielteisenPaatoksenPerustelut } from '@/src/app/hakemus/paatostiedot/paatostietoUtils';
import { OphSelectFormFieldPatched } from '@/src/components/OphSelectFormFieldPatched';
import { TFunction } from '@/src/lib/localization/hooks/useTranslations';
import {
  PaatosTieto,
  PaatosTietoOptionGroup,
  Paatostyyppi,
  SovellettuLaki,
  TutkintoTaso,
} from '@/src/lib/types/paatos';
import { Tutkinto } from '@/src/lib/types/tutkinto';

interface PaatosTietoProps {
  t: TFunction;
  paatosTieto: PaatosTieto;
  paatosTietoOptions: PaatosTietoOptionGroup;
  updatePaatosTietoAction: (
    updatedPaatosTieto: PaatosTieto,
    immediateSave?: boolean,
  ) => void;
  tutkinnot: Tutkinto[];
}

export const PaatosTietoComponent = ({
  t,
  paatosTieto,
  paatosTietoOptions,
  updatePaatosTietoAction,
  tutkinnot,
}: PaatosTietoProps) => {
  const [currentPaatosTieto, setCurrentPaatosTieto] =
    useState<PaatosTieto>(paatosTieto);

  useEffect(() => {
    setCurrentPaatosTieto(paatosTieto);
  }, [paatosTieto]);

  const handlePaatosTyyppiChange = (paatosTyyppi: Paatostyyppi) => {
    const initial = {
      ...currentPaatosTieto,
      paatosTyyppi: paatosTyyppi,
      kelpoisuudet: [],
      rinnastettavatTutkinnotTaiOpinnot: [],
      myonteinenPaatos: undefined,
      kielteisenPaatoksenPerustelut: emptyKielteisenPaatoksenPerustelut(),
      tutkintoTaso: null,
      perusteTutkinnonSijoittuminen: false,
      perusteOpintojenLaajuusJaVaativuus: false,
    };

    switch (paatosTyyppi) {
      case 'Taso':
      case 'TiettyTutkintoTaiOpinnot':
        updatePaatosTietoAction({
          ...initial,
          sovellettuLaki: 'uo' as SovellettuLaki,
        });
        break;
      case 'Kelpoisuus':
        updatePaatosTietoAction({
          ...initial,
          sovellettuLaki: undefined,
        });
        break;
      case 'RiittavatOpinnot':
        updatePaatosTietoAction({
          ...initial,
          paatosTyyppi: paatosTyyppi,
          sovellettuLaki: 'ro' as SovellettuLaki,
        });
        break;
    }
  };

  const handleSovellettuLakiChange = (sovellettuLaki: string) => {
    updatePaatosTietoAction({
      ...currentPaatosTieto,
      sovellettuLaki: sovellettuLaki as SovellettuLaki,
      kelpoisuudet: [],
      rinnastettavatTutkinnotTaiOpinnot: [],
    });
  };

  return (
    <Stack direction={'column'} spacing={2}>
      <OphSelectFormFieldPatched
        placeholder={t('yleiset.valitse')}
        label={t('hakemus.paatos.paatostyyppi.otsikko')}
        options={paatostyyppiOptions(t)}
        value={currentPaatosTieto.paatosTyyppi || ''}
        onChange={(event) =>
          handlePaatosTyyppiChange(event.target.value as Paatostyyppi)
        }
        data-testid={'paatos-paatostyyppi-dropdown'}
        inputProps={{ 'aria-label': t('hakemus.paatos.paatostyyppi.otsikko') }}
      />
      <SovellettuLakiComponent
        t={t}
        paatostieto={currentPaatosTieto}
        handleChange={handleSovellettuLakiChange}
      />
      {currentPaatosTieto.sovellettuLaki &&
        (currentPaatosTieto.paatosTyyppi === 'Kelpoisuus' ||
          currentPaatosTieto.paatosTyyppi === 'Taso') && (
          <>
            <OphSelectFormFieldPatched
              placeholder={t('yleiset.valitse')}
              label={t('hakemus.paatos.tutkinto.nimi')}
              options={tutkintoOptions(t, tutkinnot)}
              clearable
              value={currentPaatosTieto.tutkintoId || ''}
              onChange={(event) =>
                updatePaatosTietoAction({
                  ...currentPaatosTieto,
                  tutkintoId: event.target.value || undefined,
                  lisaaTutkintoPaatostekstiin: event.target.value
                    ? currentPaatosTieto.lisaaTutkintoPaatostekstiin
                    : false,
                })
              }
              data-testid={'paatos-tutkintonimi-dropdown'}
            />
            {currentPaatosTieto.tutkintoId && (
              <OphCheckbox
                data-testid={`paatos-lisaa-tutkinto-paatostekstiin-checkbox`}
                checked={
                  currentPaatosTieto.lisaaTutkintoPaatostekstiin || false
                }
                label={t('hakemus.paatos.tutkinto.lisaaTutkintoPaatosTekstiin')}
                onChange={(event) =>
                  updatePaatosTietoAction({
                    ...currentPaatosTieto,
                    lisaaTutkintoPaatostekstiin: event.target.checked,
                  })
                }
              />
            )}
            {currentPaatosTieto.paatosTyyppi === 'Taso' && (
              <>
                <MyonteinenTaiKielteinenPaatosComponent
                  myonteinenPaatos={paatosTieto.myonteinenPaatos}
                  kielteisenPaatoksenPerustelut={
                    paatosTieto.kielteisenPaatoksenPerustelut
                  }
                  updateMyonteinenPaatos={(paatos) =>
                    updatePaatosTietoAction({
                      ...currentPaatosTieto,
                      ...paatos,
                      // Myönteisellä ja kielteisellä on eri optionsit
                      tutkintoTaso: null,
                      perusteTutkinnonSijoittuminen: false,
                      perusteOpintojenLaajuusJaVaativuus: false,
                    })
                  }
                  updateKielteisenPaatoksenPerustelut={(perustelut) =>
                    updatePaatosTietoAction({
                      ...currentPaatosTieto,
                      kielteisenPaatoksenPerustelut: perustelut,
                    })
                  }
                  t={t}
                  paatosTyyppi={currentPaatosTieto.paatosTyyppi}
                />
                {currentPaatosTieto.myonteinenPaatos != null && (
                  <OphSelectFormFieldPatched
                    placeholder={t('yleiset.valitse')}
                    label={t('hakemus.paatos.tutkinto.tutkinnonTaso')}
                    options={
                      currentPaatosTieto.myonteinenPaatos
                        ? tutkinnonTasoOptions(t)
                        : kielteisenPaatoksenTutkinnonTasoOptions(t)
                    }
                    value={currentPaatosTieto.tutkintoTaso || ''}
                    onChange={(event) =>
                      updatePaatosTietoAction({
                        ...currentPaatosTieto,
                        tutkintoTaso: event.target.value as TutkintoTaso,
                      })
                    }
                    data-testid={'paatos-tutkintotaso-dropdown'}
                  />
                )}
                {currentPaatosTieto.myonteinenPaatos != null && (
                  <TasoPaatoksenPerusteetComponent
                    t={t}
                    paatosTieto={currentPaatosTieto}
                    updatePaatosTietoAction={updatePaatosTietoAction}
                  />
                )}
              </>
            )}
          </>
        )}
      {(currentPaatosTieto.paatosTyyppi === 'RiittavatOpinnot' ||
        currentPaatosTieto.paatosTyyppi === 'TiettyTutkintoTaiOpinnot') && (
        <RinnastettavatTutkinnotTaiOpinnotList
          t={t}
          paatosTieto={currentPaatosTieto}
          paatosTietoOptions={paatosTietoOptions}
          rinnastettavatTutkinnotTaiOpinnot={
            currentPaatosTieto.rinnastettavatTutkinnotTaiOpinnot
          }
          updatePaatosTietoAction={updatePaatosTietoAction}
        />
      )}
      {currentPaatosTieto.paatosTyyppi === 'Kelpoisuus' &&
        currentPaatosTieto.sovellettuLaki && (
          <KelpoisuusList
            t={t}
            paatosTieto={currentPaatosTieto}
            updatePaatosTietoAction={updatePaatosTietoAction}
            kelpoisuusOptions={paatosTietoOptions?.kelpoisuusOptions || []}
          />
        )}
    </Stack>
  );
};
