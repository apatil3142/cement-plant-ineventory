import { useQuery } from '@tanstack/react-query';
import { AlertTriangle, Coins, Factory, Package, ShoppingCart, TrendingUp } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { Card } from '@/components/ui/Card';
import { useAuth } from '@/features/auth/AuthContext';
import { productionApi } from '@/features/production/productionApi';
import { rawMaterialsApi } from '@/features/raw-materials/rawMaterialsApi';
import { reportsApi } from '@/features/reports/reportsApi';

export function DashboardPage() {
  const { user, selectedPlantId } = useAuth();

  const rmStockQuery = useQuery({
    queryKey: ['rm-stock', selectedPlantId, false],
    queryFn: () => rawMaterialsApi.getStockOverview(false),
  });

  const fgSummaryQuery = useQuery({
    queryKey: ['fg-summary', selectedPlantId],
    queryFn: () => productionApi.getFinishedGoodsSummary(),
  });

  const reportQuery = useQuery({
    queryKey: ['operational-report', selectedPlantId, 'last30d'],
    queryFn: () => reportsApi.getOperationalReport(),
  });

  const rm = rmStockQuery.data;
  const fg = fgSummaryQuery.data;
  const rpt = reportQuery.data;

  const kpis = [
    {
      label: 'Finished Goods Available',
      value: fg ? fg.totalAvailableQty.toLocaleString() : '—',
      sub: fg ? `Reserved: ${fg.totalReservedQty.toLocaleString()} • Damaged: ${fg.totalDamagedQty.toLocaleString()}` : 'Sellable yard stock',
      icon: Package,
    },
    {
      label: 'Blocks in Curing Yard',
      value: fg ? fg.totalCuringQty.toLocaleString() : '—',
      sub: fg ? `FG Valuation: ${Number(fg.totalValuation).toLocaleString(undefined, { minimumFractionDigits: 2 })}` : 'Awaiting release',
      icon: Factory,
    },
    {
      label: 'RM Stock Valuation',
      value: rm ? Number(rm.totalValuation).toLocaleString(undefined, { minimumFractionDigits: 2 }) : '—',
      sub: rm ? `${rm.totalMaterials} active raw materials` : 'MWAC valuation',
      icon: Coins,
    },
    {
      label: 'RM Low-Stock Alerts',
      value: rm ? String(rm.lowStockCount) : '—',
      sub: rm && rm.lowStockCount > 0 ? 'Reorder attention needed' : 'All materials above min level',
      icon: AlertTriangle,
    },
    {
      label: '30-Day Production (Good)',
      value: rpt ? rpt.totalGoodProduced.toLocaleString() : '—',
      sub: rpt ? `Wastage rate: ${rpt.avgWastagePercent}%` : 'Approved batches',
      icon: TrendingUp,
    },
    {
      label: '30-Day Sales Dispatched',
      value: rpt ? rpt.totalBlocksDispatched.toLocaleString() : '—',
      sub: rpt ? `Gross Profit: ${Number(rpt.estimatedGrossProfit).toLocaleString(undefined, { minimumFractionDigits: 2 })}` : 'Dispatched blocks',
      icon: ShoppingCart,
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Plant Stock &amp; Production Dashboard</h1>
        <p className="mt-1 text-sm text-slate-500">
          Welcome back, {user?.fullName}. Live operational overview for{' '}
          <span className="font-medium text-slate-700">{rm?.plantCode ?? user?.plantName}</span>.
        </p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {kpis.map((kpi) => {
          const Icon = kpi.icon;
          return (
            <Card key={kpi.label} className="p-5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold uppercase tracking-wide text-slate-500">{kpi.label}</span>
                <Icon className="h-4 w-4 text-brand-600" />
              </div>
              <div className="mt-3 text-2xl font-bold text-slate-900">{kpi.value}</div>
              <div className="mt-1 text-xs text-slate-500">{kpi.sub}</div>
            </Card>
          );
        })}
      </div>

      <Card className="p-6">
        <h2 className="mb-4 text-base font-semibold text-slate-900">30-Day Approved Production Trend (Good Blocks)</h2>
        {(rpt?.dailyProduction ?? []).length === 0 ? (
          <div className="flex h-52 items-center justify-center text-sm text-slate-400">
            Approve your first production batch to populate the daily production trend chart.
          </div>
        ) : (
          <div className="h-60">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={rpt?.dailyProduction ?? []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="productionDate" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="goodQty" name="Good Blocks" fill="#1d4ed8" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </Card>
    </div>
  );
}
