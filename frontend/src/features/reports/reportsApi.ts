import { apiClient } from '@/lib/axios';

export interface DailyProductionRow {
  productionDate: string;
  goodQty: number;
  defectiveQty: number;
  wastageQty: number;
  efficiencyPercent: number;
  totalProductionCost: number;
}

export interface RawMaterialConsumptionRow {
  rawMaterialId: number;
  code: string;
  name: string;
  baseUnit: string;
  plannedQty: number;
  actualQty: number;
  varianceQty: number;
  totalCost: number;
}

export interface ProductSalesRow {
  productId: number;
  sku: string;
  name: string;
  unit: string;
  dispatchedQty: number;
  salesRevenue: number;
  cogsAmount: number;
  grossProfit: number;
}

export interface OperationalReportSummary {
  plantId: number;
  plantCode: string;
  fromDate: string;
  toDate: string;
  totalGoodProduced: number;
  totalLossUnits: number;
  avgWastagePercent: number;
  totalBlocksDispatched: number;
  totalSalesRevenue: number;
  totalCogs: number;
  estimatedGrossProfit: number;
  dailyProduction: DailyProductionRow[];
  rawMaterialConsumption: RawMaterialConsumptionRow[];
  productSales: ProductSalesRow[];
}

export const reportsApi = {
  getOperationalReport: async (params?: { fromDate?: string; toDate?: string }): Promise<OperationalReportSummary> => {
    const { data } = await apiClient.get<OperationalReportSummary>('/reports/operational', { params });
    return data;
  },
};
