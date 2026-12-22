import { Stack, Box } from '@mui/material';
import {
  OphFormFieldWrapper,
  OphRadioGroup,
  OphTypography,
  OphButton,
} from '@opetushallitus/oph-design-system';
import React from 'react';

import { ClearSelectionIcon } from '@/src/components/ClearSelectionIcon';
import { useTranslations } from '@/src/lib/localization/hooks/useTranslations';
import { OphRadioOption } from '@/src/lib/types/common';

interface OphRadioGroupWithClearProps<T extends string> {
  label?: string;
  labelId: string | undefined;
  options: Array<OphRadioOption<T>>;
  value: string;
  onChange: (event: React.ChangeEvent<HTMLInputElement>) => void;
  onClear: () => void;
  showClearButton?: boolean;
  clearButtonPlacement?: 'header' | 'inline' | 'below';
  row?: boolean;
  disabled?: boolean;
  error?: boolean;
  sx?: object;
  'data-testid'?: string;
  labelVariant?: 'h2' | 'h3' | 'h4' | 'label' | 'body1';
  inlineLabelMinWidth?: number | string;
}

export const OphRadioGroupWithClear = <T extends string>({
  label,
  labelId,
  options,
  value,
  onChange,
  onClear,
  showClearButton,
  clearButtonPlacement = 'header',
  row = true,
  disabled = false,
  error = false,
  sx,
  'data-testid': dataTestId,
  labelVariant = 'h4',
  inlineLabelMinWidth = 150,
}: OphRadioGroupWithClearProps<T>) => {
  const shouldShowClearButton = showClearButton ?? value !== '';
  const { t } = useTranslations();

  const clearButton = shouldShowClearButton && (
    <OphButton
      size="small"
      data-testid={`${dataTestId}-clear-button`}
      onClick={onClear}
      disabled={disabled}
      startIcon={<ClearSelectionIcon />}
    >
      {t('yleiset.tyhjennaValinta')}
    </OphButton>
  );

  const inlineSx = {
    ...sx,
    paddingLeft: 0,
    '& .MuiFormGroup-root': {
      paddingLeft: 0,
    },
    '& .MuiRadioGroup-root': {
      paddingLeft: 0,
    },
  };

  const radioGroup = (
    <OphRadioGroup
      labelId={labelId}
      data-testid={dataTestId}
      sx={clearButtonPlacement === 'inline' ? inlineSx : sx}
      options={options}
      row={row}
      value={value}
      onChange={onChange}
      disabled={disabled}
      error={error}
    />
  );

  if (clearButtonPlacement === 'inline') {
    return (
      <Stack direction="row" alignItems="center" spacing={0}>
        {label && (
          <OphTypography
            variant={labelVariant}
            sx={{ minWidth: inlineLabelMinWidth }}
            component="label"
          >
            {label}
          </OphTypography>
        )}
        <Box
          sx={{
            width: 40,
            minWidth: 40,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}
        >
          {shouldShowClearButton && clearButton}
        </Box>
        {radioGroup}
      </Stack>
    );
  }

  return (
    <OphFormFieldWrapper
      sx={{ flexDirection: 'column' }}
      renderInput={() => {
        const wrappedClearButton = (
          <OphFormFieldWrapper
            sx={{
              flexDirection: 'row',
              alignItems: 'center',
              textWrapMode: 'nowrap',
            }}
            label={label ? label : undefined}
            renderInput={() => <div>{clearButton}</div>}
          />
        );

        const components = [wrappedClearButton, radioGroup];
        if (clearButtonPlacement === 'below') {
          components.reverse();
        }

        return <div>{components}</div>;
      }}
    />
  );
};
