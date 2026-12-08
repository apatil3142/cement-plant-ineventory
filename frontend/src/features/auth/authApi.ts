import { apiClient } from '@/lib/axios';
import type { AuthResponse, PlantDto, UserProfile } from '@/types/api';

export interface LoginPayload {
  username: string;
  password: string;
}

export const authApi = {
  login: async (payload: LoginPayload): Promise<AuthResponse> => {
    const { data } = await apiClient.post<AuthResponse>('/auth/login', payload);
    return data;
  },
  refresh: async (): Promise<AuthResponse> => {
    const { data } = await apiClient.post<AuthResponse>('/auth/refresh');
    return data;
  },
  logout: async (): Promise<void> => {
    await apiClient.post('/auth/logout');
  },
  me: async (): Promise<UserProfile> => {
    const { data } = await apiClient.get<UserProfile>('/auth/me');
    return data;
  },
  listPlants: async (): Promise<PlantDto[]> => {
    const { data } = await apiClient.get<PlantDto[]>('/plants');
    return data;
  },
};
