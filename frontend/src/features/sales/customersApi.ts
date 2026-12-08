import { apiClient } from '@/lib/axios';
import type { PagedResponse } from '@/types/api';

export interface Customer {
  id: number;
  name: string;
  contactPerson: string | null;
  phone: string | null;
  email: string | null;
  address: string | null;
  taxId: string | null;
  creditLimit: number;
  outstandingBalance: number;
  active: boolean;
  updatedAt: string;
}

export interface SaveCustomerPayload {
  name: string;
  contactPerson?: string;
  phone?: string;
  email?: string;
  address?: string;
  creditLimit: number;
  active: boolean;
}

export const customersApi = {
  list: async (params: { page: number; size: number; search?: string }): Promise<PagedResponse<Customer>> => {
    const { data } = await apiClient.get<PagedResponse<Customer>>('/customers', { params });
    return data;
  },
  listAllActive: async (): Promise<Customer[]> => {
    const { data } = await apiClient.get<Customer[]>('/customers/active');
    return data;
  },
  create: async (payload: SaveCustomerPayload): Promise<Customer> => {
    const { data } = await apiClient.post<Customer>('/customers', payload);
    return data;
  },
  update: async (id: number, payload: SaveCustomerPayload): Promise<Customer> => {
    const { data } = await apiClient.put<Customer>(`/customers/${id}`, payload);
    return data;
  },
};
