import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, ClipboardCheck, Factory, Plus, RotateCcw, Search, Trash2, X } from 'lucide-react';
import { useEffect, useState } from 'react';
import { PermissionGate } from '@/components/auth/ProtectedRoute';
import { ServerDataTable, type ColumnDef } from '@/components/data-table/ServerDataTable';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { useAuth } from '@/features/auth/AuthContext';
import { moldsApi } from '@/features/molds/moldsApi';
import { productsApi } from '@/features/products/productsApi';
import { rawMaterialsApi } from '@/features/raw-materials/rawMaterialsApi';
import { extractErrorMessage } from '@/lib/axios';
import { PERMISSIONS } from '@/lib/permissions';
import {
  productionApi,
  type ProductionOrderSummary,
  type ProductionShift,
  type ProductionStatus,
} from './productionApi';

const STATUS_TONE: Record<ProductionStatus, 'info' | 'warning' | 'success' | 'danger'> = {
  IN_PROGRESS: 'info',
  PENDING_APPROVAL: 'warning',
  APPROVED: 'success',
  CANCELLED: 'danger',
};

const todayIso = () => new Date().toISOString().slice(0, 10);

export function ProductionPage() {
  const { selectedPlantId } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [selectedOrderId, setSelectedOrderId] = useState<number | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Create order form
  const [productId, setProductId] = useState('');
  const [moldId, setMoldId] = useState('');
  const [plannedQty, setPlannedQty] = useState('500');
  const [productionDate, setProductionDate] = useState(todayIso());
  const [shift, setShift] = useState<ProductionShift>('MORNING');
  const [notes, setNotes] = useState('');

  // Consumption draft rows
  const [consRows, setConsRows] = useState<Array<{ rawMaterialId: string; plannedQty: string; actualQty: string }>>([]);

  // Output submission form
  const [goodQty, setGoodQty] = useState('');
  const [defectiveQty, setDefectiveQty] = useState('0');
  const [wastageQty, setWastageQty] = useState('0');
  const [overheadCost, setOverheadCost] = useState('0');

  const ordersQuery = useQuery({
    queryKey: ['production-orders', selectedPlantId, page, statusFilter, search],
    queryFn: () =>
      productionApi.listOrders({
        page,
        size: 15,
        status: (statusFilter || undefined) as ProductionStatus | undefined,
        search: search || undefined,
      }),
  });

  const detailQuery = useQuery({
    queryKey: ['production-order-detail', selectedOrderId],
    queryFn: () => productionApi.getDetail(selectedOrderId!),
    enabled: selectedOrderId != null,
  });

  const productsQuery = useQuery({
    queryKey: ['products', 'active'],
    queryFn: () => productsApi.listAllActiveProducts(),
    enabled: showCreate,
  });

  const moldsQuery = useQuery({
    queryKey: ['molds', 'active', selectedPlantId],
    queryFn: () => moldsApi.listActive(),
    enabled: showCreate,
  });

  const materialsQuery = useQuery({
    queryKey: ['raw-materials', 'active'],
    queryFn: () => rawMaterialsApi.listAllActive(),
    enabled: selectedOrderId != null,
  });

  // Pre-fill consumption rows from BOM & output qty when opening an order
  useEffect(() => {
    const detail = detailQuery.data;
    if (!detail) return;
    if (detail.order.status === 'IN_PROGRESS') {
      if (detail.bomRequirements.length > 0 && detail.consumptions.length === 0) {
        setConsRows(
          detail.bomRequirements.map((b) => ({
            rawMaterialId: String(b.rawMaterialId),
            plannedQty: String(b.plannedQty),
            actualQty: String(b.plannedQty),
          })),
        );
      } else {
        setConsRows([]);
      }
      setGoodQty(String(detail.order.goodQty || detail.order.plannedQty));
      setDefectiveQty(String(detail.order.defectiveQty || 0));
      setWastageQty(String(detail.order.wastageQty || 0));
      setOverheadCost(String(detail.order.overheadCost || 0));
    }
  }, [detailQuery.data]);

  const invalidateAll = () => {
    queryClient.invalidateQueries({ queryKey: ['production-orders'] });
    queryClient.invalidateQueries({ queryKey: ['production-order-detail'] });
    queryClient.invalidateQueries({ queryKey: ['rm-stock'] });
    queryClient.invalidateQueries({ queryKey: ['rm-ledger'] });
    queryClient.invalidateQueries({ queryKey: ['fg-summary'] });
    queryClient.invalidateQueries({ queryKey: ['molds'] });
  };

  const createMutation = useMutation({
    mutationFn: () =>
      productionApi.createOrder({
        productId: Number(productId),
        moldId: Number(moldId),
        plannedQty: Number(plannedQty),
        productionDate,
        shift,
        notes: notes || undefined,
      }),
    onSuccess: (created) => {
      invalidateAll();
      setShowCreate(false);
      setSelectedOrderId(created.order.id);
      setProductId('');
      setMoldId('');
      setNotes('');
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to create production order')),
  });

  const consumptionMutation = useMutation({
    mutationFn: () =>
      productionApi.recordConsumption(
        selectedOrderId!,
        consRows
          .filter((r) => r.rawMaterialId && Number(r.actualQty) > 0)
          .map((r) => ({
            rawMaterialId: Number(r.rawMaterialId),
            plannedQty: r.plannedQty ? Number(r.plannedQty) : undefined,
            actualQty: Number(r.actualQty),
          })),
      ),
    onSuccess: () => {
      invalidateAll();
      setConsRows([]);
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to record material consumption')),
  });

  const submitOutputMutation = useMutation({
    mutationFn: () =>
      productionApi.submitOutput(selectedOrderId!, {
        goodQty: Number(goodQty || 0),
        defectiveQty: Number(defectiveQty || 0),
        wastageQty: Number(wastageQty || 0),
        overheadCost: Number(overheadCost || 0),
      }),
    onSuccess: () => {
      invalidateAll();
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to submit output')),
  });

  const approveMutation = useMutation({
    mutationFn: (id: number) => productionApi.approveOrder(id),
    onSuccess: () => {
      invalidateAll();
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Approval failed')),
  });

  const rejectMutation = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) => productionApi.rejectOrder(id, reason),
    onSuccess: () => {
      invalidateAll();
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to return batch')),
  });

  const compatibleMolds = (moldsQuery.data ?? []).filter((m) => {
    if (m.status === 'MAINTENANCE' || m.status === 'RETIRED') return false;
    if (!productId || m.compatibleProducts.length === 0) return true;
    return m.compatibleProducts.some((p) => String(p.id) === productId);
  });

  const columns: ColumnDef<ProductionOrderSummary>[] = [
    { key: 'no', header: 'Order / Batch', render: (o) => <span className="font-mono text-xs font-semibold text-slate-900">{o.orderNo}</span> },
    { key: 'date', header: 'Date / Shift', render: (o) => `${o.productionDate} (${o.shift})` },
    { key: 'prod', header: 'Product', render: (o) => <span className="font-medium text-slate-900">{o.productSku} — {o.productName}</span> },
    { key: 'mold', header: 'Mold', render: (o) => o.moldCode },
    {
      key: 'qty',
      header: 'Plan / Good / Loss',
      render: (o) => (
        <span className="text-xs">
          Plan <strong>{o.plannedQty}</strong> • Good <strong className="text-emerald-700">{o.goodQty}</strong>
          {o.defectiveQty + o.wastageQty > 0 && (
            <> • Loss <strong className="text-red-600">{o.defectiveQty + o.wastageQty}</strong> ({o.wastagePercent}%)</>
          )}
        </span>
      ),
    },
    { key: 'cost', header: 'Unit Cost', render: (o) => (Number(o.unitCost) > 0 ? Number(o.unitCost).toFixed(2) : '—') },
    { key: 'status', header: 'Status', render: (o) => <Badge tone={STATUS_TONE[o.status]}>{o.status}</Badge> },
    {
      key: 'act',
      header: 'Manage',
      render: (o) => (
        <Button variant="secondary" size="sm" onClick={() => setSelectedOrderId(o.id)}>
          <ClipboardCheck className="h-3.5 w-3.5" /> Open
        </Button>
      ),
    },
  ];

  const detail = detailQuery.data;

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Production Management</h1>
          <p className="text-sm text-slate-500">
            Two-step plant workflow: Log raw material consumption &amp; output → Manager approval credits Finished Goods stock &amp; mold cycles.
          </p>
        </div>

        <PermissionGate permission={PERMISSIONS.PRODUCTION_CREATE}>
          <Button onClick={() => setShowCreate((p) => !p)}>
            <Plus className="h-4 w-4" /> {showCreate ? 'Close' : 'New Production Order'}
          </Button>
        </PermissionGate>
      </div>

      {errorMsg && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">{errorMsg}</div>
      )}

      {showCreate && (
        <Card className="p-5">
          <h2 className="mb-4 text-sm font-semibold text-slate-900">Start Production Order</h2>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              createMutation.mutate();
            }}
            className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
          >
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Product *</label>
              <select
                required
                value={productId}
                onChange={(e) => {
                  setProductId(e.target.value);
                  setMoldId('');
                }}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                <option value="">Select Cement Product</option>
                {(productsQuery.data ?? []).map((p) => (
                  <option key={p.id} value={p.id}>{p.sku} — {p.name} {p.curingDays > 0 ? `(${p.curingDays}d curing)` : ''}</option>
                ))}
              </select>
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Compatible Mold *</label>
              <select required value={moldId} onChange={(e) => setMoldId(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                <option value="">Select Plant Mold</option>
                {compatibleMolds.map((m) => (
                  <option key={m.id} value={m.id}>{m.moldCode} — {m.name} ({m.cavityCapacity} cavities)</option>
                ))}
              </select>
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Planned Quantity (Blocks) *</label>
              <input required type="number" min="1" value={plannedQty} onChange={(e) => setPlannedQty(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Production Date *</label>
              <input required type="date" value={productionDate} onChange={(e) => setProductionDate(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Shift *</label>
              <select value={shift} onChange={(e) => setShift(e.target.value as ProductionShift)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                <option value="MORNING">MORNING</option>
                <option value="EVENING">EVENING</option>
                <option value="NIGHT">NIGHT</option>
                <option value="GENERAL">GENERAL</option>
              </select>
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Shift Notes</label>
              <input value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Line / operator notes" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>

            <div className="flex justify-end gap-2 sm:col-span-2 lg:col-span-3">
              <Button variant="secondary" onClick={() => setShowCreate(false)}>Cancel</Button>
              <Button type="submit" disabled={createMutation.isPending}>
                <Factory className="h-4 w-4" /> Create &amp; Start Batch
              </Button>
            </div>
          </form>
        </Card>
      )}

      {detail && (
        <Card className="border-brand-600/40 p-5 space-y-5">
          <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-200 pb-4">
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base font-bold text-slate-900">
                  {detail.order.orderNo} / {detail.order.batchNo}
                </h2>
                <Badge tone={STATUS_TONE[detail.order.status]}>{detail.order.status}</Badge>
                {detail.order.productCuringDays > 0 ? (
                  <Badge tone="warning">Curing: {detail.order.productCuringDays}d</Badge>
                ) : (
                  <Badge tone="neutral">Direct Stock (0d)</Badge>
                )}
              </div>
              <p className="mt-1 text-xs text-slate-600">
                Product: <strong>{detail.order.productSku} — {detail.order.productName}</strong> • Mold: <strong>{detail.order.moldCode}</strong> • Planned: <strong>{detail.order.plannedQty}</strong> • Date: {detail.order.productionDate} ({detail.order.shift})
              </p>
              {detail.order.rejectionReason && (
                <p className="mt-1 text-xs font-medium text-red-600">
                  Returned by Manager: {detail.order.rejectionReason}
                </p>
              )}
            </div>
            <Button variant="ghost" size="sm" onClick={() => setSelectedOrderId(null)}>
              <X className="h-4 w-4" />
            </Button>
          </div>

          {/* Cost & Output Summary Strip */}
          <div className="grid gap-3 sm:grid-cols-4">
            <div className="rounded-lg bg-slate-50 p-3 text-xs">
              <div className="text-slate-500">Actual Material Cost</div>
              <div className="mt-1 text-base font-bold text-slate-900">{Number(detail.order.materialCost).toFixed(2)}</div>
            </div>
            <div className="rounded-lg bg-slate-50 p-3 text-xs">
              <div className="text-slate-500">Direct Overhead Cost</div>
              <div className="mt-1 text-base font-bold text-slate-900">{Number(detail.order.overheadCost).toFixed(2)}</div>
            </div>
            <div className="rounded-lg bg-slate-50 p-3 text-xs">
              <div className="text-slate-500">Absorbed Unit Cost</div>
              <div className="mt-1 text-base font-bold text-brand-700">{Number(detail.order.unitCost).toFixed(4)} / block</div>
            </div>
            <div className="rounded-lg bg-slate-50 p-3 text-xs">
              <div className="text-slate-500">Efficiency / Wastage</div>
              <div className="mt-1 text-base font-bold text-slate-900">
                {detail.order.efficiencyPercent}% / <span className="text-red-600">{detail.order.wastagePercent}%</span>
              </div>
            </div>
          </div>

          {/* Recorded Consumptions Table */}
          <div>
            <h3 className="mb-2 text-xs font-semibold uppercase text-slate-500">Recorded Raw Material Consumptions (Deducted from RM Stock)</h3>
            {detail.consumptions.length === 0 ? (
              <p className="text-xs text-slate-500">No raw materials deducted for this batch yet.</p>
            ) : (
              <div className="overflow-x-auto rounded-lg border border-slate-200">
                <table className="min-w-full divide-y divide-slate-200 text-xs">
                  <thead className="bg-slate-50">
                    <tr>
                      <th className="px-3 py-2 text-left font-semibold text-slate-500">Material</th>
                      <th className="px-3 py-2 text-right font-semibold text-slate-500">BOM Planned</th>
                      <th className="px-3 py-2 text-right font-semibold text-slate-500">Actual Used</th>
                      <th className="px-3 py-2 text-right font-semibold text-slate-500">Variance</th>
                      <th className="px-3 py-2 text-right font-semibold text-slate-500">MWAC Snapshot</th>
                      <th className="px-3 py-2 text-right font-semibold text-slate-500">Total Cost</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {detail.consumptions.map((c) => (
                      <tr key={c.id}>
                        <td className="px-3 py-2 font-medium text-slate-900">{c.rawMaterialCode} — {c.rawMaterialName}</td>
                        <td className="px-3 py-2 text-right">{Number(c.plannedQty)} {c.baseUnit}</td>
                        <td className="px-3 py-2 text-right font-semibold">{Number(c.actualQty)} {c.baseUnit}</td>
                        <td className={`px-3 py-2 text-right font-medium ${Number(c.varianceQty) > 0 ? 'text-red-600' : 'text-emerald-700'}`}>
                          {Number(c.varianceQty) > 0 ? '+' : ''}{Number(c.varianceQty)} ({c.variancePercent}%)
                        </td>
                        <td className="px-3 py-2 text-right">{Number(c.unitCostSnapshot).toFixed(4)}</td>
                        <td className="px-3 py-2 text-right font-semibold">{Number(c.totalCost).toFixed(2)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Step 1 & Step 2: Only editable when IN_PROGRESS */}
          {detail.order.status === 'IN_PROGRESS' && (
            <PermissionGate permission={PERMISSIONS.PRODUCTION_CREATE}>
              <div className="grid gap-5 border-t border-slate-200 pt-4 lg:grid-cols-2">
                {/* Step 1: Issue Raw Materials */}
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <h3 className="text-xs font-semibold uppercase text-slate-700">Step 1: Issue &amp; Deduct Raw Materials</h3>
                    <Button
                      variant="secondary"
                      size="sm"
                      onClick={() => setConsRows([...consRows, { rawMaterialId: '', plannedQty: '', actualQty: '' }])}
                    >
                      <Plus className="h-3.5 w-3.5" /> Add Material
                    </Button>
                  </div>

                  {consRows.map((r, idx) => (
                    <div key={idx} className="grid gap-2 sm:grid-cols-12">
                      <select
                        value={r.rawMaterialId}
                        onChange={(e) => {
                          const next = [...consRows];
                          next[idx] = { ...next[idx], rawMaterialId: e.target.value };
                          setConsRows(next);
                        }}
                        className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs sm:col-span-6"
                      >
                        <option value="">Select Material</option>
                        {(materialsQuery.data ?? []).map((m) => (
                          <option key={m.id} value={m.id}>{m.code} — {m.name} ({m.baseUnit})</option>
                        ))}
                      </select>
                      <input
                        type="number"
                        step="0.0001"
                        min="0.0001"
                        placeholder="Actual Qty"
                        value={r.actualQty}
                        onChange={(e) => {
                          const next = [...consRows];
                          next[idx] = { ...next[idx], actualQty: e.target.value };
                          setConsRows(next);
                        }}
                        className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs sm:col-span-4"
                      />
                      <Button variant="ghost" size="sm" onClick={() => setConsRows(consRows.filter((_, i) => i !== idx))} className="sm:col-span-2">
                        <Trash2 className="h-3.5 w-3.5 text-red-500" />
                      </Button>
                    </div>
                  ))}

                  {consRows.length > 0 && (
                    <Button onClick={() => consumptionMutation.mutate()} disabled={consumptionMutation.isPending}>
                      {consumptionMutation.isPending ? 'Deducting Stock...' : 'Deduct Raw Materials'}
                    </Button>
                  )}
                </div>

                {/* Step 2: Record Output & Submit for Manager Approval */}
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    submitOutputMutation.mutate();
                  }}
                  className="space-y-3 rounded-lg border border-slate-200 bg-slate-50/70 p-4"
                >
                  <h3 className="text-xs font-semibold uppercase text-slate-700">Step 2: Record Production Output &amp; Submit for Approval</h3>
                  <div className="grid gap-3 sm:grid-cols-2">
                    <div>
                      <label className="mb-1 block text-xs font-medium text-slate-700">Good Units *</label>
                      <input required type="number" min="0" value={goodQty} onChange={(e) => setGoodQty(e.target.value)} className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm" />
                    </div>
                    <div>
                      <label className="mb-1 block text-xs font-medium text-slate-700">Defective Units</label>
                      <input required type="number" min="0" value={defectiveQty} onChange={(e) => setDefectiveQty(e.target.value)} className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm" />
                    </div>
                    <div>
                      <label className="mb-1 block text-xs font-medium text-slate-700">Wastage Units</label>
                      <input required type="number" min="0" value={wastageQty} onChange={(e) => setWastageQty(e.target.value)} className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm" />
                    </div>
                    <div>
                      <label className="mb-1 block text-xs font-medium text-slate-700">Direct Overhead Cost (Optional)</label>
                      <input type="number" step="0.01" min="0" value={overheadCost} onChange={(e) => setOverheadCost(e.target.value)} className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm" />
                    </div>
                  </div>
                  <Button type="submit" disabled={submitOutputMutation.isPending}>
                    {submitOutputMutation.isPending ? 'Submitting...' : 'Submit Batch for Manager Approval'}
                  </Button>
                </form>
              </div>
            </PermissionGate>
          )}

          {/* Step 3: Manager Approval Bar */}
          {detail.order.status === 'PENDING_APPROVAL' && (
            <div className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-amber-200 bg-amber-50 p-4">
              <div className="text-xs text-amber-900">
                <strong>Awaiting Manager Approval:</strong> Approving will credit <strong>{detail.order.goodQty} blocks</strong> to{' '}
                <strong>{detail.order.productCuringDays > 0 ? 'Curing Yard' : 'Available Stock'}</strong> at unit cost{' '}
                <strong>{Number(detail.order.unitCost).toFixed(4)}</strong> and increment mold cycles for <strong>{detail.order.moldCode}</strong>.
              </div>
              <PermissionGate permission={PERMISSIONS.PRODUCTION_APPROVE}>
                <div className="flex items-center gap-2">
                  <Button onClick={() => approveMutation.mutate(detail.order.id)} disabled={approveMutation.isPending}>
                    <Check className="h-4 w-4" /> Approve &amp; Credit Stock
                  </Button>
                  <Button
                    variant="secondary"
                    onClick={() => {
                      const reason = window.prompt('Reason for returning batch to operator:');
                      if (reason && reason.trim()) rejectMutation.mutate({ id: detail.order.id, reason: reason.trim() });
                    }}
                  >
                    <RotateCcw className="h-4 w-4" /> Return for Correction
                  </Button>
                </div>
              </PermissionGate>
            </div>
          )}

          {detail.order.status === 'APPROVED' && (
            <div className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-xs text-emerald-900">
              Approved by <strong>{detail.order.approvedBy}</strong>. Stock credited ({detail.order.goodQty} good blocks).
              {detail.order.curingReadyDate && detail.order.productCuringDays > 0 && (
                <> Estimated Curing Ready Date: <strong>{detail.order.curingReadyDate}</strong>.</>
              )}
            </div>
          )}
        </Card>
      )}

      <div className="flex flex-wrap gap-3">
        <div className="relative flex-1 min-w-[220px] max-w-sm">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(0);
            }}
            placeholder="Search order #, SKU, or product..."
            className="w-full rounded-lg border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm"
          />
        </div>
        <select
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value);
            setPage(0);
          }}
          className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
        >
          <option value="">All Statuses</option>
          <option value="IN_PROGRESS">IN_PROGRESS</option>
          <option value="PENDING_APPROVAL">PENDING_APPROVAL</option>
          <option value="APPROVED">APPROVED</option>
        </select>
      </div>

      <ServerDataTable
        data={ordersQuery.data}
        columns={columns}
        rowKey={(o) => o.id}
        isLoading={ordersQuery.isLoading}
        emptyMessage="No production orders yet. Create one to start a production batch."
        onPageChange={setPage}
      />
    </div>
  );
}
