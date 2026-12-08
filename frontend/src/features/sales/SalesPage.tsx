import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Eye, Plus, Search, Trash2, Truck, X, XCircle } from 'lucide-react';
import { useEffect, useState } from 'react';
import { PermissionGate } from '@/components/auth/ProtectedRoute';
import { ServerDataTable, type ColumnDef } from '@/components/data-table/ServerDataTable';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { useAuth } from '@/features/auth/AuthContext';
import { inventoryApi } from '@/features/inventory/inventoryApi';
import { extractErrorMessage } from '@/lib/axios';
import { PERMISSIONS } from '@/lib/permissions';
import { customersApi } from './customersApi';
import { salesApi, type OrderMode, type SalesOrderStatus, type SalesOrderSummary } from './salesApi';

const STATUS_TONE: Record<SalesOrderStatus, 'info' | 'warning' | 'success' | 'danger'> = {
  CONFIRMED: 'info',
  PARTIALLY_DISPATCHED: 'warning',
  DISPATCHED: 'success',
  CANCELLED: 'danger',
};

const todayIso = () => new Date().toISOString().slice(0, 10);

export function SalesPage() {
  const { selectedPlantId } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [selectedOrderId, setSelectedOrderId] = useState<number | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Create form state
  const [customerId, setCustomerId] = useState('');
  const [orderDate, setOrderDate] = useState(todayIso());
  const [orderMode, setOrderMode] = useState<OrderMode>('RESERVE_DISPATCH');
  const [discountAmount, setDiscountAmount] = useState('0');
  const [freightAmount, setFreightAmount] = useState('0');
  const [vehicleNo, setVehicleNo] = useState('');
  const [driverName, setDriverName] = useState('');
  const [notes, setNotes] = useState('');
  const [rows, setRows] = useState<Array<{ productId: string; orderedQty: string; unitPrice: string }>>([
    { productId: '', orderedQty: '', unitPrice: '' },
  ]);

  // Dispatch trip state
  const [dispatchDate, setDispatchDate] = useState(todayIso());
  const [tripVehicle, setTripVehicle] = useState('');
  const [tripDriver, setTripDriver] = useState('');
  const [tripNotes, setTripNotes] = useState('');
  const [tripQtys, setTripQtys] = useState<Record<number, string>>({});

  const ordersQuery = useQuery({
    queryKey: ['sales-orders', selectedPlantId, page, statusFilter, search],
    queryFn: () =>
      salesApi.listOrders({
        page,
        size: 15,
        status: (statusFilter || undefined) as SalesOrderStatus | undefined,
        search: search || undefined,
      }),
  });

  const detailQuery = useQuery({
    queryKey: ['sales-order-detail', selectedOrderId],
    queryFn: () => salesApi.getDetail(selectedOrderId!),
    enabled: selectedOrderId != null,
  });

  const customersQuery = useQuery({
    queryKey: ['customers', 'active'],
    queryFn: () => customersApi.listAllActive(),
    enabled: showCreate,
  });

  const fgStockQuery = useQuery({
    queryKey: ['fg-stock', selectedPlantId, ''],
    queryFn: () => inventoryApi.getOverview(),
    enabled: showCreate,
  });

  useEffect(() => {
    const d = detailQuery.data;
    if (!d) return;
    const init: Record<number, string> = {};
    for (const item of d.items) {
      if (item.remainingQty > 0) {
        init[item.id] = String(item.remainingQty);
      }
    }
    setTripQtys(init);
  }, [detailQuery.data]);

  const invalidateAll = () => {
    queryClient.invalidateQueries({ queryKey: ['sales-orders'] });
    queryClient.invalidateQueries({ queryKey: ['sales-order-detail'] });
    queryClient.invalidateQueries({ queryKey: ['fg-stock'] });
    queryClient.invalidateQueries({ queryKey: ['fg-summary'] });
    queryClient.invalidateQueries({ queryKey: ['fg-ledger'] });
    queryClient.invalidateQueries({ queryKey: ['customers'] });
    queryClient.invalidateQueries({ queryKey: ['operational-report'] });
  };

  const createMutation = useMutation({
    mutationFn: () =>
      salesApi.createOrder({
        customerId: Number(customerId),
        orderDate,
        orderMode,
        discountAmount: Number(discountAmount || 0),
        freightAmount: Number(freightAmount || 0),
        vehicleNo: orderMode === 'DIRECT_SALE' ? vehicleNo || undefined : undefined,
        driverName: orderMode === 'DIRECT_SALE' ? driverName || undefined : undefined,
        notes: notes || undefined,
        items: rows
          .filter((r) => r.productId && Number(r.orderedQty) > 0)
          .map((r) => ({
            productId: Number(r.productId),
            orderedQty: Number(r.orderedQty),
            unitPrice: r.unitPrice !== '' ? Number(r.unitPrice) : undefined,
          })),
      }),
    onSuccess: (created) => {
      invalidateAll();
      setShowCreate(false);
      setSelectedOrderId(created.order.id);
      setCustomerId('');
      setDiscountAmount('0');
      setFreightAmount('0');
      setVehicleNo('');
      setDriverName('');
      setNotes('');
      setRows([{ productId: '', orderedQty: '', unitPrice: '' }]);
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to create sales order')),
  });

  const dispatchMutation = useMutation({
    mutationFn: () => {
      const items = Object.entries(tripQtys)
        .map(([itemId, qty]) => ({ salesOrderItemId: Number(itemId), dispatchQty: Number(qty) }))
        .filter((i) => i.dispatchQty > 0);
      return salesApi.recordDispatch(selectedOrderId!, {
        dispatchDate,
        vehicleNo: tripVehicle || undefined,
        driverName: tripDriver || undefined,
        notes: tripNotes || undefined,
        items,
      });
    },
    onSuccess: () => {
      invalidateAll();
      setTripVehicle('');
      setTripDriver('');
      setTripNotes('');
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Dispatch failed')),
  });

  const cancelMutation = useMutation({
    mutationFn: (id: number) => salesApi.cancelOrder(id),
    onSuccess: () => {
      invalidateAll();
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Cancel failed')),
  });

  const subtotalPreview = rows.reduce((sum, r) => sum + (Number(r.orderedQty) || 0) * (Number(r.unitPrice) || 0), 0);
  const grandTotalPreview = Math.max(0, subtotalPreview - (Number(discountAmount) || 0) + (Number(freightAmount) || 0));

  const columns: ColumnDef<SalesOrderSummary>[] = [
    { key: 'no', header: 'Order #', render: (o) => <span className="font-mono text-xs font-semibold text-slate-900">{o.orderNo}</span> },
    { key: 'date', header: 'Date', render: (o) => o.orderDate },
    { key: 'cust', header: 'Customer', render: (o) => <span className="font-medium text-slate-900">{o.customerName}</span> },
    {
      key: 'mode',
      header: 'Mode',
      render: (o) => (
        <Badge tone={o.orderMode === 'DIRECT_SALE' ? 'success' : 'neutral'}>
          {o.orderMode === 'DIRECT_SALE' ? 'Direct Sale' : 'Reserve & Dispatch'}
        </Badge>
      ),
    },
    { key: 'prog', header: 'Dispatched / Ordered', render: (o) => `${o.totalDispatchedQty.toLocaleString()} / ${o.totalOrderedQty.toLocaleString()}` },
    { key: 'total', header: 'Total', render: (o) => <span className="font-semibold">{Number(o.grandTotal).toFixed(2)}</span> },
    { key: 'status', header: 'Status', render: (o) => <Badge tone={STATUS_TONE[o.status]}>{o.status}</Badge> },
    {
      key: 'view',
      header: 'Actions',
      render: (o) => (
        <Button variant="secondary" size="sm" onClick={() => setSelectedOrderId(o.id)}>
          <Eye className="h-3.5 w-3.5" /> Open
        </Button>
      ),
    },
  ];

  const detail = detailQuery.data;

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Sales Orders &amp; Dispatch</h1>
          <p className="text-sm text-slate-500">
            Dual-mode outbound stock: Reserve &amp; Dispatch across multiple trips, or Quick Direct Sale for immediate deduction.
          </p>
        </div>
        <PermissionGate permission={PERMISSIONS.SALES_WRITE}>
          <Button onClick={() => setShowCreate((p) => !p)}>
            <Plus className="h-4 w-4" /> {showCreate ? 'Close Form' : 'New Sales Order / Direct Sale'}
          </Button>
        </PermissionGate>
      </div>

      {errorMsg && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">{errorMsg}</div>
      )}

      {showCreate && (
        <Card className="p-5">
          <h2 className="mb-4 text-sm font-semibold text-slate-900">Create Sales Order</h2>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              createMutation.mutate();
            }}
            className="space-y-4"
          >
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => setOrderMode('RESERVE_DISPATCH')}
                className={`rounded-lg border px-4 py-2 text-xs font-semibold ${
                  orderMode === 'RESERVE_DISPATCH'
                    ? 'border-brand-600 bg-brand-50 text-brand-700'
                    : 'border-slate-300 bg-white text-slate-600'
                }`}
              >
                Reserve &amp; Dispatch Later (Multi-Trip Partial Deliveries)
              </button>
              <button
                type="button"
                onClick={() => setOrderMode('DIRECT_SALE')}
                className={`rounded-lg border px-4 py-2 text-xs font-semibold ${
                  orderMode === 'DIRECT_SALE'
                    ? 'border-emerald-600 bg-emerald-50 text-emerald-700'
                    : 'border-slate-300 bg-white text-slate-600'
                }`}
              >
                Quick Direct Sale (Immediate Stock Deduction)
              </button>
            </div>

            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Customer *</label>
                <select required value={customerId} onChange={(e) => setCustomerId(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                  <option value="">Select Customer</option>
                  {(customersQuery.data ?? []).map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Order Date *</label>
                <input required type="date" value={orderDate} onChange={(e) => setOrderDate(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Discount</label>
                <input type="number" step="0.01" min="0" value={discountAmount} onChange={(e) => setDiscountAmount(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Freight / Loading</label>
                <input type="number" step="0.01" min="0" value={freightAmount} onChange={(e) => setFreightAmount(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>

              {orderMode === 'DIRECT_SALE' && (
                <>
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Vehicle No</label>
                    <input value={vehicleNo} onChange={(e) => setVehicleNo(e.target.value)} placeholder="MH-12-AB-1234" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Driver Name</label>
                    <input value={driverName} onChange={(e) => setDriverName(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                  </div>
                </>
              )}
            </div>

            <div className="space-y-2">
              <div className="text-xs font-semibold uppercase text-slate-500">Order Items (Available Sellable Stock Shown)</div>
              {rows.map((row, idx) => {
                const stockItem = (fgStockQuery.data?.items ?? []).find((s) => String(s.productId) === row.productId);
                return (
                  <div key={idx} className="grid items-center gap-2 rounded-lg border border-slate-200 bg-slate-50/70 p-3 sm:grid-cols-12">
                    <select
                      required
                      value={row.productId}
                      onChange={(e) => {
                        const chosen = (fgStockQuery.data?.items ?? []).find((s) => String(s.productId) === e.target.value);
                        const next = [...rows];
                        next[idx] = {
                          ...next[idx],
                          productId: e.target.value,
                          unitPrice: chosen ? String(chosen.sellingPrice) : '',
                        };
                        setRows(next);
                      }}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm sm:col-span-5"
                    >
                      <option value="">Select Product *</option>
                      {(fgStockQuery.data?.items ?? []).map((s) => (
                        <option key={s.productId} value={s.productId}>
                          {s.sku} — {s.productName} (Avail: {s.availableQty})
                        </option>
                      ))}
                    </select>
                    <input
                      required
                      type="number"
                      min="1"
                      max={stockItem ? stockItem.availableQty : undefined}
                      placeholder="Qty"
                      value={row.orderedQty}
                      onChange={(e) => {
                        const next = [...rows];
                        next[idx] = { ...next[idx], orderedQty: e.target.value };
                        setRows(next);
                      }}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm sm:col-span-2"
                    />
                    <input
                      required
                      type="number"
                      step="0.01"
                      min="0"
                      placeholder="Rate"
                      value={row.unitPrice}
                      onChange={(e) => {
                        const next = [...rows];
                        next[idx] = { ...next[idx], unitPrice: e.target.value };
                        setRows(next);
                      }}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm sm:col-span-2"
                    />
                    <div className="text-xs font-semibold text-slate-700 sm:col-span-2">
                      Line: {((Number(row.orderedQty) || 0) * (Number(row.unitPrice) || 0)).toFixed(2)}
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
              <Button variant="secondary" size="sm" onClick={() => setRows([...rows, { productId: '', orderedQty: '', unitPrice: '' }])}>
                <Plus className="h-3.5 w-3.5" /> Add Product
              </Button>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-200 pt-4">
              <input
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Delivery site / instructions (optional)"
                className="flex-1 min-w-[220px] rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
              <div className="flex items-center gap-4">
                <span className="text-sm text-slate-700">
                  Grand Total: <strong className="text-lg text-slate-900">{grandTotalPreview.toFixed(2)}</strong>
                </span>
                <Button type="submit" disabled={createMutation.isPending}>
                  {orderMode === 'DIRECT_SALE' ? 'Confirm & Deduct Stock Now' : 'Confirm & Reserve Stock'}
                </Button>
              </div>
            </div>
          </form>
        </Card>
      )}

      {detail && (
        <Card className="border-brand-600/40 p-5 space-y-4">
          <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-200 pb-3">
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base font-bold text-slate-900">
                  {detail.order.orderNo} — {detail.order.customerName}
                </h2>
                <Badge tone={STATUS_TONE[detail.order.status]}>{detail.order.status}</Badge>
              </div>
              <p className="mt-1 text-xs text-slate-600">
                Date: {detail.order.orderDate} • Total: <strong>{Number(detail.order.grandTotal).toFixed(2)}</strong> • Dispatched:{' '}
                <strong>{detail.order.totalDispatchedQty} / {detail.order.totalOrderedQty}</strong>
              </p>
            </div>
            <div className="flex items-center gap-2">
              {detail.order.status === 'CONFIRMED' && detail.order.totalDispatchedQty === 0 && (
                <PermissionGate permission={PERMISSIONS.SALES_WRITE}>
                  <Button
                    variant="danger"
                    size="sm"
                    onClick={() => {
                      if (window.confirm('Cancel order and release reserved stock back to available?')) {
                        cancelMutation.mutate(detail.order.id);
                      }
                    }}
                  >
                    <XCircle className="h-3.5 w-3.5" /> Cancel Order
                  </Button>
                </PermissionGate>
              )}
              <Button variant="ghost" size="sm" onClick={() => setSelectedOrderId(null)}>
                <X className="h-4 w-4" />
              </Button>
            </div>
          </div>

          <div className="overflow-x-auto rounded-lg border border-slate-200">
            <table className="min-w-full divide-y divide-slate-200 text-xs">
              <thead className="bg-slate-50">
                <tr>
                  <th className="px-3 py-2 text-left font-semibold text-slate-500">Product</th>
                  <th className="px-3 py-2 text-right font-semibold text-slate-500">Ordered</th>
                  <th className="px-3 py-2 text-right font-semibold text-slate-500">Dispatched</th>
                  <th className="px-3 py-2 text-right font-semibold text-slate-500">Remaining</th>
                  <th className="px-3 py-2 text-right font-semibold text-slate-500">Unit Price</th>
                  <th className="px-3 py-2 text-right font-semibold text-slate-500">Line Total</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {detail.items.map((it) => (
                  <tr key={it.id}>
                    <td className="px-3 py-2 font-medium text-slate-900">{it.productSku} — {it.productName}</td>
                    <td className="px-3 py-2 text-right">{it.orderedQty}</td>
                    <td className="px-3 py-2 text-right font-semibold text-emerald-700">{it.dispatchedQty}</td>
                    <td className="px-3 py-2 text-right font-semibold text-amber-700">{it.remainingQty}</td>
                    <td className="px-3 py-2 text-right">{Number(it.unitPrice).toFixed(2)}</td>
                    <td className="px-3 py-2 text-right font-semibold">{Number(it.lineTotal).toFixed(2)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {(detail.order.status === 'CONFIRMED' || detail.order.status === 'PARTIALLY_DISPATCHED') && (
            <PermissionGate permission={PERMISSIONS.SALES_DISPATCH}>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  dispatchMutation.mutate();
                }}
                className="space-y-3 rounded-lg border border-slate-200 bg-slate-50/70 p-4"
              >
                <h3 className="text-xs font-semibold uppercase text-slate-700">Record Delivery Trip / Partial Dispatch</h3>
                <div className="grid gap-3 sm:grid-cols-4">
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Dispatch Date *</label>
                    <input required type="date" value={dispatchDate} onChange={(e) => setDispatchDate(e.target.value)} className="w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm" />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Vehicle No</label>
                    <input value={tripVehicle} onChange={(e) => setTripVehicle(e.target.value)} placeholder="MH-12-XY-7890" className="w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm" />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Driver</label>
                    <input value={tripDriver} onChange={(e) => setTripDriver(e.target.value)} className="w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm" />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-medium text-slate-700">Trip Notes</label>
                    <input value={tripNotes} onChange={(e) => setTripNotes(e.target.value)} className="w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm" />
                  </div>
                </div>

                <div className="grid gap-2 sm:grid-cols-2">
                  {detail.items
                    .filter((i) => i.remainingQty > 0)
                    .map((i) => (
                      <div key={i.id} className="flex items-center justify-between rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs">
                        <span>
                          <strong>{i.productSku}</strong> (Remaining: {i.remainingQty})
                        </span>
                        <input
                          type="number"
                          min="0"
                          max={i.remainingQty}
                          value={tripQtys[i.id] ?? ''}
                          onChange={(e) => setTripQtys({ ...tripQtys, [i.id]: e.target.value })}
                          className="w-24 rounded border border-slate-300 px-2 py-1 text-right text-sm"
                        />
                      </div>
                    ))}
                </div>

                <Button type="submit" disabled={dispatchMutation.isPending}>
                  <Truck className="h-4 w-4" /> {dispatchMutation.isPending ? 'Dispatching...' : 'Dispatch & Deduct Reserved Stock'}
                </Button>
              </form>
            </PermissionGate>
          )}

          {detail.dispatches.length > 0 && (
            <div className="space-y-2 text-xs">
              <h3 className="font-semibold uppercase text-slate-500">Dispatch Trip History ({detail.dispatches.length})</h3>
              {detail.dispatches.map((d) => (
                <div key={d.id} className="rounded-lg border border-slate-200 bg-white p-3">
                  <div className="flex flex-wrap justify-between gap-2 font-medium text-slate-900">
                    <span>{d.dispatchNo} • {d.dispatchDate} {d.vehicleNo ? `• Vehicle: ${d.vehicleNo}` : ''} {d.driverName ? `(${d.driverName})` : ''}</span>
                    <span className="text-slate-500">By {d.createdBy}</span>
                  </div>
                  <div className="mt-1 text-slate-600">
                    {d.items.map((it) => `${it.productSku}: ${it.dispatchedQty}`).join(' • ')}
                  </div>
                </div>
              ))}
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
            placeholder="Search order # or customer..."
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
          <option value="CONFIRMED">CONFIRMED</option>
          <option value="PARTIALLY_DISPATCHED">PARTIALLY_DISPATCHED</option>
          <option value="DISPATCHED">DISPATCHED</option>
          <option value="CANCELLED">CANCELLED</option>
        </select>
      </div>

      <ServerDataTable
        data={ordersQuery.data}
        columns={columns}
        rowKey={(o) => o.id}
        isLoading={ordersQuery.isLoading}
        emptyMessage="No sales orders recorded yet."
        onPageChange={setPage}
      />
    </div>
  );
}
