import { Role } from './common';

export interface AuthUser {
  userId: string;
  organizationId: string;
  email: string;
  fullName?: string;
  organizationName?: string;
  role: Role;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  organizationName: string;
  fullName: string;
  email: string;
  password: string;
}

export interface AuthResponse {
  accessToken: string;
  user: AuthUser;
}
