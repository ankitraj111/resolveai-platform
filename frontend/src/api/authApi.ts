import apiClient from './client';
import { AuthResponse, AuthUser, LoginRequest, RegisterRequest } from '../types/auth';

export const authApi = {
  async warmUpBackend(): Promise<void> {
    const baseUrl = apiClient.defaults.baseURL || '';
    if (!baseUrl.startsWith('http') || typeof fetch !== 'function') {
      return;
    }
    const healthUrl = `${baseUrl.replace(/\/api\/?$/, '')}/actuator/health`;
    await fetch(healthUrl, { mode: 'no-cors' }).catch(() => undefined);
  },

  async login(payload: LoginRequest): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/login', payload);
    return data;
  },

  async register(payload: RegisterRequest): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/register', payload);
    return data;
  },

  async me(): Promise<AuthUser> {
    const { data } = await apiClient.get<AuthUser>('/auth/me');
    return data;
  },
};
