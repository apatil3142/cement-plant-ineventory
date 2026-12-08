import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { History, Pencil, Plus, Search, X } from 'lucide-react';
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
import { moldsApi, type MaintenanceType, type Mold, type MoldCondition, type MoldStatus } from './moldsApi';

const STATUS_TONE: Record<MoldStatus, 'success' | 'info' | 'warning' | 'danger'> = {
  AVAILABLE: 'success',
  IN_USE: 'info',
  MAINTENANCE: 'warning',
  RETIRED: 'danger',
};

export function MoldsPage() {
  const { selectedPlantId } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [editing, setEditing] = useState<Mold | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [moldCode, setMoldCode] = useState('');
  const [name, setName] = useState('');
  const [category, setCategory] = useState('');
  const [cavityCapacity, setCavityCapacity] = useState('4');
  const [status, setStatus] = useState<MoldStatus>('AVAILABLE');
  const [condition, setCondition] = useState<MoldCondition>('GOOD');
  const [maintenanceCycleLimit, setMaintenanceCycleLimit] = useState('50000');
  const [compatibleIds, setCompatibleIds] = useState<number[]>([]);
  const [active, setActive] = useState(true);
  const [inspectMold, setInspectMold] = useState<Mold | null>(null);
  const [serviceDate, setServiceDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [maintType, setMaintType] = useState<MaintenanceType>('PREVENTIVE');
  const [maintCost, setMaintCost] = useState('0');
  const [resetCycles, setResetCycles] = useState(false);
  const [maintNotes, setMaintNotes] = useState('');

  const usageQuery = useQuery({
    queryKey: ['mold-usage', inspectMold?.id],
    queryFn: () => moldsApi.listUsage(inspectMold!.id),
    enabled: Boolean(inspectMold),
  });

  const maintQuery = useQuery({
    queryKey: ['mold-maint', inspectMold?.id],
    queryFn: () => moldsApi.listMaintenance(inspectMold!.id),
    enabled: Boolean(inspectMold),
  });

  const logMaintMutation = useMutation({
    mutationFn: () =>
      moldsApi.logMaintenance(inspectMold!.id, {
        serviceDate,
        maintenanceType: maintType,
        cost: Number(maintCost || 0),
        resetCycleCounter: resetCycles,
        newStatus: 'AVAILABLE',
        newCondition: 'GOOD',
        notes: maintNotes || undefined,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['molds'] });
      queryClient.invalidateQueries({ queryKey: ['mold-maint', inspectMold?.id] });
      setMaintCost('0');
      setResetCycles(false);
      setMaintNotes('');
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to log maintenance')),
  });

  const moldsQuery = useQuery({
    queryKey: ['molds', selectedPlantId, page, search, statusFilter],
    queryFn: () =>
      moldsApi.list({
        page,
        size: 15,
        search: search || undefined,
        status: statusFilter || undefined,
      }),
  });

  const productsQuery = useQuery({
    queryKey: ['products', 'active'],
    queryFn: () => productsApi.listAllActiveProducts(),
    enabled: showForm,
  });

  const resetForm = () => {
    setEditing(null);
    setMoldCode('');
    setName('');
    setCategory('');
    setCavityCapacity('4');
    setStatus('AVAILABLE');
    setCondition('GOOD');
    setMaintenanceCycleLimit('50000');
    setCompatibleIds([]);
    setActive(true);
    setErrorMsg(null);
  };

  const openEdit = (m: Mold) => {
    setEditing(m);
    setMoldCode(m.moldCode);
    setName(m.name);
    setCategory(m.category ?? '');
    setCavityCapacity(String(m.cavityCapacity));
    setStatus(m.status);
    setCondition(m.condition);
    setMaintenanceCycleLimit(String(m.maintenanceCycleLimit));
    setCompatibleIds(m.compatibleProducts.map((p) => p.id));
    setActive(m.active);
    setShowForm(true);
    setErrorMsg(null);
  };

  const saveMutation = useMutation({
    mutationFn: () => {
      const payload = {
        moldCode,
        name,
        category: category || undefined,
        cavityCapacity: Number(cavityCapacity),
        status,
        condition,
        maintenanceCycleLimit: Number(maintenanceCycleLimit),
        compatibleProductIds: compatibleIds,
        active,
      };
      return editing ? moldsApi.update(editing.id, payload) : moldsApi.create(payload);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['molds'] });
      setShowForm(false);
      resetForm();
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to save mold')),
  });

  const toggleProduct = (id: number) => {
    setCompatibleIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const columns: ColumnDef<Mold>[] = [
    { key: 'code', header: 'Mold Code', render: (m) => <span className="font-mono text-xs font-semibold text-slate-900">{m.moldCode}</span> },
    { key: 'name', header: 'Mold Name', render: (m) => <span className="font-medium text-slate-900">{m.name}</span> },
    { key: 'cap', header: 'Cavities / Drop', render: (m) => `${m.cavityCapacity} pcs` },
    {
      key: 'products',
      header: 'Compatible Products',
      render: (m) =>
        m.compatibleProducts.length === 0 ? (
          <span className="text-slate-400">None linked</span>
        ) : (
          <div className="flex flex-wrap gap-1">
            {m.compatibleProducts.map((p) => (
              <Badge key={p.id} tone="neutral">
                {p.sku}
              </Badge>
            ))}
          </div>
        ),
    },
    {
      key: 'cycles',
      header: 'Wear Cycles',
      render: (m) => (
        <div className="text-xs">
          <span className={m.maintenanceDue ? 'font-semibold text-red-600' : 'text-slate-700'}>
            {m.totalCyclesUsed.toLocaleString()} / {m.maintenanceCycleLimit.toLocaleString()}
          </span>
        </div>
      ),
    },
    { key: 'status', header: 'Status', render: (m) => <Badge tone={STATUS_TONE[m.status]}>{m.status}</Badge> },
    { key: 'cond', header: 'Condition', render: (m) => m.condition },
    {
      key: 'edit',
      header: 'Actions',
      render: (m) => (
        <div className="flex items-center gap-1.5">
          <Button variant="secondary" size="sm" onClick={() => setInspectMold(m)}>
            <History className="h-3.5 w-3.5" /> Logs
          </Button>
          <PermissionGate permission={PERMISSIONS.MOLD_WRITE}>
            <Button variant="ghost" size="sm" onClick={() => openEdit(m)}>
              <Pencil className="h-3.5 w-3.5" />
            </Button>
          </PermissionGate>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Mold Management</h1>
          <p className="text-sm text-slate-500">Track plant molds, cavity capacities, product compatibility, and cycle limits.</p>
        </div>
        <PermissionGate permission={PERMISSIONS.MOLD_WRITE}>
          <Button
            onClick={() => {
              if (showForm) {
                setShowForm(false);
              } else {
                resetForm();
                setShowForm(true);
              }
            }}
          >
            <Plus className="h-4 w-4" /> {showForm ? 'Close' : 'New Mold'}
          </Button>
        </PermissionGate>
      </div>

      {errorMsg && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">{errorMsg}</div>
      )}

      {showForm && (
        <Card className="p-5">
          <h2 className="mb-4 text-sm font-semibold text-slate-900">
            {editing ? `Edit Mold: ${editing.moldCode}` : 'Register Production Mold'}
          </h2>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              saveMutation.mutate();
            }}
            className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4"
          >
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Mold Code *</label>
              <input required value={moldCode} onChange={(e) => setMoldCode(e.target.value)} placeholder="MLD-6IN-01" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Name *</label>
              <input required value={name} onChange={(e) => setName(e.target.value)} placeholder="6-Inch 4-Cavity Steel Mold" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Category</label>
              <input value={category} onChange={(e) => setCategory(e.target.value)} placeholder="Solid Block" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Cavity Capacity *</label>
              <input required type="number" min="1" value={cavityCapacity} onChange={(e) => setCavityCapacity(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Status</label>
              <select value={status} onChange={(e) => setStatus(e.target.value as MoldStatus)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                <option value="AVAILABLE">AVAILABLE</option>
                <option value="IN_USE">IN_USE</option>
                <option value="MAINTENANCE">MAINTENANCE</option>
                <option value="RETIRED">RETIRED</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Condition</label>
              <select value={condition} onChange={(e) => setCondition(e.target.value as MoldCondition)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                <option value="GOOD">GOOD</option>
                <option value="FAIR">FAIR</option>
                <option value="NEEDS_REPAIR">NEEDS_REPAIR</option>
                <option value="WORN_OUT">WORN_OUT</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Maintenance Cycle Limit</label>
              <input required type="number" min="1" value={maintenanceCycleLimit} onChange={(e) => setMaintenanceCycleLimit(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div className="flex items-end">
              <label className="flex items-center gap-2 pb-2 text-xs font-medium text-slate-700">
                <input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} /> Active
              </label>
            </div>

            <div className="sm:col-span-2 lg:col-span-4">
              <label className="mb-2 block text-xs font-medium text-slate-700">Compatible Products</label>
              <div className="flex flex-wrap gap-2">
                {(productsQuery.data ?? []).map((p) => {
                  const selected = compatibleIds.includes(p.id);
                  return (
                    <button
                      type="button"
                      key={p.id}
                      onClick={() => toggleProduct(p.id)}
                      className={`rounded-lg border px-3 py-1.5 text-xs font-medium transition-colors ${
                        selected
                          ? 'border-brand-600 bg-brand-50 text-brand-700'
                          : 'border-slate-300 bg-white text-slate-600 hover:bg-slate-50'
                      }`}
                    >
                      {p.sku} — {p.name}
                    </button>
                  );
                })}
                {(productsQuery.data ?? []).length === 0 && (
                  <span className="text-xs text-slate-400">Create products first to link mold compatibility.</span>
                )}
              </div>
            </div>

            <div className="flex justify-end gap-2 sm:col-span-2 lg:col-span-4">
              <Button variant="secondary" onClick={() => setShowForm(false)}>Cancel</Button>
              <Button type="submit" disabled={saveMutation.isPending}>
                {saveMutation.isPending ? 'Saving...' : 'Save Mold'}
              </Button>
            </div>
          </form>
        </Card>
      )}

      {inspectMold && (
        <Card className="border-brand-600/40 p-5 space-y-4">
          <div className="flex items-center justify-between border-b border-slate-200 pb-3">
            <div>
              <h2 className="text-sm font-bold text-slate-900">
                Mold Usage &amp; Maintenance — {inspectMold.moldCode} ({inspectMold.name})
              </h2>
              <p className="text-xs text-slate-500">
                Cycles Used: {inspectMold.totalCyclesUsed.toLocaleString()} / {inspectMold.maintenanceCycleLimit.toLocaleString()}
              </p>
            </div>
            <Button variant="ghost" size="sm" onClick={() => setInspectMold(null)}>
              <X className="h-4 w-4" />
            </Button>
          </div>

          <div className="grid gap-5 lg:grid-cols-2">
            <PermissionGate permission={PERMISSIONS.MOLD_MAINTENANCE_LOG}>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  logMaintMutation.mutate();
                }}
                className="space-y-3 rounded-lg border border-slate-200 bg-slate-50/70 p-4"
              >
                <h3 className="text-xs font-semibold uppercase text-slate-700">Log Mold Maintenance / Servicing</h3>
                <div className="grid gap-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Service Date *</label>
                    <input required type="date" value={serviceDate} onChange={(e) => setServiceDate(e.target.value)} className="w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm" />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Type *</label>
                    <select value={maintType} onChange={(e) => setMaintType(e.target.value as MaintenanceType)} className="w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm">
                      <option value="PREVENTIVE">PREVENTIVE</option>
                      <option value="REPAIR">REPAIR</option>
                      <option value="CALIBRATION">CALIBRATION</option>
                      <option value="RELINING">RELINING</option>
                    </select>
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Cost</label>
                    <input type="number" step="0.01" min="0" value={maintCost} onChange={(e) => setMaintCost(e.target.value)} className="w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm" />
                  </div>
                  <div className="flex items-end pb-1">
                    <label className="flex items-center gap-2 text-xs text-slate-700">
                      <input type="checkbox" checked={resetCycles} onChange={(e) => setResetCycles(e.target.checked)} />
                      Reset cycle counter to 0
                    </label>
                  </div>
                </div>
                <input value={maintNotes} onChange={(e) => setMaintNotes(e.target.value)} placeholder="Service notes (welding, liner replacement, etc.)" className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm" />
                <Button type="submit" size="sm" disabled={logMaintMutation.isPending}>
                  {logMaintMutation.isPending ? 'Saving...' : 'Save Maintenance Record'}
                </Button>
              </form>
            </PermissionGate>

            <div className="space-y-3 text-xs">
              <div>
                <h3 className="mb-1.5 font-semibold uppercase text-slate-600">Recent Production Cycles ({usageQuery.data?.length ?? 0})</h3>
                {(usageQuery.data ?? []).length === 0 ? (
                  <p className="text-slate-400">No production batches recorded yet.</p>
                ) : (
                  <ul className="max-h-32 space-y-1 overflow-y-auto rounded-lg border border-slate-200 p-2">
                    {(usageQuery.data ?? []).map((u) => (
                      <li key={u.id} className="flex justify-between">
                        <span>{u.usedDate} ({u.shift}) — {u.notes}</span>
                        <strong>+{u.cyclesRun} cycles</strong>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
              <div>
                <h3 className="mb-1.5 font-semibold uppercase text-slate-600">Maintenance History ({maintQuery.data?.length ?? 0})</h3>
                {(maintQuery.data ?? []).length === 0 ? (
                  <p className="text-slate-400">No maintenance logged yet.</p>
                ) : (
                  <ul className="max-h-32 space-y-1 overflow-y-auto rounded-lg border border-slate-200 p-2">
                    {(maintQuery.data ?? []).map((m) => (
                      <li key={m.id} className="flex justify-between">
                        <span>{m.serviceDate} • <strong>{m.maintenanceType}</strong> {m.notes ? `— ${m.notes}` : ''}</span>
                        <span>Cost: {Number(m.cost).toFixed(2)}</span>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          </div>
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
            placeholder="Search mold code or name..."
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
          <option value="AVAILABLE">AVAILABLE</option>
          <option value="IN_USE">IN_USE</option>
          <option value="MAINTENANCE">MAINTENANCE</option>
          <option value="RETIRED">RETIRED</option>
        </select>
      </div>

      <ServerDataTable
        data={moldsQuery.data}
        columns={columns}
        rowKey={(m) => m.id}
        isLoading={moldsQuery.isLoading}
        emptyMessage="No molds registered for this plant yet."
        onPageChange={setPage}
      />
    </div>
  );
}
