import { apiClient } from '@/lib/axios';
import type { PagedResponse } from '@/types/api';

export type MoldStatus = 'AVAILABLE' | 'IN_USE' | 'MAINTENANCE' | 'RETIRED';
export type MoldCondition = 'GOOD' | 'FAIR' | 'NEEDS_REPAIR' | 'WORN_OUT';
export type MaintenanceType = 'PREVENTIVE' | 'REPAIR' | 'CALIBRATION' | 'RELINING';

export interface Mold {
  id: number;
  plantId: number;
  plantCode: string;
  moldCode: string;
  name: string;
  category: string | null;
  cavityCapacity: number;
  status: MoldStatus;
  condition: MoldCondition;
  totalCyclesUsed: number;
  maintenanceCycleLimit: number;
  maintenanceDue: boolean;
  active: boolean;
  compatibleProducts: Array<{ id: number; sku: string; name: string }>;
  updatedAt: string;
}

export interface MoldUsageRecord {
  id: number;
  productionBatchId: number;
  cyclesRun: number;
  usedDate: string;
  shift: string;
  notes: string | null;
  createdAt: string;
  createdBy: string;
}

export interface MoldMaintenanceRecord {
  id: number;
  serviceDate: string;
  maintenanceType: MaintenanceType;
  cost: number;
  resetCycleCounter: boolean;
  notes: string | null;
  createdAt: string;
  createdBy: string;
}

export interface SaveMoldPayload {
  moldCode: string;
  name: string;
  category?: string;
  cavityCapacity: number;
  status: MoldStatus;
  condition: MoldCondition;
  maintenanceCycleLimit: number;
  compatibleProductIds: number[];
  active: boolean;
}

export const moldsApi = {
  list: async (params: { page: number; size: number; search?: string; status?: string }): Promise<PagedResponse<Mold>> => {
    const { data } = await apiClient.get<PagedResponse<Mold>>('/molds', { params });
    return data;
  },
  listActive: async (): Promise<Mold[]> => {
    const { data } = await apiClient.get<Mold[]>('/molds/active');
    return data;
  },
  create: async (payload: SaveMoldPayload): Promise<Mold> => {
    const { data } = await apiClient.post<Mold>('/molds', payload);
    return data;
  },
  update: async (id: number, payload: SaveMoldPayload): Promise<Mold> => {
    const { data } = await apiClient.put<Mold>(`/molds/${id}`, payload);
    return data;
  },
  listUsage: async (moldId: number): Promise<MoldUsageRecord[]> => {
    const { data } = await apiClient.get<MoldUsageRecord[]>(`/molds/${moldId}/usage`);
    return data;
  },
  listMaintenance: async (moldId: number): Promise<MoldMaintenanceRecord[]> => {
    const { data } = await apiClient.get<MoldMaintenanceRecord[]>(`/molds/${moldId}/maintenance`);
    return data;
  },
  logMaintenance: async (
    moldId: number,
    payload: {
      serviceDate: string;
      maintenanceType: MaintenanceType;
      cost: number;
      resetCycleCounter: boolean;
      newStatus?: MoldStatus;
      newCondition?: MoldCondition;
      notes?: string;
    },
  ): Promise<MoldMaintenanceRecord> => {
    const { data } = await apiClient.post<MoldMaintenanceRecord>(`/molds/${moldId}/maintenance`, payload);
    return data;
  },
};
