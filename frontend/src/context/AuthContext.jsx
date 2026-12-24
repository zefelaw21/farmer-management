import { useCallback, useEffect, useMemo, useState } from 'react';
import { AuthContext } from './contextObjects';
import { authApi, bankApi } from '../services/api';
import { getStoredToken, setStoredToken, setUnauthorizedHandler } from '../services/apiClient';
import { useLanguage, useToast } from '../hooks/useApp';

const USER_CACHE_KEY = 'agrifin_cached_user';
const OFFICER_CACHE_KEY = 'agrifin_cached_officer';

function readCachedJson(key) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function writeCachedJson(key, value) {
  if (value) {
    localStorage.setItem(key, JSON.stringify(value));
  } else {
    localStorage.removeItem(key);
  }
}

export function AuthProvider({ children }) {
  const { t } = useLanguage();
  const toast = useToast();
  const [user, setUser] = useState(null);
  const [officerProfile, setOfficerProfile] = useState(null);
  const [initializing, setInitializing] = useState(() => Boolean(getStoredToken()));

  const clearSession = useCallback(() => {
    setStoredToken(null);
    writeCachedJson(USER_CACHE_KEY, null);
    writeCachedJson(OFFICER_CACHE_KEY, null);
    setUser(null);
    setOfficerProfile(null);
  }, []);

  const loadBankProfileIfOfficer = useCallback(async (profile) => {
    const roles = profile?.roles || [];
    if (roles.includes('BANK_SUPER_OFFICER') || roles.includes('BANK_SUB_OFFICER')) {
      try {
        const bp = await bankApi.myOfficerProfile();
        setOfficerProfile(bp);
        writeCachedJson(OFFICER_CACHE_KEY, bp);
      } catch (err) {
        if (err?.isNetworkError) {
          setOfficerProfile(readCachedJson(OFFICER_CACHE_KEY));
        } else {
          setOfficerProfile(null);
          writeCachedJson(OFFICER_CACHE_KEY, null);
        }
      }
    } else {
      setOfficerProfile(null);
      writeCachedJson(OFFICER_CACHE_KEY, null);
    }
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      clearSession();
      toast.warning(t('sessionExpired'));
    });
    return () => setUnauthorizedHandler(null);
  }, [clearSession, t, toast]);

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      return;
    }
    let active = true;
    authApi.me()
      .then(async (profile) => {
        if (!active) return;
        setUser(profile);
        writeCachedJson(USER_CACHE_KEY, profile);
        await loadBankProfileIfOfficer(profile);
      })
      .catch((err) => {
        if (!active) return;
        // If the user opened the app offline, keep their last cached login session.
        const cachedUser = err?.isNetworkError ? readCachedJson(USER_CACHE_KEY) : null;
        if (cachedUser) {
          setUser(cachedUser);
          setOfficerProfile(readCachedJson(OFFICER_CACHE_KEY));
        } else {
          clearSession();
        }
      })
      .finally(() => {
        if (active) setInitializing(false);
      });
    return () => {
      active = false;
    };
  }, [clearSession, loadBankProfileIfOfficer]);

  const login = useCallback(async (username, password) => {
    const res = await authApi.login({ username, password });
    setStoredToken(res.accessToken);
    setUser(res);
    writeCachedJson(USER_CACHE_KEY, res);
    await loadBankProfileIfOfficer(res);
    return res;
  }, [loadBankProfileIfOfficer]);

  const logout = useCallback(() => {
    clearSession();
  }, [clearSession]);

  const updateProfile = useCallback(async (body) => {
    const res = await authApi.updateProfile(body);
    if (res.accessToken) {
      setStoredToken(res.accessToken);
    }
    setUser(res);
    writeCachedJson(USER_CACHE_KEY, res);
    return res;
  }, []);

  const roles = useMemo(() => user?.roles || [], [user]);

  const hasRole = useCallback((role) => roles.includes(role), [roles]);

  const hasAnyRole = useCallback((...allowed) => allowed.some((r) => roles.includes(r)), [roles]);

  const value = useMemo(() => ({
    user,
    officerProfile,
    roles,
    initializing,
    isAuthenticated: Boolean(user),
    login,
    logout,
    updateProfile,
    hasRole,
    hasAnyRole,
  }), [user, officerProfile, roles, initializing, login, logout, updateProfile, hasRole, hasAnyRole]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
