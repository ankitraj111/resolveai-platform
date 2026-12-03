export type Role = 'ADMIN' | 'AGENT' | 'VIEWER';

export type TicketStatus =
  | 'OPEN'
  | 'IN_PROGRESS'
  | 'WAITING_FOR_CUSTOMER'
  | 'RESOLVED'
  | 'CLOSED';

export type AnalysisStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';

export type ReviewStatus = 'NOT_REQUIRED' | 'NEEDS_REVIEW' | 'REVIEWED';

export type TicketCategory =
  | 'Payment'
  | 'Order'
  | 'Delivery'
  | 'Refund'
  | 'Account'
  | 'Technical Support'
  | 'Other';

export type Sentiment = 'POSITIVE' | 'NEUTRAL' | 'NEGATIVE';

export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export interface ApiError {
  code: string;
  message: string;
  timestamp: string;
  path: string;
}
