import { apiClient } from '@/lib/axios';
import type { PagedResponse, RoleDto, UserProfile } from '@/types/api';

export interface CreateUserPayload {
  username: string;
  email: string;
  fullName: string;
  password: string;
  plantId: number;
  roles: string[];
}

export const usersApi = {
  list: async (params: { page: number; size: number; search?: string }): Promise<PagedResponse<UserProfile>> => {
    const { data } = await apiClient.get<PagedResponse<UserProfile>>('/users', { params });
    return data;
  },
  roles: async (): Promise<RoleDto[]> => {
    const { data } = await apiClient.get<RoleDto[]>('/users/roles');
    return data;
  },
  create: async (payload: CreateUserPayload): Promise<UserProfile> => {
    const { data } = await apiClient.post<UserProfile>('/users', payload);
    return data;
  },
};
