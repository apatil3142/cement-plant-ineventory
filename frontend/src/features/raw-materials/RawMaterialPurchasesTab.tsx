import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Eye, Plus, Search, Trash2, X } from 'lucide-react';
import { useState } from 'react';
import { PermissionGate } from '@/components/auth/ProtectedRoute';
import { ServerDataTable, type ColumnDef } from '@/components/data-table/ServerDataTable';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { useAuth } from '@/features/auth/AuthContext';
import { extractErrorMessage } from '@/lib/axios';
import { PERMISSIONS } from '@/lib/permissions';
import { rawMaterialsApi, type PurchaseSummary } from './rawMaterialsApi';

interface PurchaseRowDraft {
  rawMaterialId: string;
  purchaseUnit: string;
  conversionFactor: string;
  purchaseQty: string;
  unitPrice: string;
}

const todayIso = () => new Date().toISOString().slice(0, 10);

export function RawMaterialPurchasesTab() {
  const { selectedPlantId } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [selectedPurchaseId, setSelectedPurchaseId] = useState<number | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [supplierId, setSupplierId] = useState('');
  const [purchaseDate, setPurchaseDate] = useState(todayIso());
  const [invoiceNo, setInvoiceNo] = useState('');
  const [notes, setNotes] = useState('');
  const [rows, setRows] = useState<PurchaseRowDraft[]>([
    { rawMaterialId: '', purchaseUnit: '', conversionFactor: '1', purchaseQty: '', unitPrice: '' },
  ]);

  const purchasesQuery = useQuery({
    queryKey: ['rm-purchases', selectedPlantId, page, search],
    queryFn: () => rawMaterialsApi.listPurchases({ page, size: 15, search: search || undefined }),
  });

  const detailQuery = useQuery({
    queryKey: ['rm-purchase-detail', selectedPurchaseId],
    queryFn: () => rawMaterialsApi.getPurchaseDetail(selectedPurchaseId!),
    enabled: selectedPurchaseId != null,
  });

  const materialsQuery = useQuery({
    queryKey: ['raw-materials', 'active'],
    queryFn: () => rawMaterialsApi.listAllActive(),
    enabled: showForm,
  });

  const suppliersQuery = useQuery({
    queryKey: ['suppliers', 'active'],
    queryFn: () => rawMaterialsApi.listAllActiveSuppliers(),
    enabled: showForm,
  });

  const createMutation = useMutation({
    mutationFn: () =>
      rawMaterialsApi.createPurchase({
        supplierId: Number(supplierId),
        purchaseDate,
        invoiceNo: invoiceNo || undefined,
        notes: notes || undefined,
        items: rows
          .filter((r) => r.rawMaterialId && Number(r.purchaseQty) > 0)
          .map((r) => ({
            rawMaterialId: Number(r.rawMaterialId),
            purchaseUnit: r.purchaseUnit,
            purchaseQty: Number(r.purchaseQty),
            conversionFactor: Number(r.conversionFactor || 1),
            unitPrice: Number(r.unitPrice || 0),
          })),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['rm-purchases'] });
      queryClient.invalidateQueries({ queryKey: ['rm-stock'] });
      queryClient.invalidateQueries({ queryKey: ['rm-ledger'] });
      queryClient.invalidateQueries({ queryKey: ['suppliers'] });
      setShowForm(false);
      setSupplierId('');
      setInvoiceNo('');
      setNotes('');
      setRows([{ rawMaterialId: '', purchaseUnit: '', conversionFactor: '1', purchaseQty: '', unitPrice: '' }]);
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to record purchase')),
  });

  const handleMaterialChange = (idx: number, matIdStr: string) => {
    const mat = (materialsQuery.data ?? []).find((m) => String(m.id) === matIdStr);
    const next = [...rows];
    next[idx] = {
      ...next[idx],
      rawMaterialId: matIdStr,
      purchaseUnit: mat ? mat.defaultPurchaseUnit || mat.baseUnit : '',
      conversionFactor: mat ? String(mat.defaultPurchaseUnit ? mat.purchaseToBaseFactor : 1) : '1',
    };
    setRows(next);
  };

  const handleUnitChoice = (idx: number, chosenUnit: string) => {
    const mat = (materialsQuery.data ?? []).find((m) => String(m.id) === rows[idx].rawMaterialId);
    const next = [...rows];
    const isBase = mat && chosenUnit.toUpperCase() === mat.baseUnit.toUpperCase();
    next[idx] = {
      ...next[idx],
      purchaseUnit: chosenUnit,
      conversionFactor: isBase ? '1' : String(mat?.purchaseToBaseFactor ?? 1),
    };
    setRows(next);
  };

  const estimatedTotal = rows.reduce((sum, r) => sum + (Number(r.purchaseQty) || 0) * (Number(r.unitPrice) || 0), 0);

  const columns: ColumnDef<PurchaseSummary>[] = [
    { key: 'no', header: 'Purchase #', render: (p) => <span className="font-mono text-xs font-semibold text-slate-900">{p.purchaseNo}</span> },
    { key: 'date', header: 'Date', render: (p) => p.purchaseDate },
    { key: 'supplier', header: 'Supplier', render: (p) => <span className="font-medium text-slate-900">{p.supplierName}</span> },
    { key: 'inv', header: 'Bill / Challan #', render: (p) => p.invoiceNo ?? '—' },
    { key: 'total', header: 'Total Amount', render: (p) => <span className="font-semibold">{Number(p.totalAmount).toFixed(2)}</span> },
    { key: 'by', header: 'Recorded By', render: (p) => p.createdBy },
    {
      key: 'view',
      header: 'Items',
      render: (p) => (
        <Button variant="secondary" size="sm" onClick={() => setSelectedPurchaseId(p.id)}>
          <Eye className="h-3.5 w-3.5" /> Details
        </Button>
      ),
    },
  ];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="relative flex-1 min-w-[220px] max-w-sm">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(0);
            }}
            placeholder="Search purchase #, bill #, or supplier..."
            className="w-full rounded-lg border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm"
          />
        </div>

        <PermissionGate permission={PERMISSIONS.RAW_MATERIAL_PURCHASE_CREATE}>
          <Button onClick={() => setShowForm((prev) => !prev)}>
            <Plus className="h-4 w-4" /> {showForm ? 'Close Form' : 'Record Purchase'}
          </Button>
        </PermissionGate>
      </div>

      {errorMsg && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">{errorMsg}</div>
      )}

      {showForm && (
        <Card className="p-5">
          <h2 className="mb-4 text-sm font-semibold text-slate-900">Record Raw Material Purchase (Auto-Converts to Base Stock & Updates MWAC)</h2>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              createMutation.mutate();
            }}
            className="space-y-4"
          >
            <div className="grid gap-4 sm:grid-cols-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Supplier *</label>
                <select required value={supplierId} onChange={(e) => setSupplierId(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                  <option value="">Select Supplier</option>
                  {(suppliersQuery.data ?? []).map((s) => (
                    <option key={s.id} value={s.id}>{s.name}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Purchase Date *</label>
                <input required type="date" value={purchaseDate} onChange={(e) => setPurchaseDate(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Supplier Bill / Challan No</label>
                <input value={invoiceNo} onChange={(e) => setInvoiceNo(e.target.value)} placeholder="CH-2026-041" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
            </div>

            <div className="space-y-2">
              <div className="text-xs font-semibold uppercase text-slate-500">Line Items</div>
              {rows.map((row, idx) => {
                const mat = (materialsQuery.data ?? []).find((m) => String(m.id) === row.rawMaterialId);
                const baseQtyPreview = (Number(row.purchaseQty) || 0) * (Number(row.conversionFactor) || 1);
                const lineTotalPreview = (Number(row.purchaseQty) || 0) * (Number(row.unitPrice) || 0);
                return (
                  <div key={idx} className="grid items-center gap-2 rounded-lg border border-slate-200 bg-slate-50/70 p-3 sm:grid-cols-12">
                    <select
                      required
                      value={row.rawMaterialId}
                      onChange={(e) => handleMaterialChange(idx, e.target.value)}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm sm:col-span-3"
                    >
                      <option value="">Select Material *</option>
                      {(materialsQuery.data ?? []).map((m) => (
                        <option key={m.id} value={m.id}>{m.code} — {m.name}</option>
                      ))}
                    </select>

                    <select
                      required
                      value={row.purchaseUnit}
                      onChange={(e) => handleUnitChoice(idx, e.target.value)}
                      disabled={!mat}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm sm:col-span-2"
                    >
                      {mat ? (
                        <>
                          {mat.defaultPurchaseUnit && (
                            <option value={mat.defaultPurchaseUnit}>{mat.defaultPurchaseUnit} (Purchase)</option>
                          )}
                          <option value={mat.baseUnit}>{mat.baseUnit} (Base)</option>
                        </>
                      ) : (
                        <option value="">Unit</option>
                      )}
                    </select>

                    <input
                      required
                      type="number"
                      step="0.0001"
                      min="0.0001"
                      placeholder="Qty"
                      value={row.purchaseQty}
                      onChange={(e) => {
                        const next = [...rows];
                        next[idx] = { ...next[idx], purchaseQty: e.target.value };
                        setRows(next);
                      }}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm sm:col-span-2"
                    />

                    <input
                      required
                      type="number"
                      step="0.01"
                      min="0"
                      placeholder="Rate / Unit"
                      value={row.unitPrice}
                      onChange={(e) => {
                        const next = [...rows];
                        next[idx] = { ...next[idx], unitPrice: e.target.value };
                        setRows(next);
                      }}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm sm:col-span-2"
                    />

                    <div className="text-xs text-slate-600 sm:col-span-2">
                      <div>Credit: <strong>{baseQtyPreview.toFixed(2)} {mat?.baseUnit ?? ''}</strong></div>
                      <div>Total: <strong>{lineTotalPreview.toFixed(2)}</strong></div>
                    </div>

                    <div className="flex justify-end sm:col-span-1">
                      {rows.length > 1 && (
                        <Button variant="ghost" size="sm" onClick={() => setRows(rows.filter((_, i) => i !== idx))}>
                          <Trash2 className="h-4 w-4 text-red-500" />
                        </Button>
                      )}
                    </div>
                  </div>
                );
              })}

              <Button
                variant="secondary"
                size="sm"
                onClick={() =>
                  setRows([...rows, { rawMaterialId: '', purchaseUnit: '', conversionFactor: '1', purchaseQty: '', unitPrice: '' }])
                }
              >
                <Plus className="h-3.5 w-3.5" /> Add Material Row
              </Button>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-200 pt-4">
              <input
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Weighbridge / vehicle / delivery notes (optional)"
                className="flex-1 min-w-[240px] rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
              <div className="flex items-center gap-4">
                <span className="text-sm text-slate-700">
                  Total: <strong className="text-lg text-slate-900">{estimatedTotal.toFixed(2)}</strong>
                </span>
                <Button type="submit" disabled={createMutation.isPending}>
                  {createMutation.isPending ? 'Posting Stock...' : 'Post Purchase & Credit Stock'}
                </Button>
              </div>
            </div>
          </form>
        </Card>
      )}

      {selectedPurchaseId != null && detailQuery.data && (
        <Card className="border-brand-600/40 p-5">
          <div className="mb-3 flex items-center justify-between">
            <div>
              <h3 className="text-sm font-semibold text-slate-900">
                Purchase {detailQuery.data.purchaseNo} — {detailQuery.data.supplierName}
              </h3>
              <p className="text-xs text-slate-500">
                Date: {detailQuery.data.purchaseDate} • Bill: {detailQuery.data.invoiceNo ?? '—'} • Total: {Number(detailQuery.data.totalAmount).toFixed(2)}
              </p>
            </div>
            <Button variant="ghost" size="sm" onClick={() => setSelectedPurchaseId(null)}>
              <X className="h-4 w-4" />
            </Button>
          </div>
          <table className="min-w-full divide-y divide-slate-200 text-xs">
            <thead className="bg-slate-50">
              <tr>
                <th className="px-3 py-2 text-left font-semibold text-slate-500">Material</th>
                <th className="px-3 py-2 text-right font-semibold text-slate-500">Purchased</th>
                <th className="px-3 py-2 text-right font-semibold text-slate-500">Credited (Base)</th>
                <th className="px-3 py-2 text-right font-semibold text-slate-500">Base Unit Cost</th>
                <th className="px-3 py-2 text-right font-semibold text-slate-500">Line Total</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {detailQuery.data.items.map((it) => (
                <tr key={it.id}>
                  <td className="px-3 py-2 font-medium text-slate-900">{it.rawMaterialCode} — {it.rawMaterialName}</td>
                  <td className="px-3 py-2 text-right">{it.purchaseQty} {it.purchaseUnit} @ {it.unitPrice}</td>
                  <td className="px-3 py-2 text-right font-semibold text-emerald-700">
                    +{it.baseQty} {it.baseUnit} <Badge tone="neutral">x{it.conversionFactor}</Badge>
                  </td>
                  <td className="px-3 py-2 text-right">{Number(it.baseUnitCost).toFixed(4)} / {it.baseUnit}</td>
                  <td className="px-3 py-2 text-right font-semibold">{Number(it.lineTotal).toFixed(2)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}

      <ServerDataTable
        data={purchasesQuery.data}
        columns={columns}
        rowKey={(p) => p.id}
        isLoading={purchasesQuery.isLoading}
        emptyMessage="No raw material purchases recorded yet."
        onPageChange={setPage}
      />
    </div>
  );
}
