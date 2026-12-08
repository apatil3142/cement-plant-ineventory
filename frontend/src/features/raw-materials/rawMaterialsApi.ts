import { apiClient } from '@/lib/axios';
import type { PagedResponse } from '@/types/api';

export interface RawMaterial {
  id: number;
  code: string;
  name: string;
  baseUnit: string;
  defaultPurchaseUnit: string | null;
  purchaseToBaseFactor: number;
  minStockLevel: number;
  active: boolean;
  updatedAt: string;
}

export interface Supplier {
  id: number;
  name: string;
  contactPerson: string | null;
  phone: string | null;
  email: string | null;
  address: string | null;
  taxId: string | null;
  outstandingPayable: number;
  active: boolean;
  updatedAt: string;
}

export interface StockSummaryItem {
  rawMaterialId: number;
  code: string;
  name: string;
  baseUnit: string;
  currentQty: number;
  weightedAvgCost: number;
  stockValue: number;
  minStockLevel: number;
  lowStock: boolean;
  lastUpdatedAt: string | null;
}

export interface StockOverview {
  plantId: number;
  plantCode: string;
  totalMaterials: number;
  lowStockCount: number;
  totalValuation: number;
  items: StockSummaryItem[];
}

export type RmTxnType = 'PURCHASE_IN' | 'CONSUMPTION_OUT' | 'ADJUSTMENT_IN' | 'ADJUSTMENT_OUT' | 'OPENING_BALANCE';

export interface RmLedgerEntry {
  id: number;
  rawMaterialId: number;
  rawMaterialCode: string;
  rawMaterialName: string;
  baseUnit: string;
  txnType: RmTxnType;
  qtyChange: number;
  balanceAfter: number;
  unitCost: number;
  refType: string;
  refId: number | null;
  remarks: string | null;
  createdAt: string;
  createdBy: string;
}

export interface PurchaseItemDto {
  id: number;
  rawMaterialId: number;
  rawMaterialCode: string;
  rawMaterialName: string;
  baseUnit: string;
  purchaseUnit: string;
  purchaseQty: number;
  conversionFactor: number;
  baseQty: number;
  unitPrice: number;
  baseUnitCost: number;
  lineTotal: number;
}

export interface PurchaseSummary {
  id: number;
  purchaseNo: string;
  invoiceNo: string | null;
  purchaseDate: string;
  supplierId: number;
  supplierName: string;
  subtotal: number;
  taxAmount: number;
  totalAmount: number;
  paymentStatus: 'UNPAID' | 'PARTIAL' | 'PAID';
  notes: string | null;
  createdAt: string;
  createdBy: string;
}

export interface PurchaseDetail extends PurchaseSummary {
  items: PurchaseItemDto[];
}

export interface CreatePurchasePayload {
  supplierId: number;
  invoiceNo?: string;
  purchaseDate: string;
  taxAmount?: number;
  notes?: string;
  items: Array<{
    rawMaterialId: number;
    purchaseUnit: string;
    purchaseQty: number;
    conversionFactor?: number;
    unitPrice: number;
  }>;
}

export type RmAdjustmentType = 'ADD' | 'DEDUCT' | 'OPENING_BALANCE';
export type RmAdjustmentStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface RmAdjustment {
  id: number;
  rawMaterialId: number;
  rawMaterialCode: string;
  rawMaterialName: string;
  baseUnit: string;
  adjustmentType: RmAdjustmentType;
  quantity: number;
  unitCost: number | null;
  reason: string;
  status: RmAdjustmentStatus;
  approvedBy: string | null;
  approvedAt: string | null;
  rejectionReason: string | null;
  createdAt: string;
  createdBy: string;
}

export interface CreateAdjustmentPayload {
  rawMaterialId: number;
  adjustmentType: RmAdjustmentType;
  quantity: number;
  unitCost?: number;
  reason: string;
}

export interface UpsertRawMaterialPayload {
  code: string;
  name: string;
  baseUnit: string;
  defaultPurchaseUnit?: string;
  purchaseToBaseFactor: number;
  minStockLevel: number;
  active: boolean;
}

export interface UpsertSupplierPayload {
  name: string;
  contactPerson?: string;
  phone?: string;
  email?: string;
  address?: string;
  taxId?: string;
  active: boolean;
}

export const rawMaterialsApi = {
  list: async (params: { page: number; size: number; search?: string }): Promise<PagedResponse<RawMaterial>> => {
    const { data } = await apiClient.get<PagedResponse<RawMaterial>>('/raw-materials', { params });
    return data;
  },
  listAllActive: async (): Promise<RawMaterial[]> => {
    const { data } = await apiClient.get<RawMaterial[]>('/raw-materials/active');
    return data;
  },
  create: async (payload: UpsertRawMaterialPayload): Promise<RawMaterial> => {
    const { data } = await apiClient.post<RawMaterial>('/raw-materials', payload);
    return data;
  },
  update: async (id: number, payload: UpsertRawMaterialPayload): Promise<RawMaterial> => {
    const { data } = await apiClient.put<RawMaterial>(`/raw-materials/${id}`, payload);
    return data;
  },
  listSuppliers: async (params: { page: number; size: number; search?: string }): Promise<PagedResponse<Supplier>> => {
    const { data } = await apiClient.get<PagedResponse<Supplier>>('/suppliers', { params });
    return data;
  },
  listAllActiveSuppliers: async (): Promise<Supplier[]> => {
    const { data } = await apiClient.get<Supplier[]>('/suppliers/active');
    return data;
  },
  createSupplier: async (payload: UpsertSupplierPayload): Promise<Supplier> => {
    const { data } = await apiClient.post<Supplier>('/suppliers', payload);
    return data;
  },
  updateSupplier: async (id: number, payload: UpsertSupplierPayload): Promise<Supplier> => {
    const { data } = await apiClient.put<Supplier>(`/suppliers/${id}`, payload);
    return data;
  },

  // Phase 2: Stock, Purchases, Ledger, Adjustments
  getStockOverview: async (alertsOnly = false): Promise<StockOverview> => {
    const { data } = await apiClient.get<StockOverview>('/raw-materials/stock', { params: { alertsOnly } });
    return data;
  },
  getLedger: async (params: {
    page: number;
    size: number;
    rawMaterialId?: number;
    txnType?: RmTxnType;
  }): Promise<PagedResponse<RmLedgerEntry>> => {
    const { data } = await apiClient.get<PagedResponse<RmLedgerEntry>>('/raw-materials/stock/ledger', { params });
    return data;
  },
  listPurchases: async (params: {
    page: number;
    size: number;
    search?: string;
    supplierId?: number;
  }): Promise<PagedResponse<PurchaseSummary>> => {
    const { data } = await apiClient.get<PagedResponse<PurchaseSummary>>('/raw-materials/purchases', { params });
    return data;
  },
  getPurchaseDetail: async (id: number): Promise<PurchaseDetail> => {
    const { data } = await apiClient.get<PurchaseDetail>(`/raw-materials/purchases/${id}`);
    return data;
  },
  createPurchase: async (payload: CreatePurchasePayload): Promise<PurchaseDetail> => {
    const { data } = await apiClient.post<PurchaseDetail>('/raw-materials/purchases', payload);
    return data;
  },
  listAdjustments: async (params: {
    page: number;
    size: number;
    status?: RmAdjustmentStatus;
  }): Promise<PagedResponse<RmAdjustment>> => {
    const { data } = await apiClient.get<PagedResponse<RmAdjustment>>('/raw-materials/adjustments', { params });
    return data;
  },
  createAdjustment: async (payload: CreateAdjustmentPayload): Promise<RmAdjustment> => {
    const { data } = await apiClient.post<RmAdjustment>('/raw-materials/adjustments', payload);
    return data;
  },
  approveAdjustment: async (id: number): Promise<RmAdjustment> => {
    const { data } = await apiClient.post<RmAdjustment>(`/raw-materials/adjustments/${id}/approve`);
    return data;
  },
  rejectAdjustment: async (id: number, rejectionReason: string): Promise<RmAdjustment> => {
    const { data } = await apiClient.post<RmAdjustment>(`/raw-materials/adjustments/${id}/reject`, { rejectionReason });
    return data;
  },
};
