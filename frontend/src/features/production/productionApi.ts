import { apiClient } from '@/lib/axios';
import type { PagedResponse } from '@/types/api';

export type ProductionShift = 'MORNING' | 'EVENING' | 'NIGHT' | 'GENERAL';
export type ProductionStatus = 'IN_PROGRESS' | 'PENDING_APPROVAL' | 'APPROVED' | 'CANCELLED';

export interface ProductionOrderSummary {
  id: number;
  orderNo: string;
  batchNo: string | null;
  productId: number;
  productSku: string;
  productName: string;
  productCuringDays: number;
  moldId: number;
  moldCode: string;
  plannedQty: number;
  goodQty: number;
  defectiveQty: number;
  wastageQty: number;
  efficiencyPercent: number;
  wastagePercent: number;
  materialCost: number;
  overheadCost: number;
  unitCost: number;
  productionDate: string;
  shift: ProductionShift;
  status: ProductionStatus;
  curingReadyDate: string | null;
  approvedBy: string | null;
  rejectionReason: string | null;
  createdAt: string;
}

export interface BomRequirement {
  rawMaterialId: number;
  rawMaterialCode: string;
  rawMaterialName: string;
  baseUnit: string;
  qtyPerUnit: number;
  plannedQty: number;
}

export interface MaterialConsumption {
  id: number;
  rawMaterialId: number;
  rawMaterialCode: string;
  rawMaterialName: string;
  baseUnit: string;
  plannedQty: number;
  actualQty: number;
  varianceQty: number;
  variancePercent: number;
  unitCostSnapshot: number;
  totalCost: number;
  createdAt: string;
}

export interface ProductionOrderDetail {
  order: ProductionOrderSummary;
  notes: string | null;
  bomRequirements: BomRequirement[];
  consumptions: MaterialConsumption[];
}

export interface FinishedGoodsTotals {
  plantId: number;
  plantCode: string;
  totalAvailableQty: number;
  totalCuringQty: number;
  totalReservedQty: number;
  totalDamagedQty: number;
  totalValuation: number;
}

export const productionApi = {
  listOrders: async (params: {
    page: number;
    size: number;
    status?: ProductionStatus;
    search?: string;
  }): Promise<PagedResponse<ProductionOrderSummary>> => {
    const { data } = await apiClient.get<PagedResponse<ProductionOrderSummary>>('/production/orders', { params });
    return data;
  },
  getDetail: async (id: number): Promise<ProductionOrderDetail> => {
    const { data } = await apiClient.get<ProductionOrderDetail>(`/production/orders/${id}`);
    return data;
  },
  createOrder: async (payload: {
    productId: number;
    moldId: number;
    plannedQty: number;
    productionDate: string;
    shift: ProductionShift;
    notes?: string;
  }): Promise<ProductionOrderDetail> => {
    const { data } = await apiClient.post<ProductionOrderDetail>('/production/orders', payload);
    return data;
  },
  recordConsumption: async (
    orderId: number,
    items: Array<{ rawMaterialId: number; plannedQty?: number; actualQty: number }>,
  ): Promise<ProductionOrderDetail> => {
    const { data } = await apiClient.post<ProductionOrderDetail>(`/production/orders/${orderId}/consumptions`, {
      items,
    });
    return data;
  },
  submitOutput: async (
    orderId: number,
    payload: { goodQty: number; defectiveQty: number; wastageQty: number; overheadCost: number },
  ): Promise<ProductionOrderDetail> => {
    const { data } = await apiClient.post<ProductionOrderDetail>(`/production/orders/${orderId}/submit-output`, payload);
    return data;
  },
  approveOrder: async (orderId: number): Promise<ProductionOrderDetail> => {
    const { data } = await apiClient.post<ProductionOrderDetail>(`/production/orders/${orderId}/approve`);
    return data;
  },
  rejectOrder: async (orderId: number, reason: string): Promise<ProductionOrderDetail> => {
    const { data } = await apiClient.post<ProductionOrderDetail>(`/production/orders/${orderId}/reject`, { reason });
    return data;
  },
  getFinishedGoodsSummary: async (): Promise<FinishedGoodsTotals> => {
    const { data } = await apiClient.get<FinishedGoodsTotals>('/inventory/finished-goods/summary');
    return data;
  },
};
