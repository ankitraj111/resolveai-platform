import { lazy, Suspense } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AdminLayout } from './components/AdminLayout';
import { AppLayout } from './components/AppLayout';
import { UserPortalLayout } from './components/UserPortalLayout';
import { AuthProvider, useAuth } from './context/AuthContext';
import { LoginPage } from './pages/LoginPage';
import { RegisterPage } from './pages/RegisterPage';
import { AdminRoute } from './routes/AdminRoute';
import { ProtectedRoute, roleHomePath } from './routes/ProtectedRoute';

const DashboardPage = lazy(() => import('./pages/DashboardPage'));
const TicketsPage = lazy(() => import('./pages/TicketsPage'));
const TicketDetailPage = lazy(() => import('./pages/TicketDetailPage'));
const KnowledgeBasePage = lazy(() => import('./pages/KnowledgeBasePage'));
const SettingsPage = lazy(() => import('./pages/SettingsPage'));
const AdminLoginPage = lazy(() => import('./pages/AdminLoginPage'));
const AdminPage = lazy(() => import('./pages/AdminPage'));
const UserPortalPage = lazy(() => import('./pages/UserPortalPage'));

function RouteLoader() {
  return <div className="p-8 text-sm text-slate-500">Loading view...</div>;
}

function RoleHomeRedirect() {
  const { user, isLoading } = useAuth();
  if (isLoading) {
    return <RouteLoader />;
  }
  if (!user) {
    return <Navigate to="/login" replace />;
  }
  return <Navigate to={roleHomePath(user.role)} replace />;
}

export function App() {
  return (
    <AuthProvider>
      <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <Suspense fallback={<RouteLoader />}>
          <Routes>
            {/* Standalone Admin Website (/admin/*) */}
            <Route path="/admin/login" element={<AdminLoginPage />} />
            <Route element={<AdminRoute />}>
              <Route element={<AdminLayout />}>
                <Route path="/admin" element={<AdminPage section="all" />} />
                <Route path="/admin/users" element={<AdminPage section="users" />} />
                <Route path="/admin/organization" element={<AdminPage section="organization" />} />
                <Route path="/admin/audit" element={<AdminPage section="audit" />} />
              </Route>
            </Route>

            {/* Main User & Support Workspace Website */}
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />

            <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'AGENT']} />}>
              <Route element={<AppLayout />}>
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/tickets" element={<TicketsPage />} />
                <Route path="/tickets/:ticketId" element={<TicketDetailPage />} />
                <Route path="/knowledge" element={<KnowledgeBasePage />} />
                <Route path="/settings" element={<SettingsPage />} />
              </Route>
            </Route>

            {/* Dedicated Normal User Support Portal */}
            <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'AGENT', 'VIEWER']} />}>
              <Route element={<UserPortalLayout />}>
                <Route path="/portal" element={<UserPortalPage />} />
                <Route path="/portal/tickets/:ticketId" element={<UserPortalPage />} />
              </Route>
            </Route>

            <Route path="*" element={<RoleHomeRedirect />} />
          </Routes>
        </Suspense>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
