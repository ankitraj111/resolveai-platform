import { FormEvent, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { authApi } from '../api/authApi';
import { BackendWakeupNotice } from '../components/BackendWakeupNotice';
import { useAuth } from '../context/AuthContext';
import { extractApiErrorMessage } from '../utils/errorUtils';

export function AdminLoginPage() {
  const { user, login, logout } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    void authApi.warmUpBackend();
  }, []);

  useEffect(() => {
    if (user?.role === 'ADMIN') {
      navigate('/admin', { replace: true });
    }
  }, [user, navigate]);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!email.trim() || !password) {
      setError('Administrator email and password are required.');
      return;
    }

    setSubmitting(true);
    try {
      const authenticated = await login({ email: email.trim(), password });
      if (authenticated.role !== 'ADMIN') {
        logout();
        setError('Access denied: This account does not have Administrator privileges.');
        return;
      }
      navigate('/admin', { replace: true });
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Unable to sign in to Admin Console.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-950 flex items-center justify-center p-4">
      <div className="max-w-md w-full rounded-2xl border border-slate-800 bg-slate-900 p-8 shadow-xl text-slate-100">
        <div className="inline-flex items-center rounded-full bg-indigo-500/20 px-2.5 py-0.5 text-xs font-medium text-indigo-300 border border-indigo-400/30">
          ResolveAI Administration
        </div>
        <h1 className="mt-3 text-2xl font-semibold text-white">Admin Console Sign in</h1>
        <p className="mt-1 text-sm text-slate-400">
          Restricted portal for organization administrators
        </p>

        {error && (
          <div
            role="alert"
            className="mt-4 rounded-lg border border-rose-500/40 bg-rose-950/60 px-3 py-2 text-sm text-rose-200"
          >
            {error}
          </div>
        )}

        <BackendWakeupNotice active={submitting} />

        <form onSubmit={handleSubmit} className="mt-6 space-y-4" noValidate>
          <div>
            <label htmlFor="admin-email" className="block text-sm font-medium text-slate-300">
              Admin email
            </label>
            <input
              id="admin-email"
              type="email"
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="mt-1 block w-full rounded-lg border border-slate-700 bg-slate-800 px-3 py-2 text-sm text-white placeholder-slate-500 focus:border-indigo-400 focus:outline-none"
              placeholder="admin@company.com"
            />
          </div>

          <div>
            <label htmlFor="admin-password" className="block text-sm font-medium text-slate-300">
              Password
            </label>
            <input
              id="admin-password"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="mt-1 block w-full rounded-lg border border-slate-700 bg-slate-800 px-3 py-2 text-sm text-white placeholder-slate-500 focus:border-indigo-400 focus:outline-none"
              placeholder="••••••••"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-medium text-white hover:bg-indigo-500 disabled:opacity-60"
          >
            {submitting ? 'Signing in...' : 'Sign in to Admin Console'}
          </button>
        </form>
      </div>
    </div>
  );
}

export default AdminLoginPage;
