import AccessTimeFilledIcon from '@mui/icons-material/AccessTimeFilled';
import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import { Accordion, AccordionSummary, Box } from '@mui/material';
import { useTheme } from '@mui/system';
import { OphTypography, ophColors } from '@opetushallitus/oph-design-system';
import React from 'react';

import { KasittelyDetails } from './KasittelyDetails';

import { formatHelsinki } from '@/src/lib/dateUtils';
import { useTranslations } from '@/src/lib/localization/hooks/useTranslations';
import { User } from '@/src/lib/types/user';
import { Viesti, YhteinenKasittely } from '@/src/lib/types/yhteinenkasittely';

interface KasittelyListProps {
  kasittelyt: YhteinenKasittely[];
  handleOpenModal: (parent?: YhteinenKasittely, viesti?: Viesti) => void;
  handleOpenEditModal: (viesti?: Viesti) => void;
  handleChange: (
    { id, parentId }: { id?: string; parentId?: string },
    value: string,
  ) => void;
  handleSend: (
    { id, parentId }: { id?: string; parentId?: string },
    laheta?: boolean,
  ) => void;
  expandedPanels: string[];
  handleOpenPanel: (panelId?: string) => void;
  handleClosePanel: (panelId?: string) => void;
  user: User | null;
}

export const KasittelyList: React.FC<KasittelyListProps> = ({
  kasittelyt,
  handleOpenModal,
  handleOpenEditModal,
  handleChange,
  handleSend,
  expandedPanels,
  handleOpenPanel,
  handleClosePanel,
  user,
}) => {
  const handleAccordionChange =
    (panelId?: string) => (_event: React.SyntheticEvent, expanded: boolean) => {
      if (expanded) {
        handleOpenPanel(panelId);
      } else {
        handleClosePanel(panelId);
      }
    };

  return (
    <>
      {kasittelyt.map((kasittely) => {
        const lahetetty = !!kasittely.aloitusViesti.lahetetty;
        return lahetetty ? (
          <LahetettyKasittely
            key={kasittely.aloitusViesti?.id}
            kasittely={kasittely}
            handleOpenModal={handleOpenModal}
            handleOpenEditModal={handleOpenEditModal}
            handleChange={handleChange}
            handleSend={handleSend}
            expandedPanels={expandedPanels}
            handleAccordionChange={handleAccordionChange}
            user={user}
          />
        ) : (
          <KeskenerainenKasittely
            key={kasittely.aloitusViesti?.id}
            kasittely={kasittely}
            handleOpenEditModal={handleOpenEditModal}
          />
        );
      })}
    </>
  );
};

interface LahetettyKasittelyProps {
  kasittely: YhteinenKasittely;
  handleOpenModal: (parent?: YhteinenKasittely, viesti?: Viesti) => void;
  handleOpenEditModal: (viesti?: Viesti) => void;
  handleChange: (
    { id, parentId }: { id?: string; parentId?: string },
    value: string,
  ) => void;
  handleSend: (
    { id, parentId }: { id?: string; parentId?: string },
    laheta?: boolean,
  ) => void;
  expandedPanels: string[];
  handleAccordionChange: (
    panelId?: string,
  ) => (_event: React.SyntheticEvent, expanded: boolean) => void;
  user: User | null;
}

const LahetettyKasittely = ({
  kasittely,
  handleOpenModal,
  handleOpenEditModal,
  handleChange,
  handleSend,
  expandedPanels,
  handleAccordionChange,
  user,
}: LahetettyKasittelyProps) => {
  const { t } = useTranslations();
  const theme = useTheme();
  const aihe = kasittely.aloitusViesti?.aihe
    ? t(`hakemus.yhteinenkasittely.aihe.${kasittely.aloitusViesti?.aihe}`)
    : t(`hakemus.yhteinenkasittely.aihe.aihePuuttuu`);
  return (
    <Accordion
      expanded={
        kasittely.aloitusViesti?.id
          ? expandedPanels.includes(kasittely.aloitusViesti?.id)
          : false
      }
      onChange={handleAccordionChange(kasittely.aloitusViesti?.id)}
    >
      <AccordionSummary
        expandIcon={
          <ExpandMoreIcon fontSize="small" sx={{ color: ophColors.black }} />
        }
        sx={{
          '& .MuiAccordionSummary-expandIconWrapper': { order: -1 },
          padding: 0,
          display: 'flex',
          width: '100%',
        }}
      >
        <Box style={{ flex: 3, overflow: 'hidden' }}>
          <OphTypography
            variant="body1"
            sx={{
              color: ophColors.blue2,
              fontWeight: 400,
              overflow: 'hidden',
              whiteSpace: 'nowrap',
              textOverflow: 'ellipsis',
            }}
            data-testid={`kysymys-${kasittely.aloitusViesti?.id}`}
          >
            {aihe}
          </OphTypography>
        </Box>
        <Box style={{ flex: 1 }}>
          <OphTypography variant="body1" sx={{ color: ophColors.grey700 }}>
            {kasittely.aloitusViesti?.lahettaja}
          </OphTypography>
        </Box>
        <Box style={{ flex: 2, marginLeft: theme.spacing(2) }}>
          <OphTypography variant="body1" sx={{ color: ophColors.grey700 }}>
            {kasittely.aloitusViesti?.luotu
              ? formatHelsinki(kasittely.aloitusViesti?.luotu, 'd.M.yyyy HH:mm')
              : ''}
          </OphTypography>
        </Box>
      </AccordionSummary>
      <KasittelyDetails
        kasittely={kasittely}
        handleOpenModal={handleOpenModal}
        handleOpenEditModal={handleOpenEditModal}
        handleChange={handleChange}
        handleSend={handleSend}
        user={user}
      />
    </Accordion>
  );
};

interface KeskenerainenKasittelyProps {
  kasittely: YhteinenKasittely;
  handleOpenEditModal: (viesti?: Viesti) => void;
}

const KeskenerainenKasittely = ({
  kasittely,
  handleOpenEditModal,
}: KeskenerainenKasittelyProps) => {
  const { t } = useTranslations();
  const theme = useTheme();
  const aihe = kasittely.aloitusViesti.aihe
    ? t(`hakemus.yhteinenkasittely.aihe.${kasittely.aloitusViesti?.aihe}`)
    : t(`hakemus.yhteinenkasittely.aihe.aihePuuttuu`);
  const luotuIcon = (
    <AccessTimeFilledIcon
      sx={{ color: ophColors.yellow1, marginLeft: 1, marginRight: 1 }}
    />
  );
  const luotu = kasittely.aloitusViesti?.luotu
    ? formatHelsinki(kasittely.aloitusViesti?.luotu, 'd.M.yyyy HH:mm')
    : '';
  const luotuDate =
    `${t(`hakemus.yhteinenkasittely.details.keskenLabel`)} ${luotu}`.trim();

  return (
    <Accordion key={kasittely.aloitusViesti?.id}>
      <AccordionSummary
        expandIcon={<ExpandMoreIcon fontSize="small" sx={{ opacity: 0 }} />}
        onClick={() => handleOpenEditModal(kasittely.aloitusViesti)}
        sx={{
          '& .MuiAccordionSummary-expandIconWrapper': { order: -1 },
          padding: 0,
          display: 'flex',
          width: '100%',
        }}
      >
        <Box style={{ flex: 3, overflow: 'hidden' }}>
          <OphTypography
            variant="body1"
            sx={{
              color: ophColors.blue2,
              fontWeight: 400,
              overflow: 'hidden',
              whiteSpace: 'nowrap',
              textOverflow: 'ellipsis',
            }}
            data-testid={`kysymys-${kasittely.aloitusViesti?.id}`}
          >
            {aihe}
          </OphTypography>
        </Box>
        <Box style={{ flex: 1 }}>
          <OphTypography variant="body1" sx={{ color: ophColors.grey700 }}>
            {kasittely.aloitusViesti?.lahettaja}
          </OphTypography>
        </Box>
        <Box style={{ flex: 2, marginLeft: theme.spacing(2) }}>
          <OphTypography
            variant="body1"
            sx={{
              color: ophColors.grey700,
              display: 'flex',
              alignItems: 'center',
              textWrap: 'nowrap',
            }}
          >
            {luotuIcon}
            {luotuDate}
          </OphTypography>
        </Box>
      </AccordionSummary>
    </Accordion>
  );
};
