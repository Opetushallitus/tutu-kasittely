import { Stack, useTheme } from '@mui/material';
import {
  OphCheckbox,
  OphFormFieldWrapper,
} from '@opetushallitus/oph-design-system';
import React from 'react';

import { TFunction } from '@/src/lib/localization/hooks/useTranslations';
import { PaatosTieto } from '@/src/lib/types/paatos';

interface TasoPaatoksenPerusteetComponentProps {
  t: TFunction;
  paatosTieto: PaatosTieto;
  updatePaatosTietoAction: (updatedPaatosTieto: PaatosTieto) => void;
}

export const TasoPaatoksenPerusteetComponent = ({
  t,
  paatosTieto,
  updatePaatosTietoAction,
}: TasoPaatoksenPerusteetComponentProps) => {
  const theme = useTheme();
  const tutkinnonSijoittuminen =
    paatosTieto.perusteTutkinnonSijoittuminen || false;

  return (
    <OphFormFieldWrapper
      label={t('hakemus.paatos.tasoPaatoksenPerusteet.otsikko')}
      sx={{ flexDirection: 'column', gap: theme.spacing(2) }}
      renderInput={() => (
        <Stack direction="column" spacing={1}>
          <OphCheckbox
            data-testid="paatos-peruste-tutkinnon-sijoittuminen-checkbox"
            label={t(
              'hakemus.paatos.tasoPaatoksenPerusteet.tutkinnonSijoittuminen',
            )}
            checked={tutkinnonSijoittuminen}
            onChange={(e) =>
              updatePaatosTietoAction({
                ...paatosTieto,
                perusteTutkinnonSijoittuminen: e.target.checked,
                // Toinen peruste edellyttää että ensimmäinen on valittu
                perusteOpintojenLaajuusJaVaativuus: e.target.checked
                  ? paatosTieto.perusteOpintojenLaajuusJaVaativuus
                  : false,
              })
            }
          />
          <OphCheckbox
            data-testid="paatos-peruste-opintojen-laajuus-ja-vaativuus-checkbox"
            label={t(
              'hakemus.paatos.tasoPaatoksenPerusteet.opintojenLaajuusJaVaativuus',
            )}
            checked={paatosTieto.perusteOpintojenLaajuusJaVaativuus || false}
            disabled={!tutkinnonSijoittuminen}
            onChange={(e) =>
              updatePaatosTietoAction({
                ...paatosTieto,
                perusteOpintojenLaajuusJaVaativuus: e.target.checked,
              })
            }
          />
        </Stack>
      )}
    />
  );
};
