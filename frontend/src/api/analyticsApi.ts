import apiClient from './client';
import {
  AddMemberRequest,
  AnalyticsOverview,
  AuditLogEntry,
  CategoryMetric,
  OrganizationInfo,
  OrganizationMember,
  PriorityMetric,
  UpdateOrganizationRequest,
} from '../types/analytics';
import { Role } from '../types/common';

export const analyticsApi = {
  async getOverview(): Promise<AnalyticsOverview> {
    const { data } = await apiClient.get<AnalyticsOverview>('/analytics/overview');
    return data;
  },

  async getByCategory(): Promise<CategoryMetric[]> {
    const { data } = await apiClient.get<CategoryMetric[]>('/analytics/tickets-by-category');
    return data;
  },

  async getByPriority(): Promise<PriorityMetric[]> {
    const { data } = await apiClient.get<PriorityMetric[]>('/analytics/tickets-by-priority');
    return data;
  },
};

export const organizationApi = {
  async getCurrent(): Promise<OrganizationInfo> {
    const { data } = await apiClient.get<OrganizationInfo>('/organizations/current');
    return data;
  },

  async getMembers(): Promise<OrganizationMember[]> {
    const { data } = await apiClient.get<OrganizationMember[]>('/organizations/members');
    return data;
  },
};

export const adminApi = {
  async addMember(payload: AddMemberRequest): Promise<OrganizationMember> {
    const { data } = await apiClient.post<OrganizationMember>('/admin/members', payload);
    return data;
  },

  async updateMemberRole(userId: string, role: Role): Promise<OrganizationMember> {
    const { data } = await apiClient.patch<OrganizationMember>(`/admin/members/${userId}/role`, {
      role,
    });
    return data;
  },

  async updateOrganization(payload: UpdateOrganizationRequest): Promise<OrganizationInfo> {
    const { data } = await apiClient.patch<OrganizationInfo>('/admin/organization', payload);
    return data;
  },

  async getAuditLogs(): Promise<AuditLogEntry[]> {
    const { data } = await apiClient.get<AuditLogEntry[]>('/admin/audit-logs');
    return data;
  },
};
