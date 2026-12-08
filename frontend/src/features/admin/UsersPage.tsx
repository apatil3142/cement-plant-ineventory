import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Plus, Search } from 'lucide-react';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { PermissionGate } from '@/components/auth/ProtectedRoute';
import { ServerDataTable, type ColumnDef } from '@/components/data-table/ServerDataTable';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { useAuth } from '@/features/auth/AuthContext';
import { extractErrorMessage } from '@/lib/axios';
import { PERMISSIONS } from '@/lib/permissions';
import type { UserProfile } from '@/types/api';
import { usersApi } from './usersApi';

const createUserSchema = z.object({
  username: z.string().min(3, 'At least 3 characters'),
  email: z.string().email('Valid email required'),
  fullName: z.string().min(2, 'Full name required'),
  password: z.string().min(8, 'Minimum 8 characters'),
  role: z.string().min(1, 'Select a role'),
});

type CreateUserForm = z.infer<typeof createUserSchema>;

export function UsersPage() {
  const { selectedPlantId } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const usersQuery = useQuery({
    queryKey: ['users', page, search],
    queryFn: () => usersApi.list({ page, size: 15, search: search || undefined }),
  });

  const rolesQuery = useQuery({
    queryKey: ['roles'],
    queryFn: () => usersApi.roles(),
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<CreateUserForm>({
    resolver: zodResolver(createUserSchema),
    defaultValues: { role: 'PRODUCTION_STAFF' },
  });

  const createMutation = useMutation({
    mutationFn: (values: CreateUserForm) =>
      usersApi.create({
        username: values.username,
        email: values.email,
        fullName: values.fullName,
        password: values.password,
        plantId: selectedPlantId ?? 1,
        roles: [values.role],
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['users'] });
      reset();
      setShowCreate(false);
      setFormError(null);
    },
    onError: (err) => setFormError(extractErrorMessage(err, 'Failed to create user')),
  });

  const columns: ColumnDef<UserProfile>[] = [
    { key: 'username', header: 'Username', render: (u) => <span className="font-medium text-slate-900">{u.username}</span> },
    { key: 'fullName', header: 'Full Name', render: (u) => u.fullName },
    { key: 'email', header: 'Email', render: (u) => u.email },
    { key: 'plant', header: 'Plant', render: (u) => `${u.plantCode} (${u.plantName})` },
    {
      key: 'roles',
      header: 'Roles',
      render: (u) => (
        <div className="flex flex-wrap gap-1">
          {u.roles.map((r) => (
            <Badge key={r} tone="info">
              {r}
            </Badge>
          ))}
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: (u) => <Badge tone={u.active ? 'success' : 'danger'}>{u.active ? 'Active' : 'Inactive'}</Badge>,
    },
  ];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Users & Roles</h1>
          <p className="text-sm text-slate-500">Manage plant operators, managers, and role-based permissions.</p>
        </div>
        <PermissionGate permission={PERMISSIONS.USER_WRITE}>
          <Button onClick={() => setShowCreate((prev) => !prev)}>
            <Plus className="h-4 w-4" /> {showCreate ? 'Close Form' : 'New User'}
          </Button>
        </PermissionGate>
      </div>

      {showCreate && (
        <Card className="p-5">
          <h2 className="mb-4 text-sm font-semibold text-slate-900">Create Plant User</h2>
          {formError && (
            <div className="mb-3 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
              {formError}
            </div>
          )}
          <form
            onSubmit={handleSubmit((vals) => createMutation.mutate(vals))}
            className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
          >
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Username</label>
              <input
                {...register('username')}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                placeholder="yard_staff_1"
              />
              {errors.username && <p className="mt-1 text-xs text-red-600">{errors.username.message}</p>}
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Full Name</label>
              <input
                {...register('fullName')}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                placeholder="Ramesh Patil"
              />
              {errors.fullName && <p className="mt-1 text-xs text-red-600">{errors.fullName.message}</p>}
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Email</label>
              <input
                {...register('email')}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                placeholder="ramesh@plant.local"
              />
              {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email.message}</p>}
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Temporary Password</label>
              <input
                {...register('password')}
                type="password"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                placeholder="Min 8 characters"
              />
              {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password.message}</p>}
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Role</label>
              <select {...register('role')} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                {(rolesQuery.data ?? []).map((role) => (
                  <option key={role.id} value={role.name}>
                    {role.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="flex items-end">
              <Button type="submit" disabled={createMutation.isPending}>
                {createMutation.isPending ? 'Creating...' : 'Create User'}
              </Button>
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
          placeholder="Search username, name, or email..."
          className="w-full rounded-lg border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm focus:border-brand-600 focus:outline-none"
        />
      </div>

      <ServerDataTable
        data={usersQuery.data}
        columns={columns}
        rowKey={(u) => u.id}
        isLoading={usersQuery.isLoading}
        onPageChange={setPage}
      />
    </div>
  );
}
