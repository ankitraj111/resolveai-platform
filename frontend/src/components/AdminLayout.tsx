import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { StatusBadge } from './StatusBadge';

const ADMIN_NAV_ITEMS = [
  { to: '/admin', label: 'Admin Overview', end: true },
  { to: '/admin/users', label: 'Users & Roles', end: false },
  { to: '/admin/organization', label: 'Org & AI Quotas', end: false },
  { to: '/admin/audit', label: 'Audit Logs', end: false },
];

export function AdminLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  return (
    <div className="min-h-screen bg-slate-100 flex flex-col">
      <header className="bg-slate-950 text-white border-b border-slate-800">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-6 py-4">
          <div className="flex items-center gap-6">
            <div className="flex items-center gap-2.5">
              <span className="text-lg font-semibold tracking-tight text-white">
                ResolveAI Admin
              </span>
              <StatusBadge label="ADMIN PORTAL" tone="info" />
            </div>

            <nav className="flex flex-wrap items-center gap-1">
              {ADMIN_NAV_ITEMS.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.end}
                  className={({ isActive }) =>
                    `rounded-lg px-3 py-1.5 text-xs font-medium transition-colors ${
                      isActive
                        ? 'bg-indigo-600 text-white'
                        : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                    }`
                  }
                >
                  {item.label}
                </NavLink>
              ))}
            </nav>
          </div>

          <div className="flex items-center gap-3">
            <div className="text-right text-xs text-slate-400 hidden sm:block">
              <p className="font-medium text-slate-200">{user?.email}</p>
              <p>{user?.organizationName ?? 'Organization'}</p>
            </div>
            <button
              type="button"
              onClick={() => {
                logout();
                navigate('/admin/login', { replace: true });
              }}
              className="rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-200 hover:bg-slate-800"
            >
              Sign out
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-7xl flex-1 p-6 sm:p-8">
        <Outlet />
      </main>
    </div>
  );
}
