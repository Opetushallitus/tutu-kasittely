import { Stack } from '@mui/system';
import { OphTypography } from '@opetushallitus/oph-design-system';
import { OphThemeProvider } from '@opetushallitus/oph-design-system/theme';
import { NuqsAdapter } from 'nuqs/adapters/react-router/v7';
import React, { useEffect } from 'react';
import {
  createBrowserRouter,
  createRoutesFromElements,
  RouterProvider,
  Route,
  Outlet,
  Navigate,
  isRouteErrorResponse,
  useRouteError,
  useLocation,
} from 'react-router-dom';

import FilemakerListViewPage from '@/src/app/filemaker/page';
import FilemakerHakemus from '@/src/app/filemaker-hakemus/page';
import AsiakirjaPage from '@/src/app/hakemus/asiakirjat/page';
import PaatosEditorPage from '@/src/app/hakemus/editori/paatos/page';
import ViestiPage from '@/src/app/hakemus/editori/viesti/page';
import HakemusLayout from '@/src/app/hakemus/HakemusLayout';
import PaatostiedotPage from '@/src/app/hakemus/paatostiedot/page';
import ApPage from '@/src/app/hakemus/perustelu/ap/page';
import UoroPage from '@/src/app/hakemus/perustelu/uoro/page';
import Lausuntotiedot from '@/src/app/hakemus/perustelu/yleiset/lausunto/page';
import YleisetPage from '@/src/app/hakemus/perustelu/yleiset/perustelut/page';
import PerustietoPage from '@/src/app/hakemus/perustiedot/PerustietoPage';
import TutkintoPage from '@/src/app/hakemus/tutkinnot/page';
import ValitustietoPage from '@/src/app/hakemus/valitustiedot/page';
import YhteinenKasittelyPage from '@/src/app/hakemus/yhteinenkasittely/page';
import MaajakoPage from '@/src/app/maajako/page';
import MainPage from '@/src/app/MainPage';
import TekstipohjatLayout from '@/src/app/tekstipohjat/layout';
import PaatospohjatPage from '@/src/app/tekstipohjat/paatospohjat/page';
import ViestipohjatPage from '@/src/app/tekstipohjat/viestipohjat/page';
import TilastotPage from '@/src/app/tilastot/page';
import YkPage from '@/src/app/yhteinenKasittely/page';
import { ConfirmationModalProvider } from '@/src/components/ConfirmationModal';
import { AuthorizedUserProvider } from '@/src/components/providers/AuthorizedUserProvider';
import {
  LocalizationProvider,
  MyTolgeeProvider,
} from '@/src/components/providers/LocalizationProvider';
import { LocalizedThemeProvider } from '@/src/components/providers/LocalizedThemeProvider';
import ReactQueryClientProvider from '@/src/components/providers/ReactQueryClientProvider';
import { Toaster } from '@/src/components/Toaster';
import {
  BASE_NAME,
  isProd,
  isTest,
  raamitUrl,
} from '@/src/lib/configuration/configuration';
import { ophColors, THEME_OVERRIDES } from '@/src/lib/theme';

const Raamit = () => {
  useEffect(() => {
    if (!isTest()) {
      if (document.querySelector('script[data-raamit]')) return;
      const script = document.createElement('script');
      script.src = raamitUrl();
      script.async = true;
      script.dataset.raamit = '';
      script.onerror = () => {
        script.remove();
        console.error('Error loading virkailija raamit');
      };
      document.head.appendChild(script);
    }
  }, []);
  return <></>;
};

const RootLayout = () => {
  return (
    <div style={{ backgroundColor: ophColors.grey50 }}>
      <main>
        <Raamit />
        <NuqsAdapter>
          {/* Initialisoidaan ensin lokalisoimaton teema, jotta ensimmäisten spinnereiden tyylit tulee oikein. */}
          <OphThemeProvider variant="oph" overrides={THEME_OVERRIDES}>
            <ReactQueryClientProvider>
              <MyTolgeeProvider>
                <AuthorizedUserProvider>
                  <LocalizationProvider>
                    <LocalizedThemeProvider>
                      <ConfirmationModalProvider>
                        <Toaster />
                        <Outlet />
                      </ConfirmationModalProvider>
                    </LocalizedThemeProvider>
                  </LocalizationProvider>
                </AuthorizedUserProvider>
              </MyTolgeeProvider>
            </ReactQueryClientProvider>
          </OphThemeProvider>
        </NuqsAdapter>
      </main>
    </div>
  );
};

const RouteError = () => {
  const error = useRouteError();
  const location = useLocation();

  return (
    <Stack>
      <OphTypography variant={'h5'}>
        Odottamaton virhe sivulla {location.pathname}
      </OphTypography>
      {isRouteErrorResponse(error) && (
        <Stack>
          <OphTypography variant="h5">{error.status}</OphTypography>
          <OphTypography variant="label">{error.statusText}</OphTypography>
        </Stack>
      )}
    </Stack>
  );
};

const router = createBrowserRouter(
  createRoutesFromElements(
    <Route path="/" element={<RootLayout />} errorElement={<RouteError />}>
      <Route index element={<MainPage />}></Route>
      <Route path="/tekstipohjat" element={<TekstipohjatLayout />}>
        <Route path="viestipohjat" element={<ViestipohjatPage />} />
        <Route path="paatospohjat" element={<PaatospohjatPage />} />
      </Route>
      <Route path="/maajako" element={<MaajakoPage />} />
      <Route path="/tilastot" element={<TilastotPage />} />
      <Route path="/filemaker" element={<FilemakerListViewPage />} />
      <Route path="/filemaker-hakemus/:id" element={<FilemakerHakemus />} />
      <Route path="/yhteinenKasittely" element={<YkPage />} />
      <Route path="/hakemus/:oid/*" element={<HakemusLayout />}>
        <Route path="perustiedot" element={<PerustietoPage />} />
        <Route path="asiakirjat" element={<AsiakirjaPage />} />
        <Route path="tutkinnot" element={<TutkintoPage />} />
        <Route path="perustelu/yleiset/perustelut" element={<YleisetPage />} />
        <Route path="perustelu/yleiset/lausunto" element={<Lausuntotiedot />} />
        <Route path="perustelu/ap" element={<ApPage />} />
        <Route path="perustelu/uoro" element={<UoroPage />} />
        <Route path="paatostiedot" element={<PaatostiedotPage />} />
        <Route path="valitustiedot" element={<ValitustietoPage />} />
        <Route path="yhteinenkasittely" element={<YhteinenKasittelyPage />} />
        <Route path="editori/viesti" element={<ViestiPage />} />
        <Route path="editori/paatos" element={<PaatosEditorPage />} />
        <Route path="*" element={<Navigate to="/" />} />
      </Route>
      <Route path="/*" element={<Navigate to="/" />} />
    </Route>,
  ),
  { basename: BASE_NAME },
);

export default function App() {
  if (window.location.pathname === '/' && !isProd()) {
    window.location.replace(BASE_NAME);
  }

  return <RouterProvider router={router} />;
}
