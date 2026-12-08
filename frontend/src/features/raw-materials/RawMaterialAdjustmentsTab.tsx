import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, Plus, X } from 'lucide-react';
import { useState } from 'react';
import { PermissionGate } from '@/components/auth/ProtectedRoute';
import { ServerDataTable, type ColumnDef } from '@/components/data-table/ServerDataTable';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { useAuth } from '@/features/auth/AuthContext';
import { extractErrorMessage } from '@/lib/axios';
import { PERMISSIONS } from '@/lib/permissions';
import { rawMaterialsApi, type RmAdjustment, type RmAdjustmentStatus, type RmAdjustmentType } from './rawMaterialsApi';

const STATUS_TONE: Record<RmAdjustmentStatus, 'warning' | 'success' | 'danger'> = {
  PENDING: 'warning',
  APPROVED: 'success',
  REJECTED: 'danger',
};

export function RawMaterialAdjustmentsTab() {
  const { selectedPlantId } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [rawMaterialId, setRawMaterialId] = useState('');
  const [adjustmentType, setAdjustmentType] = useState<RmAdjustmentType>('OPENING_BALANCE');
  const [quantity, setQuantity] = useState('');
  const [unitCost, setUnitCost] = useState('');
  const [reason, setReason] = useState('');

  const query = useQuery({
    queryKey: ['rm-adjustments', selectedPlantId, page, statusFilter],
    queryFn: () =>
      rawMaterialsApi.listAdjustments({
        page,
        size: 15,
        status: (statusFilter || undefined) as RmAdjustmentStatus | undefined,
      }),
  });

  const materialsQuery = useQuery({
    queryKey: ['raw-materials', 'active'],
    queryFn: () => rawMaterialsApi.listAllActive(),
    enabled: showForm,
  });

  const createMutation = useMutation({
    mutationFn: () =>
      rawMaterialsApi.createAdjustment({
        rawMaterialId: Number(rawMaterialId),
        adjustmentType,
        quantity: Number(quantity),
        unitCost: adjustmentType === 'DEDUCT' ? undefined : Number(unitCost),
        reason,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['rm-adjustments'] });
      setShowForm(false);
      setRawMaterialId('');
      setQuantity('');
      setUnitCost('');
      setReason('');
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to submit adjustment')),
  });

  const approveMutation = useMutation({
    mutationFn: (id: number) => rawMaterialsApi.approveAdjustment(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['rm-adjustments'] });
      queryClient.invalidateQueries({ queryKey: ['rm-stock'] });
      queryClient.invalidateQueries({ queryKey: ['rm-ledger'] });
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Approval failed')),
  });

  const rejectMutation = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) => rawMaterialsApi.rejectAdjustment(id, reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['rm-adjustments'] });
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Rejection failed')),
  });

  const columns: ColumnDef<RmAdjustment>[] = [
    { key: 'mat', header: 'Raw Material', render: (a) => <span className="font-medium text-slate-900">{a.rawMaterialCode} — {a.rawMaterialName}</span> },
    { key: 'type', header: 'Type', render: (a) => <Badge tone={a.adjustmentType === 'DEDUCT' ? 'danger' : 'info'}>{a.adjustmentType}</Badge> },
    { key: 'qty', header: 'Quantity (Base)', render: (a) => `${Number(a.quantity)} ${a.baseUnit}` },
    { key: 'cost', header: 'Unit Cost', render: (a) => (a.unitCost != null ? Number(a.unitCost).toFixed(4) : 'Current MWAC') },
    { key: 'reason', header: 'Reason', render: (a) => a.reason },
    { key: 'status', header: 'Status', render: (a) => <Badge tone={STATUS_TONE[a.status]}>{a.status}</Badge> },
    { key: 'req', header: 'Requested By', render: (a) => a.createdBy },
    {
      key: 'act',
      header: 'Approval',
      render: (a) =>
        a.status === 'PENDING' ? (
          <PermissionGate permission={PERMISSIONS.RAW_MATERIAL_ADJUST_APPROVE} fallback={<span className="text-xs text-slate-400">Awaiting Manager</span>}>
            <div className="flex items-center gap-1.5">
              <Button size="sm" onClick={() => approveMutation.mutate(a.id)} disabled={approveMutation.isPending}>
                <Check className="h-3.5 w-3.5" /> Approve
              </Button>
              <Button
                variant="danger"
                size="sm"
                onClick={() => {
                  const rej = window.prompt('Enter rejection reason:');
                  if (rej && rej.trim()) rejectMutation.mutate({ id: a.id, reason: rej.trim() });
                }}
              >
                <X className="h-3.5 w-3.5" /> Reject
              </Button>
            </div>
          </PermissionGate>
        ) : (
          <span className="text-xs text-slate-500">
            {a.approvedBy ? `${a.status === 'APPROVED' ? 'By' : 'Rejected by'} ${a.approvedBy}` : '—'}
          </span>
        ),
    },
  ];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <select
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value);
            setPage(0);
          }}
          className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
        >
          <option value="">All Statuses</option>
          <option value="PENDING">PENDING</option>
          <option value="APPROVED">APPROVED</option>
          <option value="REJECTED">REJECTED</option>
        </select>

        <Button onClick={() => setShowForm((p) => !p)}>
          <Plus className="h-4 w-4" /> {showForm ? 'Close' : 'Request Stock Adjustment / Opening Balance'}
        </Button>
      </div>

      {errorMsg && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">{errorMsg}</div>
      )}

      {showForm && (
        <Card className="p-5">
          <h2 className="mb-3 text-sm font-semibold text-slate-900">Submit Raw Material Adjustment (Requires Manager Approval)</h2>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              createMutation.mutate();
            }}
            className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
          >
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Raw Material *</label>
              <select required value={rawMaterialId} onChange={(e) => setRawMaterialId(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                <option value="">Select Material</option>
                {(materialsQuery.data ?? []).map((m) => (
                  <option key={m.id} value={m.id}>{m.code} — {m.name} ({m.baseUnit})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Adjustment Type *</label>
              <select value={adjustmentType} onChange={(e) => setAdjustmentType(e.target.value as RmAdjustmentType)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                <option value="OPENING_BALANCE">OPENING_BALANCE (Initial Yard Stock)</option>
                <option value="ADD">ADD (Surplus Found in Count)</option>
                <option value="DEDUCT">DEDUCT (Shrinkage / Spillage)</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Quantity (Base Unit) *</label>
              <input required type="number" step="0.0001" min="0.0001" value={quantity} onChange={(e) => setQuantity(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            {adjustmentType !== 'DEDUCT' && (
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Unit Cost (Per Base Unit) *</label>
                <input required type="number" step="0.0001" min="0" value={unitCost} onChange={(e) => setUnitCost(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
            )}
            <div className={adjustmentType !== 'DEDUCT' ? 'sm:col-span-2' : 'sm:col-span-2 lg:col-span-3'}>
              <label className="mb-1 block text-xs font-medium text-slate-700">Mandatory Reason *</label>
              <input required value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Initial yard physical count / moisture shrinkage" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div className="flex justify-end gap-2 sm:col-span-2 lg:col-span-3">
              <Button variant="secondary" onClick={() => setShowForm(false)}>Cancel</Button>
              <Button type="submit" disabled={createMutation.isPending}>Submit for Approval</Button>
            </div>
          </form>
        </Card>
      )}

      <ServerDataTable
        data={query.data}
        columns={columns}
        rowKey={(a) => a.id}
        isLoading={query.isLoading}
        emptyMessage="No adjustment requests found."
        onPageChange={setPage}
      />
    </div>
  );
}
