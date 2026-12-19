import type { ReactNode } from 'react';
import { createBrowserRouter, Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/contexts/AuthContext';
import { Spinner } from '@/components/ui/States';
import { AppLayout } from '@/components/layout/AppLayout';
import { LoginPage } from '@/features/auth/LoginPage';
import { DashboardPage } from '@/features/dashboard/DashboardPage';
import { BookingsPage } from '@/features/bookings/BookingsPage';
import { CustomersPage } from '@/features/customers/CustomersPage';
import { PackagesPage } from '@/features/packages/PackagesPage';
import { SuppliersPage } from '@/features/suppliers/SuppliersPage';
import { AssetsPage } from '@/features/assets/AssetsPage';
import { StaffPage } from '@/features/staff/StaffPage';
import { FinancialsPage } from '@/features/financials/FinancialsPage';
import { SettingsPage } from '@/features/settings/SettingsPage';
import { PublicContractPage } from '@/features/public/PublicContractPage';
import { PlatformPage } from '@/features/platform/PlatformPage';
import { canOpen, NAVIGATION } from './navigation';

function RequireAuth({ children }: { children: ReactNode }) {
  const { user, initializing } = useAuth();
  const location = useLocation();
  if (initializing) return <Spinner />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  // The platform admin has no studio: only the platform screen (ADR-0001)
  if (user.role === 'ROLE_PLATFORM_ADMIN') return <Navigate to="/platform" replace />;
  return <>{children}</>;
}

function RequirePlatformAdmin({ children }: { children: ReactNode }) {
  const { user, initializing } = useAuth();
  if (initializing) return <Spinner />;
  if (!user) return <Navigate to="/login" replace />;
  if (user.role !== 'ROLE_PLATFORM_ADMIN') return <Navigate to="/dashboard" replace />;
  return <>{children}</>;
}

/** Same rule as the menu entry of that path */
function RequireAccess({ path, children }: { path: string; children: ReactNode }) {
  const { user } = useAuth();
  const item = NAVIGATION.find((nav) => nav.path === path);
  if (!user || !item || !canOpen(item, user)) return <Navigate to="/dashboard" replace />;
  return <>{children}</>;
}

const guarded = (path: string, el: ReactNode) => ({ path, element: <RequireAccess path={path}>{el}</RequireAccess> });

export const router = createBrowserRouter([
  { path: '/login', element: <LoginPage /> },
  // The customer's contract page from the Zalo link (FN-PUB-CONTR-01): public, outside the admin layout
  { path: '/c/:token', element: <PublicContractPage /> },
  {
    path: '/platform',
    element: (
      <RequirePlatformAdmin>
        <PlatformPage />
      </RequirePlatformAdmin>
    ),
  },
  {
    path: '/',
    element: (
      <RequireAuth>
        <AppLayout />
      </RequireAuth>
    ),
    children: [
      { index: true, element: <Navigate to="/dashboard" replace /> },
      { path: 'dashboard', element: <DashboardPage /> },
      { path: 'bookings', element: <BookingsPage /> },
      { path: 'customers', element: <CustomersPage /> },
      { path: 'assets', element: <AssetsPage /> },
      { path: 'suppliers', element: <SuppliersPage /> },
      guarded('/packages', <PackagesPage />),
      guarded('/staff', <StaffPage />),
      guarded('/financials', <FinancialsPage />),
      guarded('/settings', <SettingsPage />),
      { path: '*', element: <Navigate to="/dashboard" replace /> },
    ],
  },
]);
