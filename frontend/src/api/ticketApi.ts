import apiClient from './client';
import {
  AiGeneration,
  CreateTicketMessageRequest,
  CreateTicketRequest,
  PageResponse,
  SimilarTicket,
  TicketDetail,
  TicketListQuery,
  TicketMessage,
  TicketSummary,
  UpdateTicketStatusRequest,
} from '../types/ticket';

export const ticketApi = {
  async listTickets(query: TicketListQuery = {}): Promise<PageResponse<TicketSummary>> {
    const params = Object.fromEntries(
      Object.entries(query).filter(([, v]) => v !== '' && v !== undefined)
    );
    const { data } = await apiClient.get<PageResponse<TicketSummary>>('/tickets', { params });
    return data;
  },

  async getTicket(id: string): Promise<TicketDetail> {
    const { data } = await apiClient.get<TicketDetail>(`/tickets/${id}`);
    return data;
  },

  async createTicket(payload: CreateTicketRequest): Promise<TicketSummary> {
    const { data } = await apiClient.post<TicketSummary>('/tickets', payload);
    return data;
  },

  async updateStatus(id: string, payload: UpdateTicketStatusRequest): Promise<TicketDetail> {
    const { data } = await apiClient.patch<TicketDetail>(`/tickets/${id}/status`, payload);
    return data;
  },

  async assignTicket(id: string, assignedUserId: string): Promise<TicketDetail> {
    const { data } = await apiClient.patch<TicketDetail>(`/tickets/${id}/assign`, {
      assignedUserId,
    });
    return data;
  },

  async getMessages(id: string): Promise<TicketMessage[]> {
    const { data } = await apiClient.get<TicketMessage[]>(`/tickets/${id}/messages`);
    return data;
  },

  async addMessage(id: string, payload: CreateTicketMessageRequest): Promise<TicketMessage> {
    const { data } = await apiClient.post<TicketMessage>(`/tickets/${id}/messages`, payload);
    return data;
  },

  async runAnalysis(id: string): Promise<void> {
    await apiClient.post(`/tickets/${id}/analyze`);
  },

  async getSimilarTickets(id: string): Promise<SimilarTicket[]> {
    const { data } = await apiClient.get<SimilarTicket[]>(`/tickets/${id}/similar`);
    return data;
  },

  async getGenerations(id: string): Promise<AiGeneration[]> {
    const { data } = await apiClient.get<AiGeneration[]>(`/tickets/${id}/generations`);
    return data;
  },

  async generateResponse(id: string): Promise<AiGeneration> {
    const { data } = await apiClient.post<AiGeneration>(`/tickets/${id}/generate-response`);
    return data;
  },

  async approveGeneration(generationId: string, editedResponse?: string): Promise<AiGeneration> {
    const { data } = await apiClient.post<AiGeneration>(
      `/ai-generations/${generationId}/approve`,
      { editedResponse }
    );
    return data;
  },

  async rejectGeneration(generationId: string, reason?: string): Promise<AiGeneration> {
    const { data } = await apiClient.post<AiGeneration>(
      `/ai-generations/${generationId}/reject`,
      { reason }
    );
    return data;
  },
};
