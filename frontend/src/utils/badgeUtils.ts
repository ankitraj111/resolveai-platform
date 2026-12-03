import { AnalysisStatus, Priority, Sentiment, TicketStatus } from '../types/common';
import { DocumentStatus } from '../types/knowledge';
import { GenerationStatus } from '../types/ticket';

export type BadgeTone = 'neutral' | 'info' | 'success' | 'warning' | 'danger';

export function ticketStatusTone(status: TicketStatus): BadgeTone {
  switch (status) {
    case 'OPEN':
      return 'info';
    case 'IN_PROGRESS':
      return 'warning';
    case 'WAITING_FOR_CUSTOMER':
      return 'neutral';
    case 'RESOLVED':
    case 'CLOSED':
      return 'success';
  }
}

export function priorityTone(priority: Priority): BadgeTone {
  switch (priority) {
    case 'URGENT':
      return 'danger';
    case 'HIGH':
      return 'warning';
    case 'MEDIUM':
      return 'info';
    case 'LOW':
      return 'neutral';
  }
}

export function sentimentTone(sentiment: Sentiment): BadgeTone {
  switch (sentiment) {
    case 'NEGATIVE':
      return 'danger';
    case 'POSITIVE':
      return 'success';
    case 'NEUTRAL':
      return 'neutral';
  }
}

export function analysisStatusTone(status: AnalysisStatus): BadgeTone {
  switch (status) {
    case 'COMPLETED':
      return 'success';
    case 'PROCESSING':
    case 'PENDING':
      return 'info';
    case 'FAILED':
      return 'danger';
  }
}

export function generationStatusTone(status: GenerationStatus): BadgeTone {
  switch (status) {
    case 'APPROVED':
      return 'success';
    case 'REJECTED':
      return 'danger';
    case 'DRAFT':
      return 'warning';
  }
}

export function documentStatusTone(status: DocumentStatus): BadgeTone {
  switch (status) {
    case 'READY':
      return 'success';
    case 'PROCESSING':
    case 'UPLOADED':
      return 'info';
    case 'FAILED':
      return 'danger';
  }
}

export function formatShortDate(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return iso;
  }
  return date.toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}
