import {
  Blocks,
  Box,
  Building2,
  ClipboardList,
  Factory,
  Layers,
  LayoutDashboard,
  LogOut,
  Package,
  ShoppingCart,
  Users,
  Wrench,
} from 'lucide-react';
import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '@/features/auth/AuthContext';
import { PERMISSIONS, type PermissionCode } from '@/lib/permissions';

interface NavItem {
  to: string;
  label: string;
  icon: typeof LayoutDashboard;
  permission?: PermissionCode;
  phaseBadge?: string;
}

const navItems: NavItem[] = [
  { to: '/', label: 'Stock Dashboard', icon: LayoutDashboard, permission: PERMISSIONS.DASHBOARD_VIEW },
  { to: '/products', label: 'Products & BOM', icon: Box, permission: PERMISSIONS.PRODUCT_READ },
  { to: '/molds', label: 'Molds', icon: Wrench, permission: PERMISSIONS.MOLD_READ },
  { to: '/raw-materials', label: 'Raw Materials', icon: Layers, permission: PERMISSIONS.RAW_MATERIAL_READ },
  { to: '/production', label: 'Production', icon: Factory, permission: PERMISSIONS.PRODUCTION_READ },
  { to: '/inventory', label: 'Finished Goods', icon: Package, permission: PERMISSIONS.INVENTORY_READ },
  { to: '/customers', label: 'Customers', icon: Building2, permission: PERMISSIONS.SALES_READ },
  { to: '/sales', label: 'Sales & Dispatch', icon: ShoppingCart, permission: PERMISSIONS.SALES_READ },
  { to: '/reports', label: 'Stock Reports', icon: ClipboardList, permission: PERMISSIONS.REPORT_STOCK_VIEW },
  { to: '/users', label: 'Users & Roles', icon: Users, permission: PERMISSIONS.USER_READ },
];

export function AppLayout() {
  const { user, plants, selectedPlantId, selectPlant, logout, hasPermission } = useAuth();

  return (
    <div className="flex min-h-screen bg-slate-50">
      <aside className="flex w-64 flex-col border-r border-slate-200 bg-slate-900 text-slate-200">
        <div className="flex h-16 items-center gap-2.5 border-b border-slate-800 px-5">
          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-brand-600 text-white">
            <Blocks className="h-5 w-5" />
          </div>
          <div>
            <div className="text-sm font-bold text-white">CementERP</div>
            <div className="text-[11px] text-slate-400">Stock & Production</div>
          </div>
        </div>

        <nav className="flex-1 space-y-1 p-3">
          {navItems
            .filter((item) => !item.permission || hasPermission(item.permission))
            .map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/'}
                  className={({ isActive }) =>
                    `flex items-center justify-between rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                      isActive
                        ? 'bg-brand-600 text-white'
                        : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                    }`
                  }
                >
                  <span className="flex items-center gap-2.5">
                    <Icon className="h-4 w-4" />
                    {item.label}
                  </span>
                  {item.phaseBadge && (
                    <span className="rounded bg-slate-800 px-1.5 py-0.5 text-[10px] font-semibold text-slate-400">
                      {item.phaseBadge}
                    </span>
                  )}
                </NavLink>
              );
            })}
        </nav>

        <div className="border-t border-slate-800 p-4">
          <div className="mb-2 text-xs text-slate-400">
            Signed in as <strong className="text-slate-200">{user?.fullName}</strong>
          </div>
          <button
            type="button"
            onClick={() => void logout()}
            className="flex w-full items-center justify-center gap-2 rounded-lg bg-slate-800 px-3 py-2 text-xs font-medium text-slate-200 hover:bg-slate-700"
          >
            <LogOut className="h-3.5 w-3.5" /> Sign Out
          </button>
        </div>
      </aside>

      <div className="flex flex-1 flex-col">
        <header className="flex h-16 items-center justify-between border-b border-slate-200 bg-white px-6">
          <div className="flex items-center gap-3">
            <span className="text-xs font-semibold uppercase tracking-wider text-slate-400">Active Plant</span>
            <select
              value={selectedPlantId ?? ''}
              onChange={(e) => selectPlant(Number(e.target.value))}
              className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 focus:border-brand-600 focus:outline-none"
            >
              {plants.map((plant) => (
                <option key={plant.id} value={plant.id}>
                  {plant.code} — {plant.name}
                </option>
              ))}
            </select>
          </div>

          <div className="flex items-center gap-2">
            {user?.roles.map((role) => (
              <span
                key={role}
                className="rounded-full bg-brand-50 px-2.5 py-1 text-xs font-semibold text-brand-700"
              >
                {role}
              </span>
            ))}
          </div>
        </header>

        <main className="flex-1 p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
