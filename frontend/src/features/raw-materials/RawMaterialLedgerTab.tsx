import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { ServerDataTable, type ColumnDef } from '@/components/data-table/ServerDataTable';
import { Badge } from '@/components/ui/Badge';
import { useAuth } from '@/features/auth/AuthContext';
import { rawMaterialsApi, type RmLedgerEntry, type RmTxnType } from './rawMaterialsApi';

const TXN_TONE: Record<RmTxnType, 'success' | 'danger' | 'info' | 'warning'> = {
  PURCHASE_IN: 'success',
  OPENING_BALANCE: 'info',
  ADJUSTMENT_IN: 'success',
  CONSUMPTION_OUT: 'warning',
  ADJUSTMENT_OUT: 'danger',
};

export function RawMaterialLedgerTab() {
  const { selectedPlantId } = useAuth();
  const [page, setPage] = useState(0);
  const [rawMaterialId, setRawMaterialId] = useState('');
  const [txnType, setTxnType] = useState('');

  const materialsQuery = useQuery({
    queryKey: ['raw-materials', 'active'],
    queryFn: () => rawMaterialsApi.listAllActive(),
  });

  const ledgerQuery = useQuery({
    queryKey: ['rm-ledger', selectedPlantId, page, rawMaterialId, txnType],
    queryFn: () =>
      rawMaterialsApi.getLedger({
        page,
        size: 20,
        rawMaterialId: rawMaterialId ? Number(rawMaterialId) : undefined,
        txnType: (txnType || undefined) as RmTxnType | undefined,
      }),
  });

  const columns: ColumnDef<RmLedgerEntry>[] = [
    { key: 'time', header: 'Timestamp', render: (e) => new Date(e.createdAt).toLocaleString() },
    { key: 'mat', header: 'Raw Material', render: (e) => <span className="font-medium text-slate-900">{e.rawMaterialCode} — {e.rawMaterialName}</span> },
    { key: 'type', header: 'Movement', render: (e) => <Badge tone={TXN_TONE[e.txnType]}>{e.txnType}</Badge> },
    {
      key: 'qty',
      header: 'Qty Change',
      render: (e) => (
        <span className={`font-semibold ${Number(e.qtyChange) >= 0 ? 'text-emerald-700' : 'text-red-600'}`}>
          {Number(e.qtyChange) >= 0 ? '+' : ''}
          {Number(e.qtyChange).toLocaleString(undefined, { maximumFractionDigits: 4 })} {e.baseUnit}
        </span>
      ),
    },
    {
      key: 'bal',
      header: 'Balance After',
      render: (e) => `${Number(e.balanceAfter).toLocaleString(undefined, { maximumFractionDigits: 4 })} ${e.baseUnit}`,
    },
    { key: 'cost', header: 'Unit Cost', render: (e) => Number(e.unitCost).toFixed(4) },
    { key: 'remarks', header: 'Reference / Remarks', render: (e) => e.remarks ?? `${e.refType} #${e.refId ?? ''}` },
    { key: 'by', header: 'By', render: (e) => e.createdBy },
  ];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap gap-3">
        <select
          value={rawMaterialId}
          onChange={(e) => {
            setRawMaterialId(e.target.value);
            setPage(0);
          }}
          className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
        >
          <option value="">All Raw Materials</option>
          {(materialsQuery.data ?? []).map((m) => (
            <option key={m.id} value={m.id}>{m.code} — {m.name}</option>
          ))}
        </select>

        <select
          value={txnType}
          onChange={(e) => {
            setTxnType(e.target.value);
            setPage(0);
          }}
          className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
        >
          <option value="">All Movement Types</option>
          <option value="PURCHASE_IN">PURCHASE_IN</option>
          <option value="CONSUMPTION_OUT">CONSUMPTION_OUT</option>
          <option value="OPENING_BALANCE">OPENING_BALANCE</option>
          <option value="ADJUSTMENT_IN">ADJUSTMENT_IN</option>
          <option value="ADJUSTMENT_OUT">ADJUSTMENT_OUT</option>
        </select>
      </div>

      <ServerDataTable
        data={ledgerQuery.data}
        columns={columns}
        rowKey={(e) => e.id}
        isLoading={ledgerQuery.isLoading}
        emptyMessage="No stock movements recorded yet."
        onPageChange={setPage}
      />
    </div>
  );
}
