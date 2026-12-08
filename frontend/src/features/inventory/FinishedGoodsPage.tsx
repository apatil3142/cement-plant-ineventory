import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowRight, Check, Coins, Factory, Package, Plus, ShieldAlert, X } from 'lucide-react';
import { useState } from 'react';
import { PermissionGate } from '@/components/auth/ProtectedRoute';
import { ServerDataTable, type ColumnDef } from '@/components/data-table/ServerDataTable';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { useAuth } from '@/features/auth/AuthContext';
import { productsApi } from '@/features/products/productsApi';
import { extractErrorMessage } from '@/lib/axios';
import { PERMISSIONS } from '@/lib/permissions';
import {
  inventoryApi,
  type FgAdjustment,
  type FgAdjustmentStatus,
  type FgAdjustmentType,
  type FgLedgerEntry,
  type FgStockItem,
  type FgTxnType,
} from './inventoryApi';

type TabKey = 'stock' | 'ledger' | 'adjustments';

export function FinishedGoodsPage() {
  const { selectedPlantId } = useAuth();
  const queryClient = useQueryClient();
  const [tab, setTab] = useState<TabKey>('stock');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Curing release inline panel
  const [releaseItem, setReleaseItem] = useState<FgStockItem | null>(null);
  const [releaseQty, setReleaseQty] = useState('');
  const [releaseRemarks, setReleaseRemarks] = useState('');

  // Ledger filters
  const [ledgerPage, setLedgerPage] = useState(0);
  const [ledgerProductId, setLedgerProductId] = useState('');
  const [ledgerTxnType, setLedgerTxnType] = useState('');

  // Adjustments state
  const [adjPage, setAdjPage] = useState(0);
  const [adjStatus, setAdjStatus] = useState('');
  const [showAdjForm, setShowAdjForm] = useState(false);
  const [adjProductId, setAdjProductId] = useState('');
  const [adjType, setAdjType] = useState<FgAdjustmentType>('OPENING_BALANCE');
  const [adjQty, setAdjQty] = useState('');
  const [adjCost, setAdjCost] = useState('');
  const [adjReason, setAdjReason] = useState('');

  const categoriesQuery = useQuery({
    queryKey: ['product-categories'],
    queryFn: () => productsApi.listCategories(false),
  });

  const activeProductsQuery = useQuery({
    queryKey: ['products', 'active'],
    queryFn: () => productsApi.listAllActiveProducts(),
  });

  const stockQuery = useQuery({
    queryKey: ['fg-stock', selectedPlantId, categoryFilter],
    queryFn: () => inventoryApi.getOverview(categoryFilter ? Number(categoryFilter) : undefined),
    enabled: tab === 'stock',
  });

  const ledgerQuery = useQuery({
    queryKey: ['fg-ledger', selectedPlantId, ledgerPage, ledgerProductId, ledgerTxnType],
    queryFn: () =>
      inventoryApi.getLedger({
        page: ledgerPage,
        size: 20,
        productId: ledgerProductId ? Number(ledgerProductId) : undefined,
        txnType: (ledgerTxnType || undefined) as FgTxnType | undefined,
      }),
    enabled: tab === 'ledger',
  });

  const adjQuery = useQuery({
    queryKey: ['fg-adjustments', selectedPlantId, adjPage, adjStatus],
    queryFn: () =>
      inventoryApi.listAdjustments({
        page: adjPage,
        size: 15,
        status: (adjStatus || undefined) as FgAdjustmentStatus | undefined,
      }),
    enabled: tab === 'adjustments',
  });

  const invalidateFg = () => {
    queryClient.invalidateQueries({ queryKey: ['fg-stock'] });
    queryClient.invalidateQueries({ queryKey: ['fg-summary'] });
    queryClient.invalidateQueries({ queryKey: ['fg-ledger'] });
    queryClient.invalidateQueries({ queryKey: ['fg-adjustments'] });
  };

  const releaseMutation = useMutation({
    mutationFn: () =>
      inventoryApi.releaseCuring({
        productId: releaseItem!.productId,
        quantity: Number(releaseQty),
        remarks: releaseRemarks || undefined,
      }),
    onSuccess: () => {
      invalidateFg();
      setReleaseItem(null);
      setReleaseQty('');
      setReleaseRemarks('');
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to release curing stock')),
  });

  const createAdjMutation = useMutation({
    mutationFn: () =>
      inventoryApi.createAdjustment({
        productId: Number(adjProductId),
        adjustmentType: adjType,
        quantity: Number(adjQty),
        unitCost: adjType === 'OPENING_BALANCE' || adjType === 'ADD' ? Number(adjCost) : undefined,
        reason: adjReason,
      }),
    onSuccess: () => {
      invalidateFg();
      setShowAdjForm(false);
      setAdjProductId('');
      setAdjQty('');
      setAdjCost('');
      setAdjReason('');
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to submit adjustment')),
  });

  const approveAdjMutation = useMutation({
    mutationFn: (id: number) => inventoryApi.approveAdjustment(id),
    onSuccess: () => {
      invalidateFg();
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Approval failed')),
  });

  const rejectAdjMutation = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) => inventoryApi.rejectAdjustment(id, reason),
    onSuccess: () => {
      invalidateFg();
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Rejection failed')),
  });

  const ledgerColumns: ColumnDef<FgLedgerEntry>[] = [
    { key: 'time', header: 'Timestamp', render: (e) => new Date(e.createdAt).toLocaleString() },
    { key: 'prod', header: 'Product', render: (e) => <span className="font-medium text-slate-900">{e.productSku} — {e.productName}</span> },
    { key: 'type', header: 'Movement', render: (e) => <Badge tone={e.qtyChange < 0 ? 'danger' : e.qtyChange > 0 ? 'success' : 'info'}>{e.txnType}</Badge> },
    {
      key: 'qty',
      header: 'Net Change',
      render: (e) => (
        <span className={`font-semibold ${e.qtyChange > 0 ? 'text-emerald-700' : e.qtyChange < 0 ? 'text-red-600' : 'text-slate-600'}`}>
          {e.qtyChange > 0 ? `+${e.qtyChange}` : e.qtyChange} {e.unit}
        </span>
      ),
    },
    { key: 'bal', header: 'Total Good After', render: (e) => `${e.balanceAfter} ${e.unit}` },
    { key: 'cost', header: 'Unit Cost', render: (e) => Number(e.unitCost).toFixed(4) },
    { key: 'rem', header: 'Remarks', render: (e) => e.remarks ?? `${e.refType} #${e.refId ?? ''}` },
    { key: 'by', header: 'By', render: (e) => e.createdBy },
  ];

  const adjColumns: ColumnDef<FgAdjustment>[] = [
    { key: 'prod', header: 'Product', render: (a) => <span className="font-medium text-slate-900">{a.productSku} — {a.productName}</span> },
    { key: 'type', header: 'Type', render: (a) => <Badge tone={a.adjustmentType === 'DAMAGE_WRITE_OFF' || a.adjustmentType === 'DEDUCT' ? 'danger' : 'info'}>{a.adjustmentType}</Badge> },
    { key: 'qty', header: 'Quantity', render: (a) => `${a.quantity} ${a.unit}` },
    { key: 'cost', header: 'Unit Cost', render: (a) => (a.unitCost != null ? Number(a.unitCost).toFixed(4) : 'Current Avg') },
    { key: 'reason', header: 'Reason', render: (a) => a.reason },
    { key: 'status', header: 'Status', render: (a) => <Badge tone={a.status === 'APPROVED' ? 'success' : a.status === 'REJECTED' ? 'danger' : 'warning'}>{a.status}</Badge> },
    {
      key: 'act',
      header: 'Approval',
      render: (a) =>
        a.status === 'PENDING' ? (
          <PermissionGate permission={PERMISSIONS.INVENTORY_ADJUST_APPROVE} fallback={<span className="text-xs text-slate-400">Awaiting Manager</span>}>
            <div className="flex items-center gap-1.5">
              <Button size="sm" onClick={() => approveAdjMutation.mutate(a.id)}>
                <Check className="h-3.5 w-3.5" /> Approve
              </Button>
              <Button
                variant="danger"
                size="sm"
                onClick={() => {
                  const r = window.prompt('Enter rejection reason:');
                  if (r && r.trim()) rejectAdjMutation.mutate({ id: a.id, reason: r.trim() });
                }}
              >
                <X className="h-3.5 w-3.5" /> Reject
              </Button>
            </div>
          </PermissionGate>
        ) : (
          <span className="text-xs text-slate-500">{a.approvedBy ? `By ${a.approvedBy}` : '—'}</span>
        ),
    },
  ];

  const overview = stockQuery.data;

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Finished Goods Inventory &amp; Curing Yard</h1>
        <p className="text-sm text-slate-500">
          Track curing, available, reserved, and damaged cement blocks with immutable movement history.
        </p>
      </div>

      <div className="flex flex-wrap gap-1 rounded-xl border border-slate-200 bg-white p-1.5">
        {(
          [
            { key: 'stock', label: 'Stock & Curing Yard' },
            { key: 'ledger', label: 'Stock Movement Ledger' },
            { key: 'adjustments', label: 'Adjustments & Damage' },
          ] as Array<{ key: TabKey; label: string }>
        ).map((t) => (
          <button
            key={t.key}
            type="button"
            onClick={() => {
              setTab(t.key);
              setErrorMsg(null);
            }}
            className={`rounded-lg px-3.5 py-2 text-xs font-semibold ${
              tab === t.key ? 'bg-brand-600 text-white' : 'text-slate-600 hover:bg-slate-100'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {errorMsg && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">{errorMsg}</div>
      )}

      {tab === 'stock' && (
        <div className="space-y-5">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <Card className="p-4">
              <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-500">
                <span>Available (Sellable)</span>
                <Package className="h-4 w-4 text-emerald-600" />
              </div>
              <div className="mt-2 text-2xl font-bold text-slate-900">{overview?.totalAvailableQty.toLocaleString() ?? '—'}</div>
              <div className="text-xs text-slate-500">Reserved for Orders: {overview?.totalReservedQty.toLocaleString() ?? 0}</div>
            </Card>
            <Card className="p-4">
              <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-500">
                <span>In Curing Yard</span>
                <Factory className="h-4 w-4 text-amber-600" />
              </div>
              <div className="mt-2 text-2xl font-bold text-amber-700">{overview?.totalCuringQty.toLocaleString() ?? '—'}</div>
              <div className="text-xs text-slate-500">Awaiting curing release</div>
            </Card>
            <Card className="p-4">
              <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-500">
                <span>Damaged Yard Stock</span>
                <ShieldAlert className="h-4 w-4 text-red-600" />
              </div>
              <div className="mt-2 text-2xl font-bold text-red-600">{overview?.totalDamagedQty.toLocaleString() ?? '—'}</div>
            </Card>
            <Card className="p-4">
              <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-500">
                <span>FG Stock Valuation</span>
                <Coins className="h-4 w-4 text-brand-600" />
              </div>
              <div className="mt-2 text-2xl font-bold text-slate-900">
                {overview ? Number(overview.totalValuation).toLocaleString(undefined, { minimumFractionDigits: 2 }) : '—'}
              </div>
            </Card>
          </div>

          {releaseItem && (
            <Card className="border-amber-300 bg-amber-50/40 p-5">
              <div className="mb-3 flex items-center justify-between">
                <h2 className="text-sm font-semibold text-slate-900">
                  Release Cured Blocks to Sellable Stock — {releaseItem.sku} ({releaseItem.productName})
                </h2>
                <Button variant="ghost" size="sm" onClick={() => setReleaseItem(null)}>
                  <X className="h-4 w-4" />
                </Button>
              </div>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  releaseMutation.mutate();
                }}
                className="flex flex-wrap items-end gap-3"
              >
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">
                    Quantity to Release (Max {releaseItem.curingQty}) *
                  </label>
                  <input
                    required
                    type="number"
                    min="1"
                    max={releaseItem.curingQty}
                    value={releaseQty}
                    onChange={(e) => setReleaseQty(e.target.value)}
                    className="w-44 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                  />
                </div>
                <div className="flex-1 min-w-[220px]">
                  <label className="mb-1 block text-xs font-medium text-slate-700">Remarks (Optional)</label>
                  <input
                    value={releaseRemarks}
                    onChange={(e) => setReleaseRemarks(e.target.value)}
                    placeholder="7-day curing complete & QC passed"
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                  />
                </div>
                <Button type="submit" disabled={releaseMutation.isPending}>
                  <ArrowRight className="h-4 w-4" /> Release to Available
                </Button>
              </form>
            </Card>
          )}

          <div className="flex items-center justify-between">
            <select
              value={categoryFilter}
              onChange={(e) => setCategoryFilter(e.target.value)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">All Categories</option>
              {(categoriesQuery.data ?? []).map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          </div>

          <Card className="overflow-hidden">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-sm">
                <thead className="bg-slate-50">
                  <tr>
                    <th className="px-4 py-3 text-left text-xs font-semibold uppercase text-slate-500">Product</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold uppercase text-slate-500">Category</th>
                    <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-amber-700">Curing</th>
                    <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-emerald-700">Available</th>
                    <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-blue-700">Reserved</th>
                    <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-red-600">Damaged</th>
                    <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-slate-500">Avg Cost</th>
                    <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-slate-500">Value</th>
                    <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-slate-500">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {(overview?.items ?? []).length === 0 ? (
                    <tr>
                      <td colSpan={9} className="px-4 py-8 text-center text-slate-500">No finished goods products configured yet.</td>
                    </tr>
                  ) : (
                    (overview?.items ?? []).map((it) => (
                      <tr key={it.productId} className="hover:bg-slate-50/70">
                        <td className="px-4 py-3">
                          <div className="font-medium text-slate-900">{it.productName}</div>
                          <div className="font-mono text-xs text-slate-500">{it.sku}</div>
                        </td>
                        <td className="px-4 py-3 text-slate-600">{it.categoryName}</td>
                        <td className="px-4 py-3 text-right font-semibold text-amber-700">{it.curingQty.toLocaleString()}</td>
                        <td className="px-4 py-3 text-right font-bold text-emerald-700">{it.availableQty.toLocaleString()}</td>
                        <td className="px-4 py-3 text-right font-semibold text-blue-700">{it.reservedQty.toLocaleString()}</td>
                        <td className="px-4 py-3 text-right text-red-600">{it.damagedQty.toLocaleString()}</td>
                        <td className="px-4 py-3 text-right text-slate-700">{Number(it.avgUnitCost).toFixed(2)}</td>
                        <td className="px-4 py-3 text-right font-semibold text-slate-900">
                          {Number(it.stockValue).toLocaleString(undefined, { minimumFractionDigits: 2 })}
                        </td>
                        <td className="px-4 py-3 text-right">
                          {it.curingQty > 0 && (
                            <PermissionGate permission={PERMISSIONS.INVENTORY_CURING_RELEASE}>
                              <Button
                                size="sm"
                                variant="secondary"
                                onClick={() => {
                                  setReleaseItem(it);
                                  setReleaseQty(String(it.curingQty));
                                }}
                              >
                                Release Cured
                              </Button>
                            </PermissionGate>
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
      )}

      {tab === 'ledger' && (
        <div className="space-y-4">
          <div className="flex flex-wrap gap-3">
            <select
              value={ledgerProductId}
              onChange={(e) => {
                setLedgerProductId(e.target.value);
                setLedgerPage(0);
              }}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">All Products</option>
              {(activeProductsQuery.data ?? []).map((p) => (
                <option key={p.id} value={p.id}>{p.sku} — {p.name}</option>
              ))}
            </select>
            <select
              value={ledgerTxnType}
              onChange={(e) => {
                setLedgerTxnType(e.target.value);
                setLedgerPage(0);
              }}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">All Movement Types</option>
              <option value="PRODUCTION_IN">PRODUCTION_IN</option>
              <option value="PRODUCTION_TO_CURING">PRODUCTION_TO_CURING</option>
              <option value="CURING_RELEASE">CURING_RELEASE</option>
              <option value="SALES_RESERVATION">SALES_RESERVATION</option>
              <option value="SALES_UNRESERVATION">SALES_UNRESERVATION</option>
              <option value="SALE_OUT">SALE_OUT</option>
              <option value="DAMAGE_OUT">DAMAGE_OUT</option>
              <option value="OPENING_BALANCE">OPENING_BALANCE</option>
              <option value="ADJUSTMENT_IN">ADJUSTMENT_IN</option>
              <option value="ADJUSTMENT_OUT">ADJUSTMENT_OUT</option>
            </select>
          </div>
          <ServerDataTable
            data={ledgerQuery.data}
            columns={ledgerColumns}
            rowKey={(e) => e.id}
            isLoading={ledgerQuery.isLoading}
            emptyMessage="No finished goods movements yet."
            onPageChange={setLedgerPage}
          />
        </div>
      )}

      {tab === 'adjustments' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <select
              value={adjStatus}
              onChange={(e) => {
                setAdjStatus(e.target.value);
                setAdjPage(0);
              }}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">All Statuses</option>
              <option value="PENDING">PENDING</option>
              <option value="APPROVED">APPROVED</option>
              <option value="REJECTED">REJECTED</option>
            </select>
            <Button onClick={() => setShowAdjForm((p) => !p)}>
              <Plus className="h-4 w-4" /> {showAdjForm ? 'Close' : 'Request FG Adjustment / Opening Stock / Damage'}
            </Button>
          </div>

          {showAdjForm && (
            <Card className="p-5">
              <h2 className="mb-3 text-sm font-semibold text-slate-900">Submit Finished Goods Adjustment (Manager Approval Required)</h2>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  createAdjMutation.mutate();
                }}
                className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
              >
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Product *</label>
                  <select required value={adjProductId} onChange={(e) => setAdjProductId(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                    <option value="">Select Product</option>
                    {(activeProductsQuery.data ?? []).map((p) => (
                      <option key={p.id} value={p.id}>{p.sku} — {p.name}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Type *</label>
                  <select value={adjType} onChange={(e) => setAdjType(e.target.value as FgAdjustmentType)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                    <option value="OPENING_BALANCE">OPENING_BALANCE (Initial Yard Blocks)</option>
                    <option value="ADD">ADD (Count Surplus)</option>
                    <option value="DEDUCT">DEDUCT (Count Shortage)</option>
                    <option value="DAMAGE_WRITE_OFF">DAMAGE_WRITE_OFF (Broken Blocks)</option>
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Quantity (Blocks) *</label>
                  <input required type="number" min="1" value={adjQty} onChange={(e) => setAdjQty(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                {(adjType === 'OPENING_BALANCE' || adjType === 'ADD') && (
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Unit Cost *</label>
                    <input required type="number" step="0.01" min="0" value={adjCost} onChange={(e) => setAdjCost(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  </div>
                )}
                <div className="sm:col-span-2">
                  <label className="mb-1 block text-xs font-medium text-slate-700">Mandatory Reason *</label>
                  <input required value={adjReason} onChange={(e) => setAdjReason(e.target.value)} placeholder="Initial yard stock / loading breakage" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div className="flex justify-end gap-2 sm:col-span-2 lg:col-span-3">
                  <Button variant="secondary" onClick={() => setShowAdjForm(false)}>Cancel</Button>
                  <Button type="submit" disabled={createAdjMutation.isPending}>Submit for Approval</Button>
                </div>
              </form>
            </Card>
          )}

          <ServerDataTable
            data={adjQuery.data}
            columns={adjColumns}
            rowKey={(a) => a.id}
            isLoading={adjQuery.isLoading}
            emptyMessage="No finished goods adjustments requested."
            onPageChange={setAdjPage}
          />
        </div>
      )}
    </div>
  );
}
