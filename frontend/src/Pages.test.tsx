import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { vi } from 'vitest';
import { analyticsApi, organizationApi } from './api/analyticsApi';
import { knowledgeApi } from './api/knowledgeApi';
import { DashboardPage } from './pages/DashboardPage';
import { KnowledgeBasePage } from './pages/KnowledgeBasePage';
import { SettingsPage } from './pages/SettingsPage';

vi.mock('./api/knowledgeApi', () => ({
  knowledgeApi: {
    listDocuments: vi.fn(),
    uploadDocument: vi.fn(),
    deleteDocument: vi.fn(),
  },
}));

vi.mock('./api/analyticsApi', () => ({
  analyticsApi: {
    getOverview: vi.fn(),
    getByCategory: vi.fn(),
    getByPriority: vi.fn(),
  },
  organizationApi: {
    getCurrent: vi.fn(),
    getMembers: vi.fn(),
  },
}));

const mockedKnowledge = vi.mocked(knowledgeApi);
const mockedAnalytics = vi.mocked(analyticsApi);
const mockedOrg = vi.mocked(organizationApi);

describe('Knowledge Base, Dashboard & Settings Pages', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('validates PDF extension and deletes uploaded documents in KnowledgeBasePage', async () => {
    mockedKnowledge.listDocuments.mockResolvedValueOnce([
      {
        id: 'doc-1',
        filename: 'refund-policy.pdf',
        status: 'READY',
        errorMessage: null,
        pageCount: 4,
        createdAt: '2026-12-03T12:00:00Z',
      },
    ]);
    mockedKnowledge.deleteDocument.mockResolvedValueOnce();

    render(<KnowledgeBasePage />);

    expect(await screen.findByText('refund-policy.pdf')).toBeInTheDocument();

    const fileInput = screen.getByLabelText('Upload PDF document');
    const txtFile = new File(['hello'], 'notes.txt', { type: 'text/plain' });
    fireEvent.change(fileInput, { target: { files: [txtFile] } });
    expect(screen.getByRole('alert')).toHaveTextContent('Only PDF files (.pdf) are supported.');

    fireEvent.click(screen.getByRole('button', { name: 'Delete' }));
    await waitFor(() => {
      expect(mockedKnowledge.deleteDocument).toHaveBeenCalledWith('doc-1');
    });
    expect(screen.queryByText('refund-policy.pdf')).not.toBeInTheDocument();
  });

  it('renders live analytics figures in DashboardPage', async () => {
    mockedAnalytics.getOverview.mockResolvedValueOnce({
      totalTickets: 24,
      openTickets: 7,
      resolvedTickets: 15,
      needsReviewTickets: 2,
      byStatus: { OPEN: 7, RESOLVED: 15 },
      bySentiment: { NEGATIVE: 10, NEUTRAL: 9, POSITIVE: 5 },
    });
    mockedAnalytics.getByCategory.mockResolvedValueOnce([
      { category: 'Payment', count: 12 },
      { category: 'Delivery', count: 12 },
    ]);
    mockedAnalytics.getByPriority.mockResolvedValueOnce([{ priority: 'URGENT', count: 4 }]);

    render(<DashboardPage />);

    expect(await screen.findByText('Support Overview')).toBeInTheDocument();
    expect(screen.getByText('24')).toBeInTheDocument();
    expect(screen.getByText('Payment')).toBeInTheDocument();
    expect(screen.getByText('URGENT')).toBeInTheDocument();
  });

  it('renders workspace profile and members in SettingsPage', async () => {
    mockedOrg.getCurrent.mockResolvedValueOnce({
      id: 'org-1',
      name: 'Acme Support',
      plan: 'FREE',
      dailyAiQuota: 100,
      createdAt: '2026-12-03T10:00:00Z',
    });
    mockedOrg.getMembers.mockResolvedValueOnce([
      {
        userId: 'u-1',
        fullName: 'Ankit Raj',
        email: 'ankit@acme.com',
        role: 'ADMIN',
        joinedAt: '2026-12-03T10:00:00Z',
      },
    ]);

    render(<SettingsPage />);

    expect(await screen.findByText('Acme Support')).toBeInTheDocument();
    expect(screen.getByText('100 requests / day')).toBeInTheDocument();
    expect(screen.getByText('Ankit Raj')).toBeInTheDocument();
  });
});
