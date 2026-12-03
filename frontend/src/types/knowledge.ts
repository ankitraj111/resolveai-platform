export type DocumentStatus = 'UPLOADED' | 'PROCESSING' | 'READY' | 'FAILED';

export interface KnowledgeDocument {
  id: string;
  filename: string;
  status: DocumentStatus;
  errorMessage: string | null;
  pageCount: number | null;
  createdAt: string;
}
