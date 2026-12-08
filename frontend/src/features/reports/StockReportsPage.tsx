import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { Card } from '@/components/ui/Card';
import { useAuth } from '@/features/auth/AuthContext';
import { reportsApi } from './reportsApi';

const daysAgoIso = (days: number) => {
  const d = new Date();
  d.setDate(d.getDate() - days);
  return d.toISOString().slice(0, 10);
};

export function StockReportsPage() {
  const { selectedPlantId } = useAuth();
  const [fromDate, setFromDate] = useState(() => daysAgoIso(29));
  const [toDate, setToDate] = useState(() => daysAgoIso(0));

  const query = useQuery({
    queryKey: ['operational-report', selectedPlantId, fromDate, toDate],
    queryFn: () => reportsApi.getOperationalReport({ fromDate, toDate }),
  });

  const data = query.data;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Operational Stock &amp; Production Reports</h1>
          <p className="text-sm text-slate-500">
            Production efficiency, wastage trends, raw material consumption variance, and product-wise dispatch margins.
          </p>
        </div>

        <div className="flex items-center gap-2 rounded-xl border border-slate-200 bg-white p-2 text-xs">
          <label className="font-medium text-slate-600">From</label>
          <input type="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} className="rounded border border-slate-300 px-2 py-1 text-sm" />
          <label className="font-medium text-slate-600">To</label>
          <input type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} className="rounded border border-slate-300 px-2 py-1 text-sm" />
        </div>
      </div>

      {/* KPI Strip */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Card className="p-4">
          <div className="text-xs font-semibold uppercase text-slate-500">Good Blocks Produced</div>
          <div className="mt-2 text-2xl font-bold text-slate-900">{data?.totalGoodProduced.toLocaleString() ?? '—'}</div>
          <div className="text-xs text-slate-500">
            Loss: {data?.totalLossUnits.toLocaleString() ?? 0} ({data?.avgWastagePercent ?? 0}% wastage)
          </div>
        </Card>
        <Card className="p-4">
          <div className="text-xs font-semibold uppercase text-slate-500">Blocks Dispatched</div>
          <div className="mt-2 text-2xl font-bold text-slate-900">{data?.totalBlocksDispatched.toLocaleString() ?? '—'}</div>
        </Card>
        <Card className="p-4">
          <div className="text-xs font-semibold uppercase text-slate-500">Sales Dispatch Revenue</div>
          <div className="mt-2 text-2xl font-bold text-slate-900">
            {data ? Number(data.totalSalesRevenue).toLocaleString(undefined, { minimumFractionDigits: 2 }) : '—'}
          </div>
          <div className="text-xs text-slate-500">COGS: {data ? Number(data.totalCogs).toLocaleString(undefined, { minimumFractionDigits: 2 }) : '0.00'}</div>
        </Card>
        <Card className="p-4">
          <div className="text-xs font-semibold uppercase text-slate-500">Estimated Gross Margin</div>
          <div className={`mt-2 text-2xl font-bold ${(data?.estimatedGrossProfit ?? 0) >= 0 ? 'text-emerald-700' : 'text-red-600'}`}>
            {data ? Number(data.estimatedGrossProfit).toLocaleString(undefined, { minimumFractionDigits: 2 }) : '—'}
          </div>
        </Card>
      </div>

      {/* Charts */}
      <div className="grid gap-5 lg:grid-cols-2">
        <Card className="p-5">
          <h2 className="mb-4 text-sm font-semibold text-slate-900">Daily Approved Production (Good vs Defective/Wastage)</h2>
          {(data?.dailyProduction ?? []).length === 0 ? (
            <div className="flex h-60 items-center justify-center text-sm text-slate-400">
              No approved production batches in this date range.
            </div>
          ) : (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data?.dailyProduction ?? []}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="productionDate" tick={{ fontSize: 11 }} />
                  <YAxis tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="goodQty" name="Good Blocks" fill="#1d4ed8" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="wastageQty" name="Wastage" fill="#ef4444" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="defectiveQty" name="Defective" fill="#f59e0b" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>

        <Card className="p-5">
          <h2 className="mb-4 text-sm font-semibold text-slate-900">Product-Wise Sales Revenue vs COGS</h2>
          {(data?.productSales ?? []).length === 0 ? (
            <div className="flex h-60 items-center justify-center text-sm text-slate-400">
              No sales dispatches recorded in this date range.
            </div>
          ) : (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data?.productSales ?? []}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="sku" tick={{ fontSize: 11 }} />
                  <YAxis tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="salesRevenue" name="Revenue" fill="#10b981" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="cogsAmount" name="COGS" fill="#64748b" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>
      </div>

      {/* Tables */}
      <div className="grid gap-5 lg:grid-cols-2">
        <Card className="overflow-hidden">
          <div className="border-b border-slate-200 px-5 py-3">
            <h2 className="text-sm font-semibold text-slate-900">Raw Material Consumption &amp; Variance Report</h2>
          </div>
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-xs">
              <thead className="bg-slate-50">
                <tr>
                  <th className="px-4 py-2.5 text-left font-semibold text-slate-500">Material</th>
                  <th className="px-4 py-2.5 text-right font-semibold text-slate-500">BOM Planned</th>
                  <th className="px-4 py-2.5 text-right font-semibold text-slate-500">Actual</th>
                  <th className="px-4 py-2.5 text-right font-semibold text-slate-500">Variance</th>
                  <th className="px-4 py-2.5 text-right font-semibold text-slate-500">Total Cost</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {(data?.rawMaterialConsumption ?? []).length === 0 ? (
                  <tr>
                    <td colSpan={5} className="px-4 py-6 text-center text-slate-400">No consumption data in period.</td>
                  </tr>
                ) : (
                  (data?.rawMaterialConsumption ?? []).map((r) => (
                    <tr key={r.rawMaterialId}>
                      <td className="px-4 py-2.5 font-medium text-slate-900">{r.code} — {r.name}</td>
                      <td className="px-4 py-2.5 text-right">{Number(r.plannedQty).toFixed(2)} {r.baseUnit}</td>
                      <td className="px-4 py-2.5 text-right font-semibold">{Number(r.actualQty).toFixed(2)} {r.baseUnit}</td>
                      <td className={`px-4 py-2.5 text-right font-medium ${Number(r.varianceQty) > 0 ? 'text-red-600' : 'text-emerald-700'}`}>
                        {Number(r.varianceQty) > 0 ? '+' : ''}{Number(r.varianceQty).toFixed(2)}
                      </td>
                      <td className="px-4 py-2.5 text-right font-semibold">{Number(r.totalCost).toFixed(2)}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </Card>

        <Card className="overflow-hidden">
          <div className="border-b border-slate-200 px-5 py-3">
            <h2 className="text-sm font-semibold text-slate-900">Product-Wise Sales &amp; Gross Margin Report</h2>
          </div>
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-xs">
              <thead className="bg-slate-50">
                <tr>
                  <th className="px-4 py-2.5 text-left font-semibold text-slate-500">Product</th>
                  <th className="px-4 py-2.5 text-right font-semibold text-slate-500">Dispatched</th>
                  <th className="px-4 py-2.5 text-right font-semibold text-slate-500">Revenue</th>
                  <th className="px-4 py-2.5 text-right font-semibold text-slate-500">COGS</th>
                  <th className="px-4 py-2.5 text-right font-semibold text-slate-500">Gross Profit</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {(data?.productSales ?? []).length === 0 ? (
                  <tr>
                    <td colSpan={5} className="px-4 py-6 text-center text-slate-400">No sales dispatches in period.</td>
                  </tr>
                ) : (
                  (data?.productSales ?? []).map((p) => (
                    <tr key={p.productId}>
                      <td className="px-4 py-2.5 font-medium text-slate-900">{p.sku} — {p.name}</td>
                      <td className="px-4 py-2.5 text-right">{p.dispatchedQty.toLocaleString()} {p.unit}</td>
                      <td className="px-4 py-2.5 text-right">{Number(p.salesRevenue).toFixed(2)}</td>
                      <td className="px-4 py-2.5 text-right text-slate-600">{Number(p.cogsAmount).toFixed(2)}</td>
                      <td className={`px-4 py-2.5 text-right font-semibold ${Number(p.grossProfit) >= 0 ? 'text-emerald-700' : 'text-red-600'}`}>
                        {Number(p.grossProfit).toFixed(2)}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </Card>
      </div>
    </div>
  );
}
