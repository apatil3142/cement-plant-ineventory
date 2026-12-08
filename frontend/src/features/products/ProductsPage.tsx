import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { FlaskConical, Pencil, Plus, Search, Trash2, X } from 'lucide-react';
import { useEffect, useState } from 'react';
import { PermissionGate } from '@/components/auth/ProtectedRoute';
import { ServerDataTable, type ColumnDef } from '@/components/data-table/ServerDataTable';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { rawMaterialsApi } from '@/features/raw-materials/rawMaterialsApi';
import { extractErrorMessage } from '@/lib/axios';
import { PERMISSIONS } from '@/lib/permissions';
import { productsApi, type Product, type ProductCategory } from './productsApi';

export function ProductsPage() {
  const queryClient = useQueryClient();
  const [tab, setTab] = useState<'products' | 'categories'>('products');
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [categoryFilter, setCategoryFilter] = useState<string>('');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Product form state
  const [showProductForm, setShowProductForm] = useState(false);
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);
  const [sku, setSku] = useState('');
  const [name, setName] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [dimensions, setDimensions] = useState('');
  const [weightKg, setWeightKg] = useState('');
  const [unit, setUnit] = useState('PCS');
  const [sellingPrice, setSellingPrice] = useState('0');
  const [curingDays, setCuringDays] = useState('0');
  const [active, setActive] = useState(true);

  // Category form state
  const [editingCategory, setEditingCategory] = useState<ProductCategory | null>(null);
  const [catName, setCatName] = useState('');
  const [catDesc, setCatDesc] = useState('');
  const [catActive, setCatActive] = useState(true);

  // BOM editor state
  const [bomProduct, setBomProduct] = useState<Product | null>(null);
  const [bomRows, setBomRows] = useState<Array<{ rawMaterialId: string; qtyPerUnit: string; notes: string }>>([]);

  const categoriesQuery = useQuery({
    queryKey: ['product-categories'],
    queryFn: () => productsApi.listCategories(false),
  });

  const productsQuery = useQuery({
    queryKey: ['products', page, search, categoryFilter],
    queryFn: () =>
      productsApi.listProducts({
        page,
        size: 15,
        search: search || undefined,
        categoryId: categoryFilter ? Number(categoryFilter) : undefined,
      }),
  });

  const activeMaterialsQuery = useQuery({
    queryKey: ['raw-materials', 'active'],
    queryFn: () => rawMaterialsApi.listAllActive(),
    enabled: Boolean(bomProduct),
  });

  const bomQuery = useQuery({
    queryKey: ['product-bom', bomProduct?.id],
    queryFn: () => productsApi.getBom(bomProduct!.id),
    enabled: Boolean(bomProduct),
  });

  useEffect(() => {
    if (bomQuery.data) {
      setBomRows(
        bomQuery.data.map((b) => ({
          rawMaterialId: String(b.rawMaterialId),
          qtyPerUnit: String(b.qtyPerUnit),
          notes: b.notes ?? '',
        })),
      );
    }
  }, [bomQuery.data]);

  const resetProductForm = () => {
    setEditingProduct(null);
    setSku('');
    setName('');
    setCategoryId(categoriesQuery.data?.[0]?.id ? String(categoriesQuery.data[0].id) : '');
    setDimensions('');
    setWeightKg('');
    setUnit('PCS');
    setSellingPrice('0');
    setCuringDays('0');
    setActive(true);
    setErrorMsg(null);
  };

  const openEditProduct = (p: Product) => {
    setEditingProduct(p);
    setSku(p.sku);
    setName(p.name);
    setCategoryId(String(p.categoryId));
    setDimensions(p.dimensions ?? '');
    setWeightKg(p.weightKg != null ? String(p.weightKg) : '');
    setUnit(p.unit);
    setSellingPrice(String(p.sellingPrice));
    setCuringDays(String(p.curingDays));
    setActive(p.active);
    setShowProductForm(true);
    setErrorMsg(null);
  };

  const saveProductMutation = useMutation({
    mutationFn: () => {
      const payload = {
        categoryId: Number(categoryId),
        sku,
        name,
        dimensions: dimensions || undefined,
        weightKg: weightKg ? Number(weightKg) : null,
        unit,
        sellingPrice: Number(sellingPrice),
        curingDays: Number(curingDays || 0),
        active,
      };
      return editingProduct
        ? productsApi.updateProduct(editingProduct.id, payload)
        : productsApi.createProduct(payload);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['products'] });
      setShowProductForm(false);
      resetProductForm();
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to save product')),
  });

  const saveCategoryMutation = useMutation({
    mutationFn: () => {
      const payload = { name: catName, description: catDesc || undefined, active: catActive };
      return editingCategory
        ? productsApi.updateCategory(editingCategory.id, payload)
        : productsApi.createCategory(payload);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['product-categories'] });
      setEditingCategory(null);
      setCatName('');
      setCatDesc('');
      setCatActive(true);
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to save category')),
  });

  const saveBomMutation = useMutation({
    mutationFn: () =>
      productsApi.replaceBom(
        bomProduct!.id,
        bomRows
          .filter((r) => r.rawMaterialId && Number(r.qtyPerUnit) > 0)
          .map((r) => ({
            rawMaterialId: Number(r.rawMaterialId),
            qtyPerUnit: Number(r.qtyPerUnit),
            notes: r.notes || undefined,
          })),
      ),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['product-bom', bomProduct?.id] });
      setBomProduct(null);
      setErrorMsg(null);
    },
    onError: (err) => setErrorMsg(extractErrorMessage(err, 'Failed to save BOM recipe')),
  });

  const columns: ColumnDef<Product>[] = [
    { key: 'sku', header: 'SKU', render: (p) => <span className="font-mono text-xs font-semibold text-slate-900">{p.sku}</span> },
    { key: 'name', header: 'Product Name', render: (p) => <span className="font-medium text-slate-900">{p.name}</span> },
    { key: 'category', header: 'Category', render: (p) => p.categoryName },
    { key: 'dims', header: 'Dimensions / Weight', render: (p) => `${p.dimensions ?? '—'}${p.weightKg ? ` (${p.weightKg} kg)` : ''}` },
    { key: 'price', header: 'Price / Unit', render: (p) => `${Number(p.sellingPrice).toFixed(2)} / ${p.unit}` },
    {
      key: 'curing',
      header: 'Curing Days',
      render: (p) =>
        p.curingDays > 0 ? <Badge tone="warning">{p.curingDays}d Curing</Badge> : <Badge tone="neutral">Direct (0d)</Badge>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (p) => <Badge tone={p.active ? 'success' : 'danger'}>{p.active ? 'Active' : 'Inactive'}</Badge>,
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (p) => (
        <div className="flex items-center gap-2">
          <Button variant="secondary" size="sm" onClick={() => setBomProduct(p)}>
            <FlaskConical className="h-3.5 w-3.5" /> BOM
          </Button>
          <PermissionGate permission={PERMISSIONS.PRODUCT_WRITE}>
            <Button variant="ghost" size="sm" onClick={() => openEditProduct(p)}>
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
          <h1 className="text-2xl font-bold text-slate-900">Products, Categories & BOM</h1>
          <p className="text-sm text-slate-500">Define cement block SKUs, curing requirements, and optional mix recipes.</p>
        </div>

        <div className="flex items-center gap-2">
          <div className="inline-flex rounded-lg border border-slate-200 bg-white p-1">
            <button
              type="button"
              onClick={() => setTab('products')}
              className={`rounded-md px-3 py-1.5 text-xs font-medium ${tab === 'products' ? 'bg-brand-600 text-white' : 'text-slate-600'}`}
            >
              Products & BOM
            </button>
            <button
              type="button"
              onClick={() => setTab('categories')}
              className={`rounded-md px-3 py-1.5 text-xs font-medium ${tab === 'categories' ? 'bg-brand-600 text-white' : 'text-slate-600'}`}
            >
              Categories ({categoriesQuery.data?.length ?? 0})
            </button>
          </div>

          {tab === 'products' && (
            <PermissionGate permission={PERMISSIONS.PRODUCT_WRITE}>
              <Button
                onClick={() => {
                  if (showProductForm) {
                    setShowProductForm(false);
                  } else {
                    resetProductForm();
                    setShowProductForm(true);
                  }
                }}
              >
                <Plus className="h-4 w-4" /> {showProductForm ? 'Close' : 'New Product'}
              </Button>
            </PermissionGate>
          )}
        </div>
      </div>

      {errorMsg && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">{errorMsg}</div>
      )}

      {tab === 'products' ? (
        <>
          {showProductForm && (
            <Card className="p-5">
              <h2 className="mb-4 text-sm font-semibold text-slate-900">
                {editingProduct ? `Edit Product: ${editingProduct.sku}` : 'Add Cement Product'}
              </h2>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  saveProductMutation.mutate();
                }}
                className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4"
              >
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">SKU *</label>
                  <input required value={sku} onChange={(e) => setSku(e.target.value)} placeholder="BLK-6IN-SOL" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Product Name *</label>
                  <input required value={name} onChange={(e) => setName(e.target.value)} placeholder="6-Inch Solid Block" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Category *</label>
                  <select required value={categoryId} onChange={(e) => setCategoryId(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                    <option value="">Select category</option>
                    {(categoriesQuery.data ?? []).map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Dimensions</label>
                  <input value={dimensions} onChange={(e) => setDimensions(e.target.value)} placeholder="400x200x150 mm" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Weight (kg)</label>
                  <input type="number" step="0.001" min="0" value={weightKg} onChange={(e) => setWeightKg(e.target.value)} placeholder="18.5" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Unit *</label>
                  <input required value={unit} onChange={(e) => setUnit(e.target.value)} placeholder="PCS" className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Selling Price *</label>
                  <input required type="number" step="0.01" min="0" value={sellingPrice} onChange={(e) => setSellingPrice(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Curing Days (0 = Direct)</label>
                  <input type="number" min="0" value={curingDays} onChange={(e) => setCuringDays(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div className="flex items-center gap-2 sm:col-span-2">
                  <input id="prod-active" type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} />
                  <label htmlFor="prod-active" className="text-xs font-medium text-slate-700">Active for production & sales</label>
                </div>
                <div className="flex justify-end gap-2 sm:col-span-2">
                  <Button variant="secondary" onClick={() => setShowProductForm(false)}>Cancel</Button>
                  <Button type="submit" disabled={saveProductMutation.isPending}>
                    {saveProductMutation.isPending ? 'Saving...' : 'Save Product'}
                  </Button>
                </div>
              </form>
            </Card>
          )}

          {bomProduct && (
            <Card className="border-brand-600/40 p-5">
              <div className="mb-4 flex items-center justify-between">
                <div>
                  <h2 className="text-sm font-semibold text-slate-900">
                    Mix Recipe (BOM) — {bomProduct.sku} ({bomProduct.name})
                  </h2>
                  <p className="text-xs text-slate-500">
                    Define optional raw material quantities required per 1 {bomProduct.unit} (in material base unit).
                  </p>
                </div>
                <Button variant="ghost" size="sm" onClick={() => setBomProduct(null)}>
                  <X className="h-4 w-4" />
                </Button>
              </div>

              <div className="space-y-2">
                {bomRows.map((row, idx) => (
                  <div key={idx} className="grid gap-2 sm:grid-cols-12">
                    <select
                      value={row.rawMaterialId}
                      onChange={(e) => {
                        const next = [...bomRows];
                        next[idx] = { ...next[idx], rawMaterialId: e.target.value };
                        setBomRows(next);
                      }}
                      className="rounded-lg border border-slate-300 px-3 py-2 text-sm sm:col-span-5"
                    >
                      <option value="">Select Raw Material</option>
                      {(activeMaterialsQuery.data ?? []).map((rm) => (
                        <option key={rm.id} value={rm.id}>
                          {rm.code} — {rm.name} ({rm.baseUnit})
                        </option>
                      ))}
                    </select>
                    <input
                      type="number"
                      step="0.0001"
                      min="0.0001"
                      placeholder="Qty per block"
                      value={row.qtyPerUnit}
                      onChange={(e) => {
                        const next = [...bomRows];
                        next[idx] = { ...next[idx], qtyPerUnit: e.target.value };
                        setBomRows(next);
                      }}
                      className="rounded-lg border border-slate-300 px-3 py-2 text-sm sm:col-span-3"
                    />
                    <input
                      placeholder="Notes (optional)"
                      value={row.notes}
                      onChange={(e) => {
                        const next = [...bomRows];
                        next[idx] = { ...next[idx], notes: e.target.value };
                        setBomRows(next);
                      }}
                      className="rounded-lg border border-slate-300 px-3 py-2 text-sm sm:col-span-3"
                    />
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => setBomRows(bomRows.filter((_, i) => i !== idx))}
                      className="sm:col-span-1"
                    >
                      <Trash2 className="h-4 w-4 text-red-500" />
                    </Button>
                  </div>
                ))}
              </div>

              <div className="mt-4 flex items-center justify-between">
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={() => setBomRows([...bomRows, { rawMaterialId: '', qtyPerUnit: '', notes: '' }])}
                >
                  <Plus className="h-3.5 w-3.5" /> Add Raw Material
                </Button>
                <PermissionGate permission={PERMISSIONS.PRODUCT_WRITE}>
                  <Button onClick={() => saveBomMutation.mutate()} disabled={saveBomMutation.isPending}>
                    {saveBomMutation.isPending ? 'Saving BOM...' : 'Save Mix Recipe'}
                  </Button>
                </PermissionGate>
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
                placeholder="Search SKU, name, or dimensions..."
                className="w-full rounded-lg border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm"
              />
            </div>
            <select
              value={categoryFilter}
              onChange={(e) => {
                setCategoryFilter(e.target.value);
                setPage(0);
              }}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">All Categories</option>
              {(categoriesQuery.data ?? []).map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>

          <ServerDataTable
            data={productsQuery.data}
            columns={columns}
            rowKey={(p) => p.id}
            isLoading={productsQuery.isLoading}
            emptyMessage="No products created yet. Add your first cement block SKU."
            onPageChange={setPage}
          />
        </>
      ) : (
        <div className="grid gap-5 lg:grid-cols-3">
          <PermissionGate permission={PERMISSIONS.PRODUCT_WRITE}>
            <Card className="p-5">
              <h2 className="mb-3 text-sm font-semibold text-slate-900">
                {editingCategory ? `Edit Category: ${editingCategory.name}` : 'New Product Category'}
              </h2>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  saveCategoryMutation.mutate();
                }}
                className="space-y-3"
              >
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Category Name *</label>
                  <input required value={catName} onChange={(e) => setCatName(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Description</label>
                  <textarea rows={2} value={catDesc} onChange={(e) => setCatDesc(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <label className="flex items-center gap-2 text-xs text-slate-700">
                  <input type="checkbox" checked={catActive} onChange={(e) => setCatActive(e.target.checked)} /> Active
                </label>
                <div className="flex gap-2">
                  <Button type="submit" disabled={saveCategoryMutation.isPending}>
                    {editingCategory ? 'Update' : 'Create'}
                  </Button>
                  {editingCategory && (
                    <Button
                      variant="secondary"
                      onClick={() => {
                        setEditingCategory(null);
                        setCatName('');
                        setCatDesc('');
                        setCatActive(true);
                      }}
                    >
                      Cancel
                    </Button>
                  )}
                </div>
              </form>
            </Card>
          </PermissionGate>

          <Card className="overflow-hidden lg:col-span-2">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50">
                <tr>
                  <th className="px-4 py-3 text-left text-xs font-semibold uppercase text-slate-500">Name</th>
                  <th className="px-4 py-3 text-left text-xs font-semibold uppercase text-slate-500">Description</th>
                  <th className="px-4 py-3 text-left text-xs font-semibold uppercase text-slate-500">Status</th>
                  <th className="px-4 py-3 text-right text-xs font-semibold uppercase text-slate-500">Edit</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {(categoriesQuery.data ?? []).map((c) => (
                  <tr key={c.id}>
                    <td className="px-4 py-3 font-medium text-slate-900">{c.name}</td>
                    <td className="px-4 py-3 text-slate-600">{c.description ?? '—'}</td>
                    <td className="px-4 py-3">
                      <Badge tone={c.active ? 'success' : 'danger'}>{c.active ? 'Active' : 'Inactive'}</Badge>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <PermissionGate permission={PERMISSIONS.PRODUCT_WRITE}>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => {
                            setEditingCategory(c);
                            setCatName(c.name);
                            setCatDesc(c.description ?? '');
                            setCatActive(c.active);
                          }}
                        >
                          <Pencil className="h-3.5 w-3.5" />
                        </Button>
                      </PermissionGate>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </Card>
        </div>
      )}
    </div>
  );
}
