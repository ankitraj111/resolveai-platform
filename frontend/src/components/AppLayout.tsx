import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { StatusBadge } from './StatusBadge';

const WORKSPACE_NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard' },
  { to: '/tickets', label: 'Tickets' },
  { to: '/knowledge', label: 'Knowledge Base' },
  { to: '/settings', label: 'Settings' },
];

export function AppLayout() {
  const { user, logout } = useAuth();

  return (
    <div className="min-h-screen bg-slate-50 flex">
      <aside className="w-64 bg-slate-900 text-slate-100 flex flex-col justify-between p-5">
        <div>
          <div className="flex items-center justify-between pb-6 border-b border-slate-800">
            <span className="text-lg font-semibold tracking-tight">ResolveAI</span>
            <StatusBadge label={user?.role ?? 'AGENT'} tone="info" />
          </div>
          <nav className="mt-6 space-y-1">
            {WORKSPACE_NAV_ITEMS.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) =>
                  `block rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-slate-800 text-white'
                      : 'text-slate-300 hover:bg-slate-800/60 hover:text-white'
                  }`
                }
              >
                {item.label}
              </NavLink>
            ))}
          </nav>
        </div>

        <div className="pt-4 border-t border-slate-800 space-y-3">
          <div className="text-xs text-slate-400 truncate">
            <p className="font-medium text-slate-200 truncate">{user?.email}</p>
            <p className="truncate">{user?.organizationName ?? 'Organization'}</p>
          </div>
          <button
            type="button"
            onClick={logout}
            className="w-full rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-200 hover:bg-slate-800"
          >
            Sign out
          </button>
        </div>
      </aside>

      <main className="flex-1 p-8 overflow-y-auto">
        <Outlet />
      </main>
    </div>
  );
}
