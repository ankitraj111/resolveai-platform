import { Priority, Role, Sentiment, TicketCategory, TicketStatus } from './common';

export interface AnalyticsOverview {
  totalTickets: number;
  openTickets: number;
  resolvedTickets: number;
  needsReviewTickets: number;
  byStatus: Partial<Record<TicketStatus, number>>;
  bySentiment: Partial<Record<Sentiment, number>>;
}

export interface CategoryMetric {
  category: TicketCategory | 'Unassigned';
  count: number;
}

export interface PriorityMetric {
  priority: Priority;
  count: number;
}

export interface OrganizationInfo {
  id: string;
  name: string;
  plan: string;
  dailyAiQuota: number;
  createdAt: string;
}

export interface OrganizationMember {
  userId: string;
  fullName: string;
  email: string;
  role: Role;
  joinedAt: string;
}

export interface AddMemberRequest {
  fullName: string;
  email: string;
  password: string;
  role: Role;
}

export interface UpdateOrganizationRequest {
  name: string;
  dailyAiQuota: number;
}

export interface AuditLogEntry {
  id: string;
  actorEmail: string;
  action: string;
  resourceType: string;
  resourceId: string | null;
  createdAt: string;
}
