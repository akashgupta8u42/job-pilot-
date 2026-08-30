import api, { clearStoredTokens, setStoredTokens } from './api.js';
import {
  AuthResponse,
  LoginRequest,
  RegisterRequest,
  TokenResponse,
  UserProfileResponse,
} from '../types/auth.js';

export const authService = {
  async register(data: RegisterRequest): Promise<AuthResponse> {
    const response = await api.post<AuthResponse>('/auth/register', data);
    setStoredTokens(response.data.accessToken, response.data.refreshToken);
    return response.data;
  },

  async login(data: LoginRequest): Promise<AuthResponse> {
    const response = await api.post<AuthResponse>('/auth/login', data);
    setStoredTokens(response.data.accessToken, response.data.refreshToken);
    return response.data;
  },

  async refreshToken(refreshToken: string): Promise<TokenResponse> {
    const response = await api.post<TokenResponse>('/auth/refresh', { refreshToken });
    setStoredTokens(response.data.accessToken, response.data.refreshToken);
    return response.data;
  },

  async getCurrentUser(): Promise<UserProfileResponse> {
    const response = await api.get<UserProfileResponse>('/auth/me');
    return response.data;
  },

  async logout(): Promise<void> {
    try {
      await api.post('/auth/logout');
    } finally {
      clearStoredTokens();
    }
  },
};
