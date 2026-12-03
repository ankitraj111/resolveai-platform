import apiClient from './client';
import { KnowledgeDocument } from '../types/knowledge';

export const knowledgeApi = {
  async listDocuments(): Promise<KnowledgeDocument[]> {
    const { data } = await apiClient.get<KnowledgeDocument[]>('/knowledge/documents');
    return data;
  },

  async uploadDocument(file: File): Promise<KnowledgeDocument> {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await apiClient.post<KnowledgeDocument>('/knowledge/documents', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 30000,
    });
    return data;
  },

  async deleteDocument(id: string): Promise<void> {
    await apiClient.delete(`/knowledge/documents/${id}`);
  },
};
