import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Pencil, Plus, Search } from 'lucide-react';
import { useState } from 'react';
import { PermissionGate } from '@/components/auth/ProtectedRoute';
import { ServerDataTable, type ColumnDef } from '@/components/data-table/ServerDataTable';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { extractErrorMessage } from '@/lib/axios';
import { PERMISSIONS } from '@/lib/permissions';
import { RawMaterialAdjustmentsTab } from './RawMaterialAdjustmentsTab';
import { RawMaterialLedgerTab } from './RawMaterialLedgerTab';
import { RawMaterialPurchasesTab } from './RawMaterialPurchasesTab';
import { RawMaterialStockTab } from './RawMaterialStockTab';
import { rawMaterialsApi, type RawMaterial, type Supplier } from './rawMaterialsApi';

type TabKey = 'stock' | 'purchases' | 'ledger' | 'adjustments' | 'materials' | 'suppliers';

export function RawMaterialsPage() {
  const queryClient = useQueryClient();
  const [tab, setTab] = useState<TabKey>('stock');
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Raw Material Master form
  const [showRmForm, setShowRmForm] = useState(false);
  const [editingRm, setEditingRm] = useState<RawMaterial | null>(null);
  const [rmCode, setRmCode] = useState('');
  const [rmName, setRmName] = useState('');
  const [baseUnit, setBaseUnit] = useState('KG');
  const [purchaseUnit, setPurchaseUnit] = useState('');
  const [factor, setFactor] = useState('1');
  const [minStock, setMinStock] = useState('0');
  const [rmActive, setRmActive] = useState(true);

  // Supplier form
  const [showSupForm, setShowSupForm] = useState(false);
  const [editingSup, setEditingSup] = useState<Supplier | null>(null);
  const [supName, setSupName] = useState('');
  const [supContact, setSupContact] = useState('');
  const [supPhone, setSupPhone] = useState('');
  const [supEmail, setSupEmail] = useState('');
  const [supAddress, setSupAddress] = useState('');
  const [supActive, setSupActive] = useState(true);

  const rmQuery = useQuery({
    queryKey: ['raw-materials', page, search],
    queryFn: () => rawMaterialsApi.list({ page, size: 15, search: search || undefined }),
    enabled: tab === 'materials',
  });

  const supQuery = useQuery({
    queryKey: ['suppliers', page, search],
    queryFn: () => rawMaterialsApi.listSuppliers({ page, size: 15, search: search || undefined }),
    enabled: tab === 'suppliers',
  });

  const resetRmForm = () => {
    setEditingRm(null);
    setRmCode('');
    setRmName('');
    setBaseUnit('KG');
    setPurchaseUnit('');
    setFactor('1');
    setMinStock('0');
    setRmActive(true);
    setErrorMsg(null);
  };

  const resetSupForm = () => {
    setEditingSup(null);
    setSupName('');
    setSupContact('');
    setSupPhone('');
    setSupEmail('');
    setSupAddress('');
    setSupActive(true);
    setErrorMsg(null);
  };

  const saveRmMutation = useMutation({
    mutationFn: () => {
      const payload = {
        code: rmCode,
        name: rmName,
        baseUnit,
        defaultPurchaseUnit: purchaseUnit || undefined,
        purchaseToBaseFactor: Number(factor || 1),
        minStockLevel: Number(minStock || 0),
        active: rmActive,
      };
      return editingRm ? rawMaterialsApi.update(editingRm.id, payload) : rawMaterialsApi.create(payload);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['raw-materials'] });
      queryClient.invalidateQueries({ queryKey: ['rm-stock'] });
      setShowRmForm(false);
      resetRmForm();
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to save raw material')),
  });

  const saveSupMutation = useMutation({
    mutationFn: () => {
      const payload = {
        name: supName,
        contactPerson: supContact || undefined,
        phone: supPhone || undefined,
        email: supEmail || undefined,
        address: supAddress || undefined,
        active: supActive,
      };
      return editingSup ? rawMaterialsApi.updateSupplier(editingSup.id, payload) : rawMaterialsApi.createSupplier(payload);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['suppliers'] });
      setShowSupForm(false);
      resetSupForm();
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to save supplier')),
  });

  const rmColumns: ColumnDef<RawMaterial>[] = [
    { key: 'code', header: 'Code', render: (r) => <span className="font-mono text-xs font-semibold text-slate-900">{r.code}</span> },
    { key: 'name', header: 'Raw Material', render: (r) => <span className="font-medium text-slate-900">{r.name}</span> },
    { key: 'base', header: 'Base Unit', render: (r) => r.baseUnit },
    {
      key: 'conv',
      header: 'Purchase Conversion',
      render: (r) =>
        r.defaultPurchaseUnit
          ? `1 ${r.defaultPurchaseUnit} = ${r.purchaseToBaseFactor} ${r.baseUnit}`
          : `1 ${r.baseUnit} (Direct)`,
    },
    { key: 'min', header: 'Min Alert Level', render: (r) => `${r.minStockLevel} ${r.baseUnit}` },
    { key: 'status', header: 'Status', render: (r) => <Badge tone={r.active ? 'success' : 'danger'}>{r.active ? 'Active' : 'Inactive'}</Badge> },
    {
      key: 'edit',
      header: 'Edit',
      render: (r) => (
        <PermissionGate permission={PERMISSIONS.RAW_MATERIAL_WRITE}>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => {
              setEditingRm(r);
              setRmCode(r.code);
              setRmName(r.name);
              setBaseUnit(r.baseUnit);
              setPurchaseUnit(r.defaultPurchaseUnit ?? '');
              setFactor(String(r.purchaseToBaseFactor));
              setMinStock(String(r.minStockLevel));
              setRmActive(r.active);
              setShowRmForm(true);
            }}
          >
            <Pencil className="h-3.5 w-3.5" />
          </Button>
        </PermissionGate>
      ),
    },
  ];

  const supColumns: ColumnDef<Supplier>[] = [
    { key: 'name', header: 'Supplier Name', render: (s) => <span className="font-medium text-slate-900">{s.name}</span> },
    { key: 'contact', header: 'Contact Person', render: (s) => s.contactPerson ?? '—' },
    { key: 'phone', header: 'Phone', render: (s) => s.phone ?? '—' },
    { key: 'payable', header: 'Outstanding Payable', render: (s) => Number(s.outstandingPayable).toFixed(2) },
    { key: 'status', header: 'Status', render: (s) => <Badge tone={s.active ? 'success' : 'danger'}>{s.active ? 'Active' : 'Inactive'}</Badge> },
    {
      key: 'edit',
      header: 'Edit',
      render: (s) => (
        <PermissionGate permission={PERMISSIONS.RAW_MATERIAL_WRITE}>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => {
              setEditingSup(s);
              setSupName(s.name);
              setSupContact(s.contactPerson ?? '');
              setSupPhone(s.phone ?? '');
              setSupEmail(s.email ?? '');
              setSupAddress(s.address ?? '');
              setSupActive(s.active);
              setShowSupForm(true);
            }}
          >
            <Pencil className="h-3.5 w-3.5" />
          </Button>
        </PermissionGate>
      ),
    },
  ];

  const tabs: Array<{ key: TabKey; label: string }> = [
    { key: 'stock', label: 'Stock & Alerts' },
    { key: 'purchases', label: 'Purchases' },
    { key: 'ledger', label: 'Stock Ledger' },
    { key: 'adjustments', label: 'Adjustments' },
    { key: 'materials', label: 'Materials Master' },
    { key: 'suppliers', label: 'Suppliers' },
  ];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Raw Materials & Procurement</h1>
          <p className="text-sm text-slate-500">
            Live yard stock, UoM-converted purchases, MWAC valuation, immutable ledger, and Manager-approved adjustments.
          </p>
        </div>

        {(tab === 'materials' || tab === 'suppliers') && (
          <PermissionGate permission={PERMISSIONS.RAW_MATERIAL_WRITE}>
            {tab === 'materials' ? (
              <Button
                onClick={() => {
                  if (showRmForm) setShowRmForm(false);
                  else {
                    resetRmForm();
                    setShowRmForm(true);
                  }
                }}
              >
                <Plus className="h-4 w-4" /> {showRmForm ? 'Close' : 'New Material'}
              </Button>
            ) : (
              <Button
                onClick={() => {
                  if (showSupForm) setShowSupForm(false);
                  else {
                    resetSupForm();
                    setShowSupForm(true);
                  }
                }}
              >
                <Plus className="h-4 w-4" /> {showSupForm ? 'Close' : 'New Supplier'}
              </Button>
            )}
          </PermissionGate>
        )}
      </div>

      <div className="flex flex-wrap gap-1 rounded-xl border border-slate-200 bg-white p-1.5">
        {tabs.map((t) => (
          <button
            key={t.key}
            type="button"
            onClick={() => {
              setTab(t.key);
              setPage(0);
              setSearch('');
              setErrorMsg(null);
            }}
            className={`rounded-lg px-3.5 py-2 text-xs font-semibold transition-colors ${
              tab === t.key ? 'bg-brand-600 text-white shadow-sm' : 'text-slate-600 hover:bg-slate-100'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'stock' && <RawMaterialStockTab />}
      {tab === 'purchases' && <RawMaterialPurchasesTab />}
      {tab === 'ledger' && <RawMaterialLedgerTab />}
      {tab === 'adjustments' && <RawMaterialAdjustmentsTab />}

      {(tab === 'materials' || tab === 'suppliers') && (
        <>
          {errorMsg && (
            <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">{errorMsg}</div>
          )}

          {tab === 'materials' && showRmForm && (
            <Card className="p-5">
              <h2 className="mb-4 text-sm font-semibold text-slate-900">
                {editingRm ? `Edit Raw Material: ${editingRm.code}` : 'Add Raw Material'}
              </h2>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  saveRmMutation.mutate();
                }}
                className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
              >
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Code *</label>
                  <input required value={rmCode} onChange={(e) => setRmCode(e.target.value)} placeholder="RM-OPC53" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Name *</label>
                  <input required value={rmName} onChange={(e) => setRmName(e.target.value)} placeholder="OPC 53 Grade Cement" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Base Stock/Consumption Unit *</label>
                  <input required value={baseUnit} onChange={(e) => setBaseUnit(e.target.value)} placeholder="KG or BAG" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Default Purchase Unit (Optional)</label>
                  <input value={purchaseUnit} onChange={(e) => setPurchaseUnit(e.target.value)} placeholder="TON / BRASS / BAG" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Conversion Factor (1 Purchase Unit = ? Base)</label>
                  <input required type="number" step="0.0001" min="0.0001" value={factor} onChange={(e) => setFactor(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Minimum Stock Alert (Base Unit)</label>
                  <input required type="number" step="0.01" min="0" value={minStock} onChange={(e) => setMinStock(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div className="flex items-center gap-2 sm:col-span-2">
                  <input id="rm-active" type="checkbox" checked={rmActive} onChange={(e) => setRmActive(e.target.checked)} />
                  <label htmlFor="rm-active" className="text-xs font-medium text-slate-700">Active</label>
                </div>
                <div className="flex justify-end gap-2">
                  <Button variant="secondary" onClick={() => setShowRmForm(false)}>Cancel</Button>
                  <Button type="submit" disabled={saveRmMutation.isPending}>Save Material</Button>
                </div>
              </form>
            </Card>
          )}

          {tab === 'suppliers' && showSupForm && (
            <Card className="p-5">
              <h2 className="mb-4 text-sm font-semibold text-slate-900">
                {editingSup ? `Edit Supplier: ${editingSup.name}` : 'Add Supplier'}
              </h2>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  saveSupMutation.mutate();
                }}
                className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
              >
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Supplier Name *</label>
                  <input required value={supName} onChange={(e) => setSupName(e.target.value)} placeholder="Shree Crusher & Aggregates" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Contact Person</label>
                  <input value={supContact} onChange={(e) => setSupContact(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Phone</label>
                  <input value={supPhone} onChange={(e) => setSupPhone(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Email</label>
                  <input type="email" value={supEmail} onChange={(e) => setSupEmail(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div className="sm:col-span-2">
                  <label className="mb-1 block text-xs font-medium text-slate-700">Address</label>
                  <input value={supAddress} onChange={(e) => setSupAddress(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div className="flex items-center gap-2 sm:col-span-2">
                  <input id="sup-active" type="checkbox" checked={supActive} onChange={(e) => setSupActive(e.target.checked)} />
                  <label htmlFor="sup-active" className="text-xs font-medium text-slate-700">Active</label>
                </div>
                <div className="flex justify-end gap-2">
                  <Button variant="secondary" onClick={() => setShowSupForm(false)}>Cancel</Button>
                  <Button type="submit" disabled={saveSupMutation.isPending}>Save Supplier</Button>
                </div>
              </form>
            </Card>
          )}

          <div className="relative max-w-sm">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              placeholder={tab === 'materials' ? 'Search code or raw material...' : 'Search supplier, phone, contact...'}
              className="w-full rounded-lg border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm"
            />
          </div>

          {tab === 'materials' ? (
            <ServerDataTable
              data={rmQuery.data}
              columns={rmColumns}
              rowKey={(r) => r.id}
              isLoading={rmQuery.isLoading}
              emptyMessage="No raw materials defined yet."
              onPageChange={setPage}
            />
          ) : (
            <ServerDataTable
              data={supQuery.data}
              columns={supColumns}
              rowKey={(s) => s.id}
              isLoading={supQuery.isLoading}
              emptyMessage="No suppliers registered yet."
              onPageChange={setPage}
            />
          )}
        </>
      )}
    </div>
  );
}
