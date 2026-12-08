import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { setAccessToken, setActivePlantId, setUnauthorizedHandler } from '@/lib/axios';
import { queryClient } from '@/lib/queryClient';
import type { PermissionCode } from '@/lib/permissions';
import type { PlantDto, UserProfile } from '@/types/api';
import { authApi, type LoginPayload } from './authApi';

interface AuthContextValue {
  user: UserProfile | null;
  plants: PlantDto[];
  selectedPlantId: number | null;
  isInitializing: boolean;
  isAuthenticated: boolean;
  login: (payload: LoginPayload) => Promise<void>;
  logout: () => Promise<void>;
  selectPlant: (plantId: number) => void;
  hasPermission: (permission: PermissionCode | string) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [plants, setPlants] = useState<PlantDto[]>([]);
  const [selectedPlantId, setSelectedPlantId] = useState<number | null>(null);
  const [isInitializing, setIsInitializing] = useState(true);

  const clearSession = useCallback(() => {
    setAccessToken(null);
    setActivePlantId(null);
    setUser(null);
    setPlants([]);
    setSelectedPlantId(null);
    queryClient.clear();
  }, []);

  const hydratePlantContext = useCallback(async (profile: UserProfile) => {
    setSelectedPlantId(profile.plantId);
    setActivePlantId(profile.plantId);
    try {
      const activePlants = await authApi.listPlants();
      setPlants(activePlants);
    } catch {
      setPlants([
        {
          id: profile.plantId,
          code: profile.plantCode,
          name: profile.plantName,
          location: null,
          active: true,
        },
      ]);
    }
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(clearSession);
  }, [clearSession]);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const refreshed = await authApi.refresh();
        if (!active) return;
        setAccessToken(refreshed.accessToken);
        setUser(refreshed.user);
        await hydratePlantContext(refreshed.user);
      } catch {
        if (active) {
          clearSession();
        }
      } finally {
        if (active) {
          setIsInitializing(false);
        }
      }
    })();
    return () => {
      active = false;
    };
  }, [clearSession, hydratePlantContext]);

  const login = useCallback(
    async (payload: LoginPayload) => {
      const response = await authApi.login(payload);
      setAccessToken(response.accessToken);
      setUser(response.user);
      await hydratePlantContext(response.user);
    },
    [hydratePlantContext],
  );

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } finally {
      clearSession();
    }
  }, [clearSession]);

  const selectPlant = useCallback((plantId: number) => {
    setSelectedPlantId(plantId);
    setActivePlantId(plantId);
    queryClient.invalidateQueries();
  }, []);

  const hasPermission = useCallback(
    (permission: PermissionCode | string) => {
      return user?.permissions.includes(permission) ?? false;
    },
    [user],
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      plants,
      selectedPlantId,
      isInitializing,
      isAuthenticated: Boolean(user),
      login,
      logout,
      selectPlant,
      hasPermission,
    }),
    [user, plants, selectedPlantId, isInitializing, login, logout, selectPlant, hasPermission],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
