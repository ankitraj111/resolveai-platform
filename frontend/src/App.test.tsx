import { fireEvent, render, screen } from '@testing-library/react';
import App from './App';
import { StatusBadge } from './components/StatusBadge';

describe('ResolveAI Auth & Shell', () => {
  beforeEach(() => {
    localStorage.clear();
    window.history.pushState({}, '', '/dashboard');
  });

  it('redirects unauthenticated users from /dashboard to /login', () => {
    render(<App />);
    expect(screen.getByRole('heading', { name: 'Sign in to ResolveAI' })).toBeInTheDocument();
  });

  it('validates required login fields before calling backend', () => {
    render(<App />);
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }));
    expect(screen.getByRole('alert')).toHaveTextContent('Email and password are required.');
  });

  it('navigates to register page and validates password length', () => {
    render(<App />);
    fireEvent.click(screen.getByRole('link', { name: 'Create workspace' }));
    expect(screen.getByRole('heading', { name: 'Create ResolveAI Workspace' })).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Organization name'), { target: { value: 'Acme' } });
    fireEvent.change(screen.getByLabelText('Full name'), { target: { value: 'Ankit' } });
    fireEvent.change(screen.getByLabelText('Work email'), { target: { value: 'ankit@acme.com' } });
    fireEvent.change(screen.getByLabelText('Password (min 8 chars)'), { target: { value: 'short' } });
    fireEvent.click(screen.getByRole('button', { name: 'Create workspace' }));

    expect(screen.getByRole('alert')).toHaveTextContent('Password must be at least 8 characters.');
  });

  it('renders StatusBadge with custom tone label', () => {
    render(<StatusBadge label="NEEDS_REVIEW" tone="warning" />);
    expect(screen.getByText('NEEDS_REVIEW')).toBeInTheDocument();
  });
});
