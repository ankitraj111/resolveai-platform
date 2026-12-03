import { render, screen } from '@testing-library/react';
import App from './App';
import { StatusBadge } from './components/StatusBadge';

describe('ResolveAI Frontend Skeleton', () => {
  it('renders the application heading and skeleton status badge', () => {
    render(<App />);
    expect(screen.getByRole('heading', { name: 'ResolveAI' })).toBeInTheDocument();
    expect(screen.getByText('Day 2 Skeleton Ready')).toBeInTheDocument();
  });

  it('renders StatusBadge with custom tone label', () => {
    render(<StatusBadge label="NEEDS_REVIEW" tone="warning" />);
    expect(screen.getByText('NEEDS_REVIEW')).toBeInTheDocument();
  });
});
