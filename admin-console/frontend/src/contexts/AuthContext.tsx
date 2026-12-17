import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { authApi } from '@/api/auth.api';
import type { AuthUser, Permission, Role } from '@/types';

interface AuthContextValue {
  user: AuthUser | null;
  initializing: boolean;
  /** The manager: accounts and studio settings. For everything else ask {@link can} */
  isAdmin: boolean;
  can: (permission: Permission) => boolean;
  login: (email: string, password: string) => Promise<void>;
  loginAsDemo: (role: Role) => Promise<void>;
  logout: () => void;
  /** After a password change, e.g. to clear mustChangePassword */
  setUser: (user: AuthUser) => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [initializing, setInitializing] = useState(true);

  useEffect(() => {
    authApi.me().then(setUser).finally(() => setInitializing(false));
  }, []);

  const login = useCallback(async (email: string, password: string) => setUser(await authApi.login(email, password)), []);
  const loginAsDemo = useCallback(async (role: Role) => setUser(await authApi.loginAsDemo(role)), []);
  const logout = useCallback(() => {
    authApi.logout();
    setUser(null);
  }, []);

  const can = useCallback((permission: Permission) => !!user?.permissions.includes(permission), [user]);

  return (
    <AuthContext.Provider value={{ user, initializing, isAdmin: user?.role === 'ROLE_ADMIN', can, login, loginAsDemo, logout, setUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
