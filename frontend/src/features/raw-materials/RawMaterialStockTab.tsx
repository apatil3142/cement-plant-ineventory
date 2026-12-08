import { useQuery } from '@tanstack/react-query';
import { AlertTriangle, Coins, Layers } from 'lucide-react';
import { useState } from 'react';
import { Badge } from '@/components/ui/Badge';
import { Card } from '@/components/ui/Card';
import { useAuth } from '@/features/auth/AuthContext';
import { rawMaterialsApi } from './rawMaterialsApi';

export function RawMaterialStockTab() {
  const { selectedPlantId } = useAuth();
  const [alertsOnly, setAlertsOnly] = useState(false);

  const query = useQuery({
    queryKey: ['rm-stock', selectedPlantId, alertsOnly],
    queryFn: () => rawMaterialsApi.getStockOverview(alertsOnly),
  });

  const overview = query.data;

  return (
    <div className="space-y-5">
      <div className="grid gap-4 sm:grid-cols-3">
        <Card className="p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-500">
            <span>Active Raw Materials</span>
            <Layers className="h-4 w-4 text-brand-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-slate-900">{overview?.totalMaterials ?? '—'}</div>
        </Card>
        <Card className="p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-500">
            <span>Low-Stock Alerts</span>
            <AlertTriangle className={`h-4 w-4 ${(overview?.lowStockCount ?? 0) > 0 ? 'text-amber-600' : 'text-slate-400'}`} />
          </div>
          <div className={`mt-2 text-2xl font-bold ${(overview?.lowStockCount ?? 0) > 0 ? 'text-amber-600' : 'text-slate-900'}`}>
            {overview?.lowStockCount ?? '—'}
          </div>
        </Card>
        <Card className="p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-500">
            <span>Total RM Stock Valuation</span>
            <Coins className="h-4 w-4 text-emerald-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-slate-900">
            {overview ? Number(overview.totalValuation).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }) : '—'}
          </div>
        </Card>
      </div>

      <div className="flex items-center justify-between">
        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input type="checkbox" checked={alertsOnly} onChange={(e) => setAlertsOnly(e.target.checked)} />
          Show low-stock alerts only
        </label>
        <span className="text-xs text-slate-500">Valuation calculated via Moving Weighted Average Cost (MWAC)</span>
      </div>

      <Card className="overflow-hidden">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50">
              <tr>
                <th className="px-4 py-3 text-left text-xs font-semibold uppercase text-slate-500">Code</th>
                <th className="px-4 py-3 text-left text-xs font-semibold uppercase text-slate-500">Raw Material</th>
                <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-slate-500">Current Stock</th>
                <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-slate-500">Min Alert</th>
                <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-slate-500">MWAC / Base Unit</th>
                <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-slate-500">Stock Value</th>
                <th className="px-4 py-3 text-left text-xs font-semibold uppercase text-slate-500">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {query.isLoading ? (
                <tr>
                  <td colSpan={7} className="px-4 py-8 text-center text-slate-500">Loading stock levels...</td>
                </tr>
              ) : (overview?.items ?? []).length === 0 ? (
                <tr>
                  <td colSpan={7} className="px-4 py-8 text-center text-slate-500">
                    {alertsOnly ? 'No low-stock alerts right now.' : 'No raw materials configured yet. Add them in Materials Master.'}
                  </td>
                </tr>
              ) : (
                (overview?.items ?? []).map((item) => (
                  <tr key={item.rawMaterialId} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono text-xs font-semibold text-slate-900">{item.code}</td>
                    <td className="px-4 py-3 font-medium text-slate-900">{item.name}</td>
                    <td className="px-4 py-3 text-right font-semibold text-slate-900">
                      {Number(item.currentQty).toLocaleString(undefined, { maximumFractionDigits: 4 })} {item.baseUnit}
                    </td>
                    <td className="px-4 py-3 text-right text-slate-600">
                      {Number(item.minStockLevel).toLocaleString(undefined, { maximumFractionDigits: 2 })} {item.baseUnit}
                    </td>
                    <td className="px-4 py-3 text-right text-slate-700">{Number(item.weightedAvgCost).toFixed(4)}</td>
                    <td className="px-4 py-3 text-right font-medium text-slate-900">
                      {Number(item.stockValue).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                    </td>
                    <td className="px-4 py-3">
                      {item.lowStock ? (
                        <Badge tone="danger">LOW STOCK</Badge>
                      ) : Number(item.currentQty) === 0 ? (
                        <Badge tone="neutral">EMPTY</Badge>
                      ) : (
                        <Badge tone="success">HEALTHY</Badge>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
