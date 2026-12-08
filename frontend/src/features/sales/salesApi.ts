import { apiClient } from '@/lib/axios';
import type { PagedResponse } from '@/types/api';

export type OrderMode = 'RESERVE_DISPATCH' | 'DIRECT_SALE';
export type SalesOrderStatus = 'CONFIRMED' | 'PARTIALLY_DISPATCHED' | 'DISPATCHED' | 'CANCELLED';

export interface SalesOrderSummary {
  id: number;
  orderNo: string;
  orderDate: string;
  customerId: number;
  customerName: string;
  orderMode: OrderMode;
  totalOrderedQty: number;
  totalDispatchedQty: number;
  subtotal: number;
  discountAmount: number;
  freightAmount: number;
  grandTotal: number;
  status: SalesOrderStatus;
  createdAt: string;
  createdBy: string;
}

export interface SalesOrderItem {
  id: number;
  productId: number;
  productSku: string;
  productName: string;
  unit: string;
  orderedQty: number;
  dispatchedQty: number;
  remainingQty: number;
  unitPrice: number;
  unitCogsSnapshot: number;
  lineTotal: number;
}

export interface SalesDispatch {
  id: number;
  dispatchNo: string;
  dispatchDate: string;
  vehicleNo: string | null;
  driverName: string | null;
  notes: string | null;
  createdAt: string;
  createdBy: string;
  items: Array<{
    id: number;
    productId: number;
    productSku: string;
    productName: string;
    dispatchedQty: number;
    unitCogsSnapshot: number;
  }>;
}

export interface SalesOrderDetail {
  order: SalesOrderSummary;
  notes: string | null;
  items: SalesOrderItem[];
  dispatches: SalesDispatch[];
}

export const salesApi = {
  listOrders: async (params: {
    page: number;
    size: number;
    status?: SalesOrderStatus;
    search?: string;
  }): Promise<PagedResponse<SalesOrderSummary>> => {
    const { data } = await apiClient.get<PagedResponse<SalesOrderSummary>>('/sales/orders', { params });
    return data;
  },
  getDetail: async (id: number): Promise<SalesOrderDetail> => {
    const { data } = await apiClient.get<SalesOrderDetail>(`/sales/orders/${id}`);
    return data;
  },
  createOrder: async (payload: {
    customerId: number;
    orderDate: string;
    orderMode: OrderMode;
    discountAmount?: number;
    freightAmount?: number;
    vehicleNo?: string;
    driverName?: string;
    notes?: string;
    items: Array<{ productId: number; orderedQty: number; unitPrice?: number }>;
  }): Promise<SalesOrderDetail> => {
    const { data } = await apiClient.post<SalesOrderDetail>('/sales/orders', payload);
    return data;
  },
  recordDispatch: async (
    orderId: number,
    payload: {
      dispatchDate: string;
      vehicleNo?: string;
      driverName?: string;
      notes?: string;
      items: Array<{ salesOrderItemId: number; dispatchQty: number }>;
    },
  ): Promise<SalesOrderDetail> => {
    const { data } = await apiClient.post<SalesOrderDetail>(`/sales/orders/${orderId}/dispatch`, payload);
    return data;
  },
  cancelOrder: async (orderId: number): Promise<SalesOrderDetail> => {
    const { data } = await apiClient.post<SalesOrderDetail>(`/sales/orders/${orderId}/cancel`);
    return data;
  },
};
