import {
  AnalysisStatus,
  Priority,
  ReviewStatus,
  Sentiment,
  TicketCategory,
  TicketStatus,
} from './common';

export type GenerationStatus = 'DRAFT' | 'APPROVED' | 'REJECTED';
export type PredictionSource = 'ML' | 'RULE_BASED';

export interface TicketSummary {
  id: string;
  title: string;
  description: string;
  customerName: string;
  customerEmail: string;
  category: TicketCategory | null;
  priority: Priority;
  status: TicketStatus;
  reviewStatus: ReviewStatus;
  analysisStatus: AnalysisStatus;
  assignedUserName: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface MlPrediction {
  id: string;
  modelName: string;
  modelVersion: string;
  sentiment: Sentiment | null;
  category: TicketCategory | null;
  categoryConfidence: number | null;
  predictedPriority: Priority | null;
  source: PredictionSource;
  createdAt: string;
}

export interface SimilarTicket {
  ticketId: string;
  title: string;
  resolutionNote: string | null;
  similarityScore: number;
}

export interface AiCitation {
  chunkId: string;
  documentId: string;
  documentName: string;
  pageNumber: number | null;
  chunkIndex: number;
  excerpt: string;
}

export interface AiGeneration {
  id: string;
  modelName: string;
  response: string;
  status: GenerationStatus;
  citations: AiCitation[];
  reviewedByEmail: string | null;
  reviewedAt: string | null;
  createdAt: string;
}

export interface TicketDetail extends TicketSummary {
  assignedUserId?: string | null;
  analysisError: string | null;
  resolutionNote: string | null;
  resolvedAt: string | null;
  latestPrediction: MlPrediction | null;
}

export type MessageSenderType = 'CUSTOMER' | 'AGENT' | 'INTERNAL_NOTE';

export interface TicketMessage {
  id: string;
  senderType: MessageSenderType | string;
  senderName: string;
  content: string;
  createdAt: string;
}

export interface CreateTicketMessageRequest {
  content: string;
  senderType: 'AGENT' | 'INTERNAL_NOTE';
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TicketListQuery {
  page?: number;
  size?: number;
  status?: TicketStatus | '';
  priority?: Priority | '';
  category?: TicketCategory | '';
  search?: string;
}

export interface CreateTicketRequest {
  title: string;
  description: string;
  customerName: string;
  customerEmail: string;
}

export interface UpdateTicketStatusRequest {
  status: TicketStatus;
  resolutionNote?: string;
}
