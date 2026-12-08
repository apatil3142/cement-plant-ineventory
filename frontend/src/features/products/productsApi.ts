import { apiClient } from '@/lib/axios';
import type { PagedResponse } from '@/types/api';

export interface ProductCategory {
  id: number;
  name: string;
  description: string | null;
  active: boolean;
  updatedAt: string;
}

export interface Product {
  id: number;
  categoryId: number;
  categoryName: string;
  sku: string;
  name: string;
  dimensions: string | null;
  weightKg: number | null;
  unit: string;
  sellingPrice: number;
  curingDays: number;
  hsnCode: string | null;
  active: boolean;
  updatedAt: string;
}

export interface BomItem {
  id: number;
  rawMaterialId: number;
  rawMaterialCode: string;
  rawMaterialName: string;
  baseUnit: string;
  qtyPerUnit: number;
  notes: string | null;
}

export interface UpsertCategoryPayload {
  name: string;
  description?: string;
  active?: boolean;
}

export interface UpsertProductPayload {
  categoryId: number;
  sku: string;
  name: string;
  dimensions?: string;
  weightKg?: number | null;
  unit: string;
  sellingPrice: number;
  curingDays: number;
  hsnCode?: string;
  active?: boolean;
}

export const productsApi = {
  listCategories: async (activeOnly = false): Promise<ProductCategory[]> => {
    const { data } = await apiClient.get<ProductCategory[]>('/product-categories', { params: { activeOnly } });
    return data;
  },
  createCategory: async (payload: UpsertCategoryPayload): Promise<ProductCategory> => {
    const { data } = await apiClient.post<ProductCategory>('/product-categories', payload);
    return data;
  },
  updateCategory: async (id: number, payload: UpsertCategoryPayload): Promise<ProductCategory> => {
    const { data } = await apiClient.put<ProductCategory>(`/product-categories/${id}`, payload);
    return data;
  },
  listProducts: async (params: {
    page: number;
    size: number;
    search?: string;
    categoryId?: number;
  }): Promise<PagedResponse<Product>> => {
    const { data } = await apiClient.get<PagedResponse<Product>>('/products', { params });
    return data;
  },
  listAllActiveProducts: async (): Promise<Product[]> => {
    const { data } = await apiClient.get<Product[]>('/products/active');
    return data;
  },
  createProduct: async (payload: UpsertProductPayload): Promise<Product> => {
    const { data } = await apiClient.post<Product>('/products', payload);
    return data;
  },
  updateProduct: async (id: number, payload: UpsertProductPayload): Promise<Product> => {
    const { data } = await apiClient.put<Product>(`/products/${id}`, payload);
    return data;
  },
  getBom: async (productId: number): Promise<BomItem[]> => {
    const { data } = await apiClient.get<BomItem[]>(`/products/${productId}/bom`);
    return data;
  },
  replaceBom: async (
    productId: number,
    items: Array<{ rawMaterialId: number; qtyPerUnit: number; notes?: string }>,
  ): Promise<BomItem[]> => {
    const { data } = await apiClient.put<BomItem[]>(`/products/${productId}/bom`, { items });
    return data;
  },
};
