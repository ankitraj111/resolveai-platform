import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { vi } from 'vitest';
import { organizationApi } from './api/analyticsApi';
import { ticketApi } from './api/ticketApi';
import { TicketDetailPage } from './pages/TicketDetailPage';
import { TicketsPage } from './pages/TicketsPage';

vi.mock('./api/analyticsApi', () => ({
  organizationApi: {
    getCurrent: vi.fn(),
    getMembers: vi.fn(),
  },
}));

vi.mock('./api/ticketApi', () => ({
  ticketApi: {
    listTickets: vi.fn(),
    getTicket: vi.fn(),
    createTicket: vi.fn(),
    updateStatus: vi.fn(),
    assignTicket: vi.fn(),
    getMessages: vi.fn(),
    addMessage: vi.fn(),
    runAnalysis: vi.fn(),
    getSimilarTickets: vi.fn(),
    getGenerations: vi.fn(),
    generateResponse: vi.fn(),
    approveGeneration: vi.fn(),
    rejectGeneration: vi.fn(),
  },
}));

const mockedApi = vi.mocked(ticketApi);
const mockedOrgApi = vi.mocked(organizationApi);

describe('Tickets & AI Copilot Workflows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders ticket list, handles empty state, and validates create modal', async () => {
    mockedApi.listTickets.mockResolvedValueOnce({
      content: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
    });

    render(
      <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <TicketsPage />
      </MemoryRouter>
    );

    expect(await screen.findByText(/No support tickets found/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: '+ New Ticket' }));
    fireEvent.click(screen.getByRole('button', { name: 'Create Ticket' }));
    expect(screen.getByRole('alert')).toHaveTextContent('All ticket and customer fields are required.');
  });

  it('shows error banner when ticket list request fails', async () => {
    mockedApi.listTickets.mockRejectedValueOnce(new Error('Network down'));

    render(
      <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <TicketsPage />
      </MemoryRouter>
    );

    expect(await screen.findByRole('alert')).toHaveTextContent('Failed to load tickets.');
  });

  it('renders TicketDetailPage with NEEDS_REVIEW alert, similar tickets, citations, and draft approval', async () => {
    mockedApi.getTicket.mockResolvedValueOnce({
      id: 't-1',
      title: 'Payment deducted but order missing',
      description: 'Charged Rs 999 twice.',
      customerName: 'Priya',
      customerEmail: 'priya@example.com',
      category: 'Payment',
      priority: 'URGENT',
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
        modelName: 'tfidf-logreg-ticket-classifier',
        modelVersion: 'v1.0.0',
        sentiment: 'NEGATIVE',
        category: 'Payment',
        categoryConfidence: 0.48,
        predictedPriority: 'URGENT',
        source: 'RULE_BASED',
        createdAt: '2026-12-03T10:00:05Z',
      },
    });

    mockedApi.getSimilarTickets.mockResolvedValueOnce([
      {
        ticketId: 't-0',
        title: 'Double debit resolved',
        resolutionNote: 'Verified gateway logs and initiated manual settlement.',
        similarityScore: 0.89,
      },
    ]);

    mockedApi.getGenerations.mockResolvedValueOnce([
      {
        id: 'g-1',
        modelName: 'gpt-4o-mini',
        response: 'We apologize for the duplicate deduction.',
        status: 'DRAFT',
        citations: [
          {
            chunkId: 'c-1',
            documentId: 'd-1',
            documentName: 'payment-policy.pdf',
            pageNumber: 2,
            chunkIndex: 4,
            excerpt: 'Duplicate charges are verified with gateway settlement.',
          },
        ],
        reviewedByEmail: null,
        reviewedAt: null,
        createdAt: '2026-12-03T10:01:00Z',
      },
    ]);

    mockedApi.approveGeneration.mockResolvedValueOnce({
      id: 'g-1',
      modelName: 'gpt-4o-mini',
      response: 'Updated approved reply.',
      status: 'APPROVED',
      citations: [],
      reviewedByEmail: 'agent@acme.com',
      reviewedAt: '2026-12-03T10:05:00Z',
      createdAt: '2026-12-03T10:01:00Z',
    });

    mockedOrgApi.getMembers.mockResolvedValueOnce([
      {
        userId: 'u-1',
        fullName: 'Ankit Agent',
        email: 'ankit@acme.com',
        role: 'AGENT',
        joinedAt: '2026-12-03T09:00:00Z',
      },
    ]);

    mockedApi.getMessages.mockResolvedValueOnce([
      {
        id: 'm-1',
        senderType: 'CUSTOMER',
        senderName: 'Priya',
        content: 'Charged Rs 999 twice.',
        createdAt: '2026-12-03T10:00:00Z',
      },
    ]);

    mockedApi.assignTicket.mockResolvedValueOnce({
      id: 't-1',
      title: 'Payment deducted but order missing',
      description: 'Charged Rs 999 twice.',
      customerName: 'Priya',
      customerEmail: 'priya@example.com',
      category: 'Payment',
      priority: 'URGENT',
      status: 'OPEN',
      reviewStatus: 'NEEDS_REVIEW',
      analysisStatus: 'COMPLETED',
      analysisError: null,
      resolutionNote: null,
      resolvedAt: null,
      assignedUserId: 'u-1',
      assignedUserName: 'Ankit Agent',
      createdAt: '2026-12-03T10:00:00Z',
      updatedAt: '2026-12-03T10:00:00Z',
      latestPrediction: null,
    });

    mockedApi.addMessage.mockResolvedValueOnce({
      id: 'm-2',
      senderType: 'AGENT',
      senderName: 'Ankit Agent',
      content: 'Updated approved reply.',
      createdAt: '2026-12-03T10:06:00Z',
    });

    render(
      <MemoryRouter
        initialEntries={['/tickets/t-1']}
        future={{ v7_startTransition: true, v7_relativeSplatPath: true }}
      >
        <Routes>
          <Route path="/tickets/:ticketId" element={<TicketDetailPage />} />
        </Routes>
      </MemoryRouter>
    );

    expect(await screen.findByText(/Human Review Required:/i)).toBeInTheDocument();
    expect(screen.getByText(/Double debit resolved/)).toBeInTheDocument();
    expect(screen.getByText(/payment-policy\.pdf/)).toBeInTheDocument();

    const editor = screen.getByLabelText(/Response Draft/i);
    fireEvent.change(editor, { target: { value: 'Updated approved reply.' } });
    fireEvent.click(screen.getByRole('button', { name: 'Approve Draft' }));

    await waitFor(() => {
      expect(mockedApi.approveGeneration).toHaveBeenCalledWith('g-1', 'Updated approved reply.');
    });
    expect(await screen.findByText('APPROVED')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Assigned agent'), { target: { value: 'u-1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Assign' }));
    await waitFor(() => {
      expect(mockedApi.assignTicket).toHaveBeenCalledWith('t-1', 'u-1');
    });

    fireEvent.click(screen.getByRole('button', { name: 'Copy to Reply Box' }));
    fireEvent.click(screen.getByRole('button', { name: 'Send Message' }));
    await waitFor(() => {
      expect(mockedApi.addMessage).toHaveBeenCalledWith('t-1', {
        content: 'Updated approved reply.',
        senderType: 'AGENT',
      });
    });
    expect(await screen.findByText('Ankit Agent')).toBeInTheDocument();
  });
});
