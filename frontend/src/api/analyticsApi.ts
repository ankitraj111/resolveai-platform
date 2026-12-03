import apiClient from './client';
import {
  AnalyticsOverview,
  CategoryMetric,
  OrganizationInfo,
  OrganizationMember,
  PriorityMetric,
} from '../types/analytics';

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
