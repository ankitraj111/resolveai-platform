import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { vi } from 'vitest';
import { adminApi, analyticsApi, organizationApi } from './api/analyticsApi';
import { authApi } from './api/authApi';
import { knowledgeApi } from './api/knowledgeApi';
import { ticketApi } from './api/ticketApi';
import { AuthProvider } from './context/AuthContext';
import { AdminLoginPage } from './pages/AdminLoginPage';
import { AdminPage } from './pages/AdminPage';
import { DashboardPage } from './pages/DashboardPage';
import { KnowledgeBasePage } from './pages/KnowledgeBasePage';
import { SettingsPage } from './pages/SettingsPage';
import { UserPortalPage } from './pages/UserPortalPage';

vi.mock('./api/authApi', () => ({
  authApi: {
    warmUpBackend: vi.fn().mockResolvedValue(undefined),
    login: vi.fn(),
    register: vi.fn(),
    me: vi.fn(),
  },
}));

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
  adminApi: {
    addMember: vi.fn(),
    updateMemberRole: vi.fn(),
    updateOrganization: vi.fn(),
    getAuditLogs: vi.fn(),
  },
}));

vi.mock('./api/ticketApi', () => ({
  ticketApi: {
    listTickets: vi.fn(),
    getTicket: vi.fn(),
    getMessages: vi.fn(),
    getGenerations: vi.fn(),
    getSimilarTickets: vi.fn(),
    generateResponse: vi.fn(),
    approveGeneration: vi.fn(),
    rejectGeneration: vi.fn(),
  },
}));

const mockedKnowledge = vi.mocked(knowledgeApi);
const mockedAnalytics = vi.mocked(analyticsApi);
const mockedOrg = vi.mocked(organizationApi);
const mockedAdmin = vi.mocked(adminApi);
const mockedTicket = vi.mocked(ticketApi);
const mockedAuth = vi.mocked(authApi);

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
    mockedTicket.listTickets.mockResolvedValueOnce({
      content: [
        {
          id: '1042abcd-0000-0000-0000-000000000001',
          title: 'Payment deducted, order not delivered',
          description: 'Charged twice.',
          customerName: 'Priya',
          customerEmail: 'priya@example.com',
          category: 'Payment',
          priority: 'HIGH',
          status: 'OPEN',
          reviewStatus: 'NEEDS_REVIEW',
          analysisStatus: 'COMPLETED',
          assignedUserName: null,
          createdAt: '2026-12-03T10:00:00Z',
          updatedAt: '2026-12-03T10:00:00Z',
        },
      ],
      page: 0,
      size: 6,
      totalElements: 1,
      totalPages: 1,
    });
    mockedTicket.getTicket.mockResolvedValueOnce({
      id: '1042abcd-0000-0000-0000-000000000001',
      title: 'Payment deducted, order not delivered',
      description: 'Charged twice.',
      customerName: 'Priya',
      customerEmail: 'priya@example.com',
      category: 'Payment',
      priority: 'HIGH',
      status: 'OPEN',
      reviewStatus: 'NEEDS_REVIEW',
      analysisStatus: 'COMPLETED',
      analysisError: null,
      resolutionNote: null,
      resolvedAt: null,
      assignedUserName: null,
      createdAt: '2026-12-03T10:00:00Z',
      updatedAt: '2026-12-03T10:00:00Z',
      latestPrediction: {
        id: 'p-1',
        modelName: 'tfidf-logreg',
        modelVersion: 'v1.0.0',
        sentiment: 'NEGATIVE',
        category: 'Payment',
        categoryConfidence: 0.52,
        predictedPriority: 'HIGH',
        source: 'RULE_BASED',
        createdAt: '2026-12-03T10:00:01Z',
      },
    });
    mockedTicket.getGenerations.mockResolvedValueOnce([
      {
        id: 'g-1',
        modelName: 'gemini-3.5-flash-lite',
        response: 'As per our policy, deducted amounts are reviewed within 5 to 7 days.',
        status: 'DRAFT',
        citations: [
          {
            chunkId: 'c-1',
            documentId: 'd-1',
            documentName: 'refund-policy.pdf',
            pageNumber: 2,
            chunkIndex: 0,
            excerpt: 'Refund policy excerpt',
          },
        ],
        reviewedByEmail: null,
        reviewedAt: null,
        createdAt: '2026-12-03T10:00:02Z',
      },
    ]);
    mockedTicket.getSimilarTickets.mockResolvedValueOnce([
      {
        ticketId: '0987abcd-0000-0000-0000-000000000001',
        title: 'Previous refund',
        resolutionNote: 'Settled.',
        similarityScore: 0.88,
      },
    ]);

    render(
      <AuthProvider>
        <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
          <DashboardPage />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(await screen.findByText(/My queue/i)).toBeInTheDocument();
    expect(screen.getByText('Payment deducted, order not delivered')).toBeInTheDocument();
    expect(await screen.findByText(/Needs review: category confidence is below 0\.60/i)).toBeInTheDocument();
    expect(screen.getByText(/refund-policy\.pdf · p\.2/)).toBeInTheDocument();
    expect(screen.getByText(/Similar: TKT-0987/)).toBeInTheDocument();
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

    render(
      <AuthProvider>
        <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
          <SettingsPage />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(await screen.findByText('Acme Support')).toBeInTheDocument();
    expect(screen.getByText('100 requests / day')).toBeInTheDocument();
    expect(screen.getByText('Ankit Raj')).toBeInTheDocument();
  });

  it('provisions members and displays audit logs in AdminPage', async () => {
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
    mockedAdmin.getAuditLogs.mockResolvedValueOnce([
      {
        id: 'log-1',
        actorEmail: 'ankit@acme.com',
        action: 'WORKSPACE_REGISTERED',
        resourceType: 'ORGANIZATION',
        resourceId: 'org-1',
        createdAt: '2026-12-03T10:00:00Z',
      },
    ]);
    mockedAdmin.addMember.mockResolvedValueOnce({
      userId: 'u-2',
      fullName: 'Riya Portal',
      email: 'riya@acme.com',
      role: 'VIEWER',
      joinedAt: '2026-12-04T10:00:00Z',
    });
    mockedAdmin.getAuditLogs.mockResolvedValueOnce([]);

    render(
      <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <AdminPage />
      </MemoryRouter>
    );

    expect(await screen.findByText('Admin Console')).toBeInTheDocument();
    expect(screen.getByText('WORKSPACE_REGISTERED')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Full name'), { target: { value: 'Riya Portal' } });
    fireEvent.change(screen.getByLabelText('Work email'), { target: { value: 'riya@acme.com' } });
    fireEvent.change(screen.getByLabelText(/Temporary password/i), { target: { value: 'StrongPass@1' } });
    fireEvent.change(screen.getByLabelText('New member role'), { target: { value: 'VIEWER' } });
    fireEvent.click(screen.getByRole('button', { name: 'Create User' }));

    await waitFor(() => {
      expect(mockedAdmin.addMember).toHaveBeenCalledWith({
        fullName: 'Riya Portal',
        email: 'riya@acme.com',
        password: 'StrongPass@1',
        role: 'VIEWER',
      });
    });
    expect(await screen.findByText('Riya Portal')).toBeInTheDocument();
  });

  it('hides internal notes in UserPortalPage detail view', async () => {
    mockedTicket.getTicket.mockResolvedValueOnce({
      id: 't-1',
      title: 'Order delayed',
      description: 'Package stuck in transit.',
      customerName: 'Riya',
      customerEmail: 'riya@example.com',
      category: 'Delivery',
      priority: 'HIGH',
      status: 'IN_PROGRESS',
      reviewStatus: 'NOT_REQUIRED',
      analysisStatus: 'COMPLETED',
      analysisError: null,
      resolutionNote: null,
      resolvedAt: null,
      assignedUserName: 'Agent A',
      createdAt: '2026-12-04T10:00:00Z',
      updatedAt: '2026-12-04T10:00:00Z',
      latestPrediction: null,
    });
    mockedTicket.getMessages.mockResolvedValueOnce([
      {
        id: 'm-1',
        senderType: 'AGENT',
        senderName: 'Agent A',
        content: 'We are tracking this shipment for you.',
        createdAt: '2026-12-04T10:05:00Z',
      },
      {
        id: 'm-2',
        senderType: 'INTERNAL_NOTE',
        senderName: 'Agent A',
        content: 'Secret internal finance escalation note',
        createdAt: '2026-12-04T10:06:00Z',
      },
    ]);

    render(
      <MemoryRouter initialEntries={['/portal/tickets/t-1']} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <Routes>
          <Route path="/portal/tickets/:ticketId" element={<UserPortalPage />} />
        </Routes>
      </MemoryRouter>
    );

    expect(await screen.findByText('Order delayed')).toBeInTheDocument();
    expect(screen.getByText('We are tracking this shipment for you.')).toBeInTheDocument();
    expect(screen.queryByText('Secret internal finance escalation note')).not.toBeInTheDocument();
  });

  it('rejects non-admin accounts on AdminLoginPage', async () => {
    localStorage.clear();
    mockedAuth.login.mockResolvedValueOnce({
      accessToken: 'jwt-agent',
      user: {
        userId: 'u-2',
        organizationId: 'org-1',
        email: 'agent@acme.com',
        fullName: 'Agent One',
        organizationName: 'Acme Support',
        role: 'AGENT',
      },
    });

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/admin/login']} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
          <Routes>
            <Route path="/admin/login" element={<AdminLoginPage />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    fireEvent.change(screen.getByLabelText('Admin email'), { target: { value: 'agent@acme.com' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'AgentPass@1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Sign in to Admin Console' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Access denied: This account does not have Administrator privileges.'
    );
  });
});
