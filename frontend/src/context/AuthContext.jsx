import { createContext, useCallback, useEffect, useState } from 'react';
import { authService } from '../services/authService';

export const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('eventease_token'));
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('eventease_user');
    try {
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState(() => Boolean(localStorage.getItem('eventease_token')));

  const persistAuth = useCallback((authPayload) => {
    localStorage.setItem('eventease_token', authPayload.token);
    localStorage.setItem('eventease_user', JSON.stringify(authPayload.user));
    setToken(authPayload.token);
    setUser(authPayload.user);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem('eventease_token');
    localStorage.removeItem('eventease_user');
    setToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    let active = true;
    if (!token) {
      setLoading(false);
      return;
    }
    authService
      .me()
      .then((profile) => {
        if (active) {
          setUser(profile);
          localStorage.setItem('eventease_user', JSON.stringify(profile));
        }
      })
      .catch(() => {
        if (active) logout();
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [token, logout]);

  const login = useCallback(
    async (credentials) => {
      const authPayload = await authService.login(credentials);
      persistAuth(authPayload);
      return authPayload;
    },
    [persistAuth]
  );

  const register = useCallback(
    async (payload) => {
      const authPayload = await authService.register(payload);
      persistAuth(authPayload);
      return authPayload;
    },
    [persistAuth]
  );

  return (
    <AuthContext.Provider
      value={{
        token,
        user,
        loading,
        isAuthenticated: Boolean(token && user),
        login,
        register,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
