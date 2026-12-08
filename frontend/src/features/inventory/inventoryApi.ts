import { apiClient } from '@/lib/axios';
import type { PagedResponse } from '@/types/api';

export interface FgStockItem {
  productId: number;
  sku: string;
  productName: string;
  categoryId: number;
  categoryName: string;
  unit: string;
  curingDays: number;
  curingQty: number;
  availableQty: number;
  reservedQty: number;
  damagedQty: number;
  totalGoodQty: number;
  avgUnitCost: number;
  stockValue: number;
  sellingPrice: number;
  lastUpdatedAt: string | null;
}

export interface FgStockOverview {
  plantId: number;
  plantCode: string;
  totalAvailableQty: number;
  totalCuringQty: number;
  totalReservedQty: number;
  totalDamagedQty: number;
  totalValuation: number;
  items: FgStockItem[];
}

export type FgTxnType =
  | 'PRODUCTION_TO_CURING'
  | 'PRODUCTION_IN'
  | 'CURING_RELEASE'
  | 'SALES_RESERVATION'
  | 'SALES_UNRESERVATION'
  | 'SALE_OUT'
  | 'DAMAGE_OUT'
  | 'ADJUSTMENT_IN'
  | 'ADJUSTMENT_OUT'
  | 'OPENING_BALANCE';

export interface FgLedgerEntry {
  id: number;
  productId: number;
  productSku: string;
  productName: string;
  unit: string;
  txnType: FgTxnType;
  qtyChange: number;
  balanceAfter: number;
  unitCost: number;
  refType: string;
  refId: number | null;
  remarks: string | null;
  createdAt: string;
  createdBy: string;
}

export type FgAdjustmentType = 'OPENING_BALANCE' | 'ADD' | 'DEDUCT' | 'DAMAGE_WRITE_OFF';
export type FgAdjustmentStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface FgAdjustment {
  id: number;
  productId: number;
  productSku: string;
  productName: string;
  unit: string;
  adjustmentType: FgAdjustmentType;
  quantity: number;
  unitCost: number | null;
  reason: string;
  status: FgAdjustmentStatus;
  approvedBy: string | null;
  approvedAt: string | null;
  rejectionReason: string | null;
  createdAt: string;
  createdBy: string;
}

export const inventoryApi = {
  getOverview: async (categoryId?: number): Promise<FgStockOverview> => {
    const { data } = await apiClient.get<FgStockOverview>('/inventory/finished-goods', {
      params: { categoryId },
    });
    return data;
  },
  releaseCuring: async (payload: { productId: number; quantity: number; remarks?: string }): Promise<FgStockItem> => {
    const { data } = await apiClient.post<FgStockItem>('/inventory/finished-goods/curing-release', payload);
    return data;
  },
  getLedger: async (params: {
    page: number;
    size: number;
    productId?: number;
    txnType?: FgTxnType;
  }): Promise<PagedResponse<FgLedgerEntry>> => {
    const { data } = await apiClient.get<PagedResponse<FgLedgerEntry>>('/inventory/finished-goods/ledger', {
      params,
    });
    return data;
  },
  listAdjustments: async (params: {
    page: number;
    size: number;
    status?: FgAdjustmentStatus;
  }): Promise<PagedResponse<FgAdjustment>> => {
    const { data } = await apiClient.get<PagedResponse<FgAdjustment>>('/inventory/finished-goods/adjustments', {
      params,
    });
    return data;
  },
  createAdjustment: async (payload: {
    productId: number;
    adjustmentType: FgAdjustmentType;
    quantity: number;
    unitCost?: number;
    reason: string;
  }): Promise<FgAdjustment> => {
    const { data } = await apiClient.post<FgAdjustment>('/inventory/finished-goods/adjustments', payload);
    return data;
  },
  approveAdjustment: async (id: number): Promise<FgAdjustment> => {
    const { data } = await apiClient.post<FgAdjustment>(`/inventory/finished-goods/adjustments/${id}/approve`);
    return data;
  },
  rejectAdjustment: async (id: number, rejectionReason: string): Promise<FgAdjustment> => {
    const { data } = await apiClient.post<FgAdjustment>(`/inventory/finished-goods/adjustments/${id}/reject`, {
      rejectionReason,
    });
    return data;
  },
};
