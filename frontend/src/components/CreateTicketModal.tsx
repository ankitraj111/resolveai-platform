import { FormEvent, useState } from 'react';
import { ticketApi } from '../api/ticketApi';
import { TicketSummary } from '../types/ticket';
import { extractApiErrorMessage } from '../utils/errorUtils';

interface CreateTicketModalProps {
  isOpen: boolean;
  onClose: () => void;
  onCreated: (ticket: TicketSummary) => void;
}

export function CreateTicketModal({ isOpen, onClose, onCreated }: CreateTicketModalProps) {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [customerName, setCustomerName] = useState('');
  const [customerEmail, setCustomerEmail] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (!isOpen) {
    return null;
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!title.trim() || !description.trim() || !customerName.trim() || !customerEmail.trim()) {
      setError('All ticket and customer fields are required.');
      return;
    }

    setSubmitting(true);
    try {
      const created = await ticketApi.createTicket({
        title: title.trim(),
        description: description.trim(),
        customerName: customerName.trim(),
        customerEmail: customerEmail.trim(),
      });
      setTitle('');
      setDescription('');
      setCustomerName('');
      setCustomerEmail('');
      onCreated(created);
      onClose();
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to create ticket.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="create-ticket-title"
    >
      <div className="w-full max-w-lg rounded-xl border border-slate-200 bg-white p-6 shadow-lg">
        <div className="flex items-center justify-between">
          <h2 id="create-ticket-title" className="text-lg font-semibold text-slate-900">
            Create Support Ticket
          </h2>
          <button
            type="button"
            onClick={onClose}
            className="text-sm text-slate-500 hover:text-slate-700"
          >
            Cancel
          </button>
        </div>

        {error && (
          <div
            role="alert"
            className="mt-4 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700"
          >
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="mt-4 space-y-4" noValidate>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="ticket-customer-name" className="block text-xs font-medium text-slate-700">
                Customer name
              </label>
              <input
                id="ticket-customer-name"
                type="text"
                value={customerName}
                onChange={(e) => setCustomerName(e.target.value)}
                className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                placeholder="Priya Sharma"
              />
            </div>
            <div>
              <label htmlFor="ticket-customer-email" className="block text-xs font-medium text-slate-700">
                Customer email
              </label>
              <input
                id="ticket-customer-email"
                type="email"
                value={customerEmail}
                onChange={(e) => setCustomerEmail(e.target.value)}
                className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                placeholder="priya@example.com"
              />
            </div>
          </div>

          <div>
            <label htmlFor="ticket-title" className="block text-xs font-medium text-slate-700">
              Subject
            </label>
            <input
              id="ticket-title"
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              placeholder="Payment deducted but order not delivered"
            />
          </div>

          <div>
            <label htmlFor="ticket-description" className="block text-xs font-medium text-slate-700">
              Description
            </label>
            <textarea
              id="ticket-description"
              rows={4}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              placeholder="Describe the customer issue..."
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Close
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-60"
            >
              {submitting ? 'Creating...' : 'Create Ticket'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
