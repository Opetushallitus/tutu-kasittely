import { Stack, useTheme } from '@mui/material';
import { OphTypography } from '@opetushallitus/oph-design-system';
import React, { useEffect } from 'react';

import { EhdollisenHakemuksenSisalto } from '@/src/app/hakemus/perustiedot/components/EhdollisenHakemuksenSisalto';
import { Henkilotiedot } from '@/src/app/hakemus/perustiedot/components/Henkilotiedot';
import { LopullisenHakemuksenSisalto } from '@/src/app/hakemus/perustiedot/components/LopullisenHakemuksenSisalto';
import { Peruutus } from '@/src/app/hakemus/perustiedot/components/Peruutus';
import { FullSpinner } from '@/src/components/FullSpinner';
import { Muistio } from '@/src/components/Muistio';
import { SaveRibbon } from '@/src/components/SaveRibbon';
import { UnsavedChangesGuard } from '@/src/components/UnsavedChangesGuard';
import {
  asiointiKieli,
  paatosJaAsiointikieli,
  paatosKieli,
} from '@/src/constants/hakemuspalveluSisalto';
import { useHakemus } from '@/src/context/HakemusContext';
import { useSuoritetutToimenpiteet } from '@/src/hooks/useSuoritetutToimenpiteet';
import useToaster, { TALLENNA_TOAST_DURATION } from '@/src/hooks/useToaster';
import { findSisaltoQuestionAndAnswer } from '@/src/lib/hakemuspalveluUtils';
import { useTranslations } from '@/src/lib/localization/hooks/useTranslations';
import { HakemusKoskee } from '@/src/lib/types/hakemus';
import { handleFetchError } from '@/src/lib/utils';

export default function PerustietoPage() {
  const theme = useTheme();
  const { t } = useTranslations();
  const { addToast } = useToaster();

  const {
    isLoading,
    isUpdateSuccess,
    isSaving,
    hakemusState: {
      editedData: hakemus,
      hasChanges,
      save,
      updateLocal,
      discard: discardHakemus,
    },
    error,
    updateError,
  } = useHakemus();

  const onLopullinenPaatos =
    hakemus?.hakemusKoskee === HakemusKoskee.LOPULLINEN_PAATOS;

  const {
    suoritetutToimenpiteet,
    paivitaSuoritetutToimenpiteet,
    tallennaSuoritetutToimenpiteet,
    hasChanges: suoritetutToimenpiteetHasChanges,
    discard: discardSuoritetutToimenpiteet,
    isUpdateOngoing: isSavingSuoritetutToimenpiteet,
    isUpdateSuccess: isSuoritetutToimenpiteetUpdateSuccess,
    updateError: suoritetutToimenpiteetUpdateError,
  } = useSuoritetutToimenpiteet(
    onLopullinenPaatos ? hakemus?.hakemusOid : undefined,
  );

  const anyChanges = hasChanges || suoritetutToimenpiteetHasChanges;

  const saveAll = () => {
    if (hasChanges) save();
    if (suoritetutToimenpiteetHasChanges) tallennaSuoritetutToimenpiteet();
  };

  const discardAll = () => {
    discardHakemus();
    discardSuoritetutToimenpiteet();
  };

  useEffect(() => {
    handleFetchError(addToast, error, 'virhe.hakemuksenLataus', t);
    handleFetchError(addToast, updateError, 'virhe.tallennus', t);
    handleFetchError(
      addToast,
      suoritetutToimenpiteetUpdateError,
      'virhe.tallennus',
      t,
    );
  }, [error, updateError, suoritetutToimenpiteetUpdateError, addToast, t]);

  useEffect(() => {
    if (isUpdateSuccess || isSuoritetutToimenpiteetUpdateSuccess) {
      addToast({
        key: 'yleiset.tallennusOnnistui',
        type: 'success',
        message: t('yleiset.tallennusOnnistui'),
        timeMs: TALLENNA_TOAST_DURATION,
      });
    }
  }, [isUpdateSuccess, isSuoritetutToimenpiteetUpdateSuccess, addToast, t]);

  if (error) {
    return <></>;
  }

  if (isLoading || !hakemus) return <FullSpinner></FullSpinner>;

  const [, paatosKieliVal] = findSisaltoQuestionAndAnswer(
    hakemus.sisalto,
    [paatosJaAsiointikieli, paatosKieli],
    'fi',
  );

  const [, asiointiKieliVal] = findSisaltoQuestionAndAnswer(
    hakemus.sisalto,
    [paatosJaAsiointikieli, asiointiKieli],
    'fi',
  );

  return (
    <Stack spacing={2} sx={{ marginRight: theme.spacing(3) }}>
      <UnsavedChangesGuard enabled={anyChanges} onDiscard={discardAll} />
      <OphTypography variant={'h2'} data-testid="perustiedot-otsikko">
        {t('hakemus.perustiedot.otsikko')}
      </OphTypography>
      {onLopullinenPaatos ? (
        <LopullisenHakemuksenSisalto
          hakemus={hakemus}
          t={t}
          updateHakemus={updateLocal}
          suoritetutToimenpiteet={suoritetutToimenpiteet}
          updateSuoritetutToimenpiteet={paivitaSuoritetutToimenpiteet}
        />
      ) : (
        <EhdollisenHakemuksenSisalto hakemus={hakemus} t={t} />
      )}
      <Muistio
        label={t('hakemus.perustiedot.esittelijanHuomioita')}
        sisalto={hakemus.esittelijanHuomioita}
        updateMuistio={(value) => {
          updateLocal({ esittelijanHuomioita: value });
        }}
      />
      <Stack spacing={3} width={'60%'} sx={{ marginBottom: theme.spacing(3) }}>
        <Henkilotiedot
          hakija={hakemus.hakija}
          paatosKieli={paatosKieliVal ?? ''}
          asiointiKieli={asiointiKieliVal ?? ''}
        />
      </Stack>
      <Peruutus hakemus={hakemus} updateHakemus={updateLocal} t={t} />
      <SaveRibbon
        onSave={saveAll}
        isSaving={(isSaving ?? false) || isSavingSuoritetutToimenpiteet}
        hasChanges={anyChanges}
        lastSaved={hakemus.muokattu}
        modifier={hakemus.muokkaaja}
      />
    </Stack>
  );
}
