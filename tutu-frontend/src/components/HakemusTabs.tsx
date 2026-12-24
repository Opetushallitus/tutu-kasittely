import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import { Box, styled, Tab, Tabs, useTheme } from '@mui/material';
import { ophColors } from '@opetushallitus/oph-design-system';
import { useRef } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import { omit } from 'remeda';

import { useTranslations } from '@/src/lib/localization/hooks/useTranslations';
import { usePendingNavigationPathname } from '@/src/lib/navigation/pendingNavigation';
import {
  DEFAULT_BOX_BORDER,
  SMALL_FONT,
  THIN_BOX_BORDER,
} from '@/src/lib/theme';
import { HakemusKoskee } from '@/src/lib/types/hakemus';

const InnerBoxWrapper = styled(Box)(() => ({
  border: DEFAULT_BOX_BORDER,
  backgroundColor: ophColors.white,
}));

const SUB_TAB_NAMES = ['perustelu.yleiset', 'perustelu.uoro', 'perustelu.ap'];

const TAB_ROUTES = {
  perustiedot: 'perustiedot',
  asiakirjat: 'asiakirjat',
  tutkinnot: 'tutkinnot',
  paatostiedot: 'paatostiedot',
  valitustiedot: 'valitustiedot',
  'perustelu.yleiset': 'perustelu/yleiset/perustelut',
  'perustelu.uoro': 'perustelu/uoro',
  'perustelu.ap': 'perustelu/ap',
  yhteinenkasittely: 'yhteinenkasittely',
} as const;

const getTabFromPath = (pathname: string) => {
  if (pathname.includes('/perustelu/')) {
    if (pathname.includes('/perustelu/yleiset')) {
      return 'perustelu.yleiset';
    } else if (pathname.includes('/perustelu/uoro')) {
      return 'perustelu.uoro';
    } else if (pathname.includes('/perustelu/ap')) {
      return 'perustelu.ap';
    } else {
      return 'perustelu.yleiset';
    }
  }

  const lastPart = pathname.split('/').at(-1);

  for (const [tabName, route] of Object.entries(TAB_ROUTES)) {
    if (route === lastPart) {
      return tabName;
    }
  }

  return;
};

type TabLinkProps = {
  path?: string;
  value?: string;
  targetPage?: string;
  hakemusOid?: string;
  selected?: boolean;
  isSubTab?: boolean;
  expandable?: boolean;
  expanded?: boolean;
  wrapText?: boolean;
}; // & Omit<LinkProps, 'href'>;

const TabLink = (props: TabLinkProps) => {
  const ref = useRef<HTMLAnchorElement>(null);

  const { path = '', ...rest } = props;
  return <Link ref={ref} to={path} {...rest}></Link>;
};

const LinkedTab = (props: TabLinkProps) => {
  const { t } = useTranslations();
  const theme = useTheme();
  const {
    value,
    targetPage,
    hakemusOid,
    wrapText,
    isSubTab,
    expanded,
    expandable,
  } = props;
  const pagePath = (targetPage ?? value!).replace(/\./g, '/');
  const [searchParams] = useSearchParams();
  const search = searchParams.toString();
  const path = `/hakemus/${hakemusOid}/${pagePath}${search ? `?${search}` : ''}`;
  const subTabSx = { marginLeft: theme.spacing(2), ...SMALL_FONT };
  const sx = {
    whiteSpace: wrapText ? 'normal' : 'nowrap',
    textAlign: 'left',
    alignItems: 'flex-start',
    justifyContent: 'space-between',
    pointerEvents: expanded ? 'none' : 'auto',
    fontWeight: 400,
    color: ophColors.grey900,
    minHeight: 'unset',
    ...(isSubTab ? subTabSx : {}),
  };
  const tabProps = {
    path,
    ...omit(props, [
      'targetPage',
      'hakemusOid',
      'wrapText',
      'isSubTab',
      'expandable',
      'expanded',
      // 'href',
    ]),
  };
  return (
    <Tab
      value={value}
      {...tabProps}
      {...(expandable && {
        icon: (
          <ExpandMoreIcon
            sx={{
              transform: expanded ? 'rotate(180deg)' : 'rotate(0deg)',
              transition: 'transform 0.3s ease',
            }}
          />
        ),
        iconPosition: 'end',
      })}
      label={t(`hakemusTabs.${value}`)}
      component={TabLink}
      sx={sx}
    />
  );
};

export const HakemusTabs = ({
  hakemusOid,
  hakemusKoskee,
}: {
  hakemusOid: string;
  hakemusKoskee: HakemusKoskee;
}) => {
  const theme = useTheme();
  const { t } = useTranslations();
  const { pathname } = useLocation();

  const pendingPathname = usePendingNavigationPathname();
  const selectedTabName = getTabFromPath(pendingPathname ?? pathname);

  const showSubTabs =
    selectedTabName !== undefined && SUB_TAB_NAMES.includes(selectedTabName);
  const isEhdollinen = hakemusKoskee !== HakemusKoskee.LOPULLINEN_PAATOS;

  const tabProps = [
    {
      value: 'perustiedot',
    },
    {
      value: 'asiakirjat',
    },
    isEhdollinen && { value: 'tutkinnot' },
    isEhdollinen && {
      value: 'perustelu.ylataso',
      targetPage: 'perustelu/yleiset/perustelut',
      expandable: true,
      expanded: showSubTabs,
    },
    isEhdollinen &&
      showSubTabs && {
        value: 'perustelu.yleiset',
        targetPage: 'perustelu/yleiset/perustelut',
        isSubTab: true,
      },
    isEhdollinen &&
      showSubTabs && {
        value: 'perustelu.uoro',
        isSubTab: true,
        wrapText: true,
      },
    isEhdollinen && showSubTabs && { value: 'perustelu.ap', isSubTab: true },
    { value: 'paatostiedot' },
    { value: 'valitustiedot' },
    { value: 'yhteinenkasittely' },
  ]
    .filter(Boolean)
    .map((prop) => ({ ...prop, hakemusOid: hakemusOid })) as TabLinkProps[];

  // Defaulttaa perustietoihin jos lopullisella päätöksellä ei ole tabia haku-vertailussa
  const displayTabName = selectedTabName
    ? (tabProps.find((t) => t.value === selectedTabName)?.value ??
      'perustiedot')
    : false;

  return (
    <InnerBoxWrapper
      sx={{
        position: 'sticky',
        top: theme.spacing(2),
        alignSelf: 'flex-start',
      }}
    >
      <Tabs
        value={displayTabName}
        orientation="vertical"
        aria-label={t('hakemusTabs.navigaatio')}
        role="navigation"
        sx={{
          width: '280px',
          '.MuiTabs-indicator': {
            left: 0,
            right: 'auto',
            width: '3px',
          },
          '& .MuiTab-root:not(:last-child)': {
            borderBottom: THIN_BOX_BORDER,
          },
        }}
      >
        {tabProps.map((prop) => (
          <LinkedTab key={prop.value} {...prop} />
        ))}
      </Tabs>
    </InnerBoxWrapper>
  );
};
