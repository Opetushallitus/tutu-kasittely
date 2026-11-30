import { Stack } from '@mui/material';
import React from 'react';

export const IndentedStack: React.FC<{
  children: React.ReactNode | React.ReactNode[];
}> = ({ children }) => {
  return (
    <Stack paddingLeft={3} paddingBottom={2} spacing={2}>
      {children}
    </Stack>
  );
};
