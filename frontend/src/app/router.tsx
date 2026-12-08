import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppLayout } from '@/app/layout/AppLayout';
import { ProtectedRoute } from '@/components/auth/ProtectedRoute';
import { UsersPage } from '@/features/admin/UsersPage';
import { LoginPage } from '@/features/auth/LoginPage';
import { DashboardPage } from '@/features/dashboard/DashboardPage';
import { FinishedGoodsPage } from '@/features/inventory/FinishedGoodsPage';
import { MoldsPage } from '@/features/molds/MoldsPage';
import { ProductionPage } from '@/features/production/ProductionPage';
import { ProductsPage } from '@/features/products/ProductsPage';
import { RawMaterialsPage } from '@/features/raw-materials/RawMaterialsPage';
import { StockReportsPage } from '@/features/reports/StockReportsPage';
import { CustomersPage } from '@/features/sales/CustomersPage';
import { SalesPage } from '@/features/sales/SalesPage';
import { PERMISSIONS } from '@/lib/permissions';

export function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />

        <Route
          path="/"
          element={
            <ProtectedRoute>
              <AppLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<DashboardPage />} />
          <Route
            path="products"
            element={
              <ProtectedRoute requiredPermission={PERMISSIONS.PRODUCT_READ}>
                <ProductsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="molds"
            element={
              <ProtectedRoute requiredPermission={PERMISSIONS.MOLD_READ}>
                <MoldsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="raw-materials"
            element={
              <ProtectedRoute requiredPermission={PERMISSIONS.RAW_MATERIAL_READ}>
                <RawMaterialsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="production"
            element={
              <ProtectedRoute requiredPermission={PERMISSIONS.PRODUCTION_READ}>
                <ProductionPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="inventory"
            element={
              <ProtectedRoute requiredPermission={PERMISSIONS.INVENTORY_READ}>
                <FinishedGoodsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="customers"
            element={
              <ProtectedRoute requiredPermission={PERMISSIONS.SALES_READ}>
                <CustomersPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="sales"
            element={
              <ProtectedRoute requiredPermission={PERMISSIONS.SALES_READ}>
                <SalesPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="reports"
            element={
              <ProtectedRoute requiredPermission={PERMISSIONS.REPORT_STOCK_VIEW}>
                <StockReportsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="users"
            element={
              <ProtectedRoute requiredPermission={PERMISSIONS.USER_READ}>
                <UsersPage />
              </ProtectedRoute>
            }
          />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
