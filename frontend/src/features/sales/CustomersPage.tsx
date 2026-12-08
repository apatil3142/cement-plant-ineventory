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
import { customersApi, type Customer } from './customersApi';

export function CustomersPage() {
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [editing, setEditing] = useState<Customer | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [name, setName] = useState('');
  const [contactPerson, setContactPerson] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [address, setAddress] = useState('');
  const [creditLimit, setCreditLimit] = useState('0');
  const [active, setActive] = useState(true);

  const query = useQuery({
    queryKey: ['customers', page, search],
    queryFn: () => customersApi.list({ page, size: 15, search: search || undefined }),
  });

  const resetForm = () => {
    setEditing(null);
    setName('');
    setContactPerson('');
    setPhone('');
    setEmail('');
    setAddress('');
    setCreditLimit('0');
    setActive(true);
    setErrorMsg(null);
  };

  const saveMutation = useMutation({
    mutationFn: () => {
      const payload = {
        name,
        contactPerson: contactPerson || undefined,
        phone: phone || undefined,
        email: email || undefined,
        address: address || undefined,
        creditLimit: Number(creditLimit || 0),
        active,
      };
      return editing ? customersApi.update(editing.id, payload) : customersApi.create(payload);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['customers'] });
      setShowForm(false);
      resetForm();
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to save customer')),
  });

  const columns: ColumnDef<Customer>[] = [
    { key: 'name', header: 'Customer / Builder', render: (c) => <span className="font-medium text-slate-900">{c.name}</span> },
    { key: 'contact', header: 'Contact Person', render: (c) => c.contactPerson ?? '—' },
    { key: 'phone', header: 'Phone', render: (c) => c.phone ?? '—' },
    { key: 'address', header: 'Site / Address', render: (c) => c.address ?? '—' },
    { key: 'credit', header: 'Credit Limit', render: (c) => Number(c.creditLimit).toFixed(2) },
    { key: 'status', header: 'Status', render: (c) => <Badge tone={c.active ? 'success' : 'danger'}>{c.active ? 'Active' : 'Inactive'}</Badge> },
    {
      key: 'edit',
      header: 'Edit',
      render: (c) => (
        <PermissionGate permission={PERMISSIONS.SALES_WRITE}>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => {
              setEditing(c);
              setName(c.name);
              setContactPerson(c.contactPerson ?? '');
              setPhone(c.phone ?? '');
              setEmail(c.email ?? '');
              setAddress(c.address ?? '');
              setCreditLimit(String(c.creditLimit));
              setActive(c.active);
              setShowForm(true);
            }}
          >
            <Pencil className="h-3.5 w-3.5" />
          </Button>
        </PermissionGate>
      ),
    },
  ];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Customers</h1>
          <p className="text-sm text-slate-500">Manage builders, contractors, dealers, and retail buyers.</p>
        </div>
        <PermissionGate permission={PERMISSIONS.SALES_WRITE}>
          <Button
            onClick={() => {
              if (showForm) setShowForm(false);
              else {
                resetForm();
                setShowForm(true);
              }
            }}
          >
            <Plus className="h-4 w-4" /> {showForm ? 'Close' : 'New Customer'}
          </Button>
        </PermissionGate>
      </div>

      {errorMsg && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">{errorMsg}</div>
      )}

      {showForm && (
        <Card className="p-5">
          <h2 className="mb-4 text-sm font-semibold text-slate-900">
            {editing ? `Edit Customer: ${editing.name}` : 'Register Customer'}
          </h2>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              saveMutation.mutate();
            }}
            className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
          >
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Customer Name *</label>
              <input required value={name} onChange={(e) => setName(e.target.value)} placeholder="Deshmukh Constructions" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Contact Person</label>
              <input value={contactPerson} onChange={(e) => setContactPerson(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Phone</label>
              <input value={phone} onChange={(e) => setPhone(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Email</label>
              <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Credit Limit</label>
              <input type="number" step="0.01" min="0" value={creditLimit} onChange={(e) => setCreditLimit(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Address / Delivery Site</label>
              <input value={address} onChange={(e) => setAddress(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div className="flex items-center gap-2 sm:col-span-2">
              <input id="cust-active" type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} />
              <label htmlFor="cust-active" className="text-xs font-medium text-slate-700">Active</label>
            </div>
            <div className="flex justify-end gap-2">
              <Button variant="secondary" onClick={() => setShowForm(false)}>Cancel</Button>
              <Button type="submit" disabled={saveMutation.isPending}>Save Customer</Button>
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
          placeholder="Search customer, phone, or contact..."
          className="w-full rounded-lg border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm"
        />
      </div>

      <ServerDataTable
        data={query.data}
        columns={columns}
        rowKey={(c) => c.id}
        isLoading={query.isLoading}
        emptyMessage="No customers registered yet."
        onPageChange={setPage}
      />
    </div>
  );
}
