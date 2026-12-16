import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { apiRequest } from './api';
import type { AuthSession, UserProfile } from '../types/api';

interface AuthContextValue {
  ready: boolean;
  authenticated: boolean;
  profile: UserProfile | null;
  login: () => void;
  register: () => void;
  logout: () => Promise<void>;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [ready, setReady] = useState(false);
  const [authenticated, setAuthenticated] = useState(false);
  const [profile, setProfile] = useState<UserProfile | null>(null);

  const refreshProfile = useCallback(async () => {
    try {
      const session = await apiRequest<AuthSession>('/api/v1/auth/session');
      setAuthenticated(session.authenticated);
      setProfile(session.user);
    } catch (err) {
      console.error('Failed to read BFF auth session:', err);
      setAuthenticated(false);
      setProfile(null);
    }
  }, []);

  useEffect(() => {
    let mounted = true;
    void refreshProfile().finally(() => {
      if (mounted) setReady(true);
    });
    return () => {
      mounted = false;
    };
  }, [refreshProfile]);

  const login = useCallback(() => {
    const returnTo = encodeURIComponent(window.location.pathname + window.location.search);
    window.location.assign(`/api/v1/auth/login?returnTo=${returnTo}`);
  }, []);

  const register = useCallback(() => {
    const returnTo = encodeURIComponent(window.location.pathname + window.location.search);
    window.location.assign(`/api/v1/auth/register?returnTo=${returnTo}`);
  }, []);

  const logout = useCallback(async () => {
    try {
      const res = await apiRequest<{ logoutUrl?: string }>('/api/v1/auth/logout', {
        method: 'POST',
      });
      setAuthenticated(false);
      setProfile(null);
      if (res.logoutUrl) {
        window.location.assign(res.logoutUrl);
      }
    } catch (err) {
      console.error('Logout error:', err);
      setAuthenticated(false);
      setProfile(null);
    }
  }, []);

  return (
    <AuthContext.Provider
      value={{ ready, authenticated, profile, login, register, logout, refreshProfile }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
