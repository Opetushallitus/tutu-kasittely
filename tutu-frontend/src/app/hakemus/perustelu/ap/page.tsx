import { Box, FormControl, useTheme } from '@mui/material';
import {
  OphCheckbox,
  OphFormFieldWrapper,
  OphInputFormField,
  OphTypography,
} from '@opetushallitus/oph-design-system';
import React from 'react';
import * as R from 'remeda';

import { ImiPyyntoComponent } from '@/src/app/hakemus/perustelu/components/ImiPyynto';
import { PerusteluLayout } from '@/src/app/hakemus/perustelu/components/PerusteluLayout';
import { IndentedStack } from '@/src/components/IndentedStack';
import { SaveRibbon } from '@/src/components/SaveRibbon';
import { UnsavedChangesGuard } from '@/src/components/UnsavedChangesGuard';
import { useHakemus } from '@/src/context/HakemusContext';
import { useEditableState } from '@/src/hooks/useEditableState';
import { usePerustelu } from '@/src/hooks/usePerustelu';
import { useTranslations } from '@/src/lib/localization/hooks/useTranslations';
import { APSisalto } from '@/src/lib/types/APSisalto';

export default function ApPage() {
  const { t, translateEntity } = useTranslations();
  const theme = useTheme();

  const { hakemusState, isLoading, error: hakemusError } = useHakemus();
  const { editedData: hakemus } = hakemusState;

  const hakija = hakemus?.hakija;
  const {
    perustelu,
    isPerusteluLoading,
    tallennaPerustelu,
    isPerusteluSaving,
    error: perusteluError,
    updatePerusteluError,
    isUpdateSuccess: isPerusteluUpdateSuccess,
  } = usePerustelu(hakemus?.hakemusOid);

  // Use editableState hook for perustelu management
  const perusteluState = useEditableState(perustelu, tallennaPerustelu);

  const {
    editedData: editedPerustelu,
    hasChanges: hasPerusteluChanges,
    updateLocal,
    save: savePerustelu,
    discard: discardPerustelu,
  } = perusteluState;
  // Update local state only
  const updateCheckbox = (key: keyof APSisalto, checked: boolean) => {
    const currentAPSisalto = editedPerustelu?.apSisalto;
    const next = { ...currentAPSisalto, [key]: checked };
    updateLocal({ apSisalto: next });
  };

  const updateTextField = (key: keyof APSisalto, value: string) => {
    const currentAPSisalto = editedPerustelu?.apSisalto;
    const next = { ...currentAPSisalto, [key]: value };
    updateLocal({ apSisalto: next });
  };

  const handleSave = () => {
    savePerustelu();
  };

  const apSisalto = editedPerustelu?.apSisalto;

  return (
    <>
      <UnsavedChangesGuard
        enabled={hasPerusteluChanges}
        onDiscard={discardPerustelu}
      />
      <PerusteluLayout
        showTabs={false}
        title={t('hakemus.perustelu.ap.otsikko')}
        t={t}
        hakemus={hakemus}
        perusteluState={perusteluState}
        isLoading={isLoading || isPerusteluLoading}
        hakemusError={hakemusError}
        perusteluError={perusteluError}
        updatePerusteluError={updatePerusteluError}
        isPerusteluUpdateSuccess={isPerusteluUpdateSuccess}
      >
        <OphFormFieldWrapper
          label={t('hakemus.perustelu.ap.perusteApLainSoveltamiselle')}
          renderInput={({ labelId }) => (
            <FormControl
              aria-labelledby={labelId}
              sx={{
                display: 'flex',
                gap: theme.spacing(1),
                marginTop: theme.spacing(1),
              }}
            >
              <OphCheckbox
                checked={!!apSisalto?.lakiperusteToisessaJasenmaassaSaannelty}
                label={t(
                  'hakemus.perustelu.ap.lakiperusteToisessaJasenmaassaSaannelty',
                )}
                onChange={(event) => {
                  updateCheckbox(
                    'lakiperusteToisessaJasenmaassaSaannelty',
                    event.target.checked,
                  );
                }}
                data-testid={'lakiperusteToisessaJasenmaassaSaannelty'}
              />
              <OphCheckbox
                checked={!!apSisalto?.lakiperustePatevyysLahtomaanOikeuksilla}
                label={t(
                  'hakemus.perustelu.ap.lakiperustePatevyysLahtomaanOikeuksilla',
                )}
                onChange={(event) => {
                  updateCheckbox(
                    'lakiperustePatevyysLahtomaanOikeuksilla',
                    event.target.checked,
                  );
                }}
                data-testid={'lakiperustePatevyysLahtomaanOikeuksilla'}
              />
              <OphCheckbox
                checked={!!apSisalto?.lakiperusteToinenEUmaaTunnustanut}
                label={t(
                  'hakemus.perustelu.ap.lakiperusteToinenEUmaaTunnustanut',
                )}
                onChange={(event) => {
                  updateCheckbox(
                    'lakiperusteToinenEUmaaTunnustanut',
                    event.target.checked,
                  );
                }}
                data-testid={'lakiperusteToinenEUmaaTunnustanut'}
              />
              <OphCheckbox
                checked={!!apSisalto?.lakiperusteLahtomaassaSaantelematon}
                label={t(
                  'hakemus.perustelu.ap.lakiperusteLahtomaassaSaantelematon',
                )}
                onChange={(event) => {
                  updateCheckbox(
                    'lakiperusteLahtomaassaSaantelematon',
                    event.target.checked,
                  );
                }}
                data-testid={'lakiperusteLahtomaassaSaantelematon'}
              />
            </FormControl>
          )}
        />
        <OphFormFieldWrapper
          label={t('hakemus.perustelu.ap.kansalaisuus')}
          renderInput={({ labelId }) => (
            <OphTypography
              aria-labelledby={labelId}
              data-testid={'kansalaisuus'}
            >
              {R.map(hakija?.kansalaisuus ?? [], (k) =>
                translateEntity(k),
              ).join(', ')}
            </OphTypography>
          )}
        ></OphFormFieldWrapper>
        <OphInputFormField
          label={t(
            'hakemus.perustelu.ap.todistusEUKansalaisuuteenRinnasteisestaAsemasta',
          )}
          multiline={true}
          value={
            apSisalto?.todistusEUKansalaisuuteenRinnasteisestaAsemasta ?? ''
          }
          onChange={(event) => {
            updateTextField(
              'todistusEUKansalaisuuteenRinnasteisestaAsemasta',
              event.target.value,
            );
          }}
          data-testid={'todistusEUKansalaisuuteenRinnasteisestaAsemasta'}
        ></OphInputFormField>
        <OphInputFormField
          label={t('hakemus.perustelu.ap.ammattiJohonPatevoitynyt')}
          multiline={true}
          minRows={3}
          value={apSisalto?.ammattiJohonPatevoitynyt ?? ''}
          onChange={(event) => {
            updateTextField('ammattiJohonPatevoitynyt', event.target.value);
          }}
          data-testid={'ammattiJohonPatevoitynyt'}
        ></OphInputFormField>
        <OphInputFormField
          label={t('hakemus.perustelu.ap.ammattitoiminnanPaaAsiallinenSisalto')}
          multiline={true}
          minRows={3}
          value={apSisalto?.ammattitoiminnanPaaAsiallinenSisalto ?? ''}
          onChange={(event) => {
            updateTextField(
              'ammattitoiminnanPaaAsiallinenSisalto',
              event.target.value,
            );
          }}
          data-testid={'ammattitoiminnanPaaAsiallinenSisalto'}
        ></OphInputFormField>
        <OphInputFormField
          label={t('hakemus.perustelu.ap.koulutuksenKestoJaSisalto')}
          multiline={true}
          minRows={3}
          value={apSisalto?.koulutuksenKestoJaSisalto ?? ''}
          onChange={(event) => {
            updateTextField('koulutuksenKestoJaSisalto', event.target.value);
          }}
          data-testid={'koulutuksenKestoJaSisalto'}
        ></OphInputFormField>
        <OphFormFieldWrapper
          label={t('hakemus.perustelu.ap.ammattipatevyysSelvitykset')}
          renderInput={({ labelId }) => (
            <FormControl
              aria-labelledby={labelId}
              sx={{
                display: 'flex',
                gap: theme.spacing(1),
                marginTop: theme.spacing(1),
              }}
            >
              <OphCheckbox
                checked={!!apSisalto?.selvityksetLahtomaanViranomaiselta}
                label={t(
                  'hakemus.perustelu.ap.selvityksetLahtomaanViranomaiselta',
                )}
                onChange={(event) => {
                  const next = {
                    ...editedPerustelu?.apSisalto,
                    selvityksetLahtomaanViranomaiselta: event.target.checked,
                    ...(!event.target.checked && { imiPyynto: null }),
                  };
                  updateLocal({
                    apSisalto: next,
                  });
                }}
                data-testid={'selvityksetLahtomaanViranomaiselta'}
              />
              {apSisalto?.selvityksetLahtomaanViranomaiselta && (
                <IndentedStack>
                  <ImiPyyntoComponent
                    imiPyynto={apSisalto?.imiPyynto}
                    updateAction={(imiPyynto) => {
                      const next = {
                        ...editedPerustelu?.apSisalto,
                        imiPyynto: imiPyynto,
                      };
                      updateLocal({ apSisalto: next });
                    }}
                  ></ImiPyyntoComponent>
                </IndentedStack>
              )}
              <OphCheckbox
                checked={!!apSisalto?.selvityksetLahtomaanLainsaadannosta}
                label={t(
                  'hakemus.perustelu.ap.selvityksetLahtomaanLainsaadannosta',
                )}
                onChange={(event) => {
                  updateCheckbox(
                    'selvityksetLahtomaanLainsaadannosta',
                    event.target.checked,
                  );
                }}
                data-testid={'selvityksetLahtomaanLainsaadannosta'}
              />
              <OphCheckbox
                checked={!!apSisalto?.selvityksetAikaisempiTapaus}
                label={t('hakemus.perustelu.ap.selvityksetAikaisempiTapaus')}
                onChange={(event) => {
                  updateCheckbox(
                    'selvityksetAikaisempiTapaus',
                    event.target.checked,
                  );
                }}
                data-testid={'selvityksetAikaisempiTapaus'}
              />
              {apSisalto?.selvityksetAikaisempiTapaus && (
                <Box
                  sx={{
                    marginLeft: theme.spacing(4),
                    marginBottom: theme.spacing(1),
                  }}
                >
                  <OphInputFormField
                    label={t(
                      'hakemus.perustelu.ap.selvityksetAikaisemmanTapauksenAsiaTunnus',
                    )}
                    sx={{
                      width: '100%',
                    }}
                    value={
                      apSisalto?.selvityksetAikaisemmanTapauksenAsiaTunnus ?? ''
                    }
                    onChange={(event) => {
                      updateTextField(
                        'selvityksetAikaisemmanTapauksenAsiaTunnus',
                        event.target.value,
                      );
                    }}
                    data-testid={'selvityksetAikaisemmanTapauksenAsiaTunnus'}
                  />
                </Box>
              )}
              <OphCheckbox
                checked={!!apSisalto?.selvityksetIlmeneeAsiakirjoista}
                label={t(
                  'hakemus.perustelu.ap.selvityksetIlmeneeAsiakirjoista',
                )}
                onChange={(event) => {
                  updateCheckbox(
                    'selvityksetIlmeneeAsiakirjoista',
                    event.target.checked,
                  );
                }}
                data-testid={'selvityksetIlmeneeAsiakirjoista'}
              />
            </FormControl>
          )}
        />
        <OphInputFormField
          label={t('hakemus.perustelu.ap.lisatietoja')}
          multiline={true}
          minRows={3}
          value={apSisalto?.lisatietoja ?? ''}
          onChange={(event) => {
            updateTextField('lisatietoja', event.target.value);
          }}
          data-testid={'lisatietoja'}
        ></OphInputFormField>
        <Box sx={{ display: 'flex', gap: theme.spacing(4) }}>
          <OphFormFieldWrapper
            label={t('hakemus.perustelu.ap.IMIhalytykset')}
            renderInput={({ labelId }) => (
              <OphCheckbox
                aria-labelledby={labelId}
                label={t('hakemus.perustelu.ap.IMIHalytysTarkastettu')}
                checked={!!apSisalto?.IMIHalytysTarkastettu}
                onChange={(event) => {
                  updateCheckbox('IMIHalytysTarkastettu', event.target.checked);
                }}
                data-testid={'IMIHalytysTarkastettu'}
              ></OphCheckbox>
            )}
          ></OphFormFieldWrapper>
          <OphFormFieldWrapper
            label={t('hakemus.perustiedot.henkilotiedot.syntymaaika')}
            renderInput={({ labelId }) => (
              <OphTypography
                aria-labelledby={labelId}
                data-testid={'syntymaaika'}
              >
                {hakija?.syntymaaika}
              </OphTypography>
            )}
          ></OphFormFieldWrapper>
        </Box>
        <OphInputFormField
          label={t('hakemus.perustelu.ap.muutAPPerustelut')}
          multiline={true}
          minRows={3}
          value={apSisalto?.muutAPPerustelut ?? ''}
          onChange={(event) => {
            updateTextField('muutAPPerustelut', event.target.value);
          }}
          data-testid={'muutAPPerustelut'}
        ></OphInputFormField>
        <OphCheckbox
          label={t('hakemus.paatos.seut')}
          checked={!!apSisalto?.SEUTArviointiTehty}
          onChange={(event) => {
            updateLocal({
              apSisalto: {
                ...apSisalto,
                SEUTArviointiTehty: event.target.checked,
                ...(!event.target.checked && { SEUTArviointi: null }),
              },
            });
          }}
          data-testid={'SEUTArviointiTehty'}
        />
        {apSisalto?.SEUTArviointiTehty && (
          <OphInputFormField
            label={t('hakemus.perustelu.ap.SEUTarviointi')}
            helperText={t('hakemus.perustelu.ap.SEUTarviointiHelperText')}
            multiline={true}
            minRows={3}
            value={apSisalto?.SEUTArviointi ?? ''}
            onChange={(event) => {
              updateTextField('SEUTArviointi', event.target.value);
            }}
            data-testid={'SEUTArviointi'}
          ></OphInputFormField>
        )}
      </PerusteluLayout>
      <SaveRibbon
        onSave={handleSave}
        isSaving={isPerusteluSaving}
        hasChanges={hasPerusteluChanges}
        lastSaved={editedPerustelu?.muokattu}
        modifier={editedPerustelu?.muokkaaja}
      />
    </>
  );
}
