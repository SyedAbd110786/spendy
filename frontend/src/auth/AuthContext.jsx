import { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { authStore, apiPost, apiError } from '../lib/api.js';

const AuthContext = createContext(null);

/** Holds the access token in memory and the current user; drives protected routes. */
export function AuthProvider({ children }) {
  const [ready, setReady] = useState(false);
  const [user, setUser] = useState(null);

  useEffect(() => {
    // Try a silent refresh on first load (works when the cookie is still alive).
    (async () => {
      try {
        const body = await apiPost('/auth/refresh');
        authStore.accessToken = body.data.accessToken;
        authStore.csrfToken = body.data.csrfToken;
        authStore.user = body.data.user;
        setUser(body.data.user);
      } catch (e) {
        /* not signed in */
      }
      setReady(true);
    })();
  }, []);

  const value = useMemo(() => ({
    user,
    ready,
    async login(email, password) {
      // login/refresh/recovery respond {data: token}; register wraps in {token, recoveryCodes}
      const body = await apiPost('/auth/login', { email, password });
      authStore.accessToken = body.data.accessToken;
      authStore.csrfToken = body.data.csrfToken;
      authStore.user = body.data.user;
      setUser(body.data.user);
      return body.data;
    },
    async register(payload) {
      const body = await apiPost('/auth/register', payload);
      authStore.accessToken = body.data.token.accessToken;
      authStore.csrfToken = body.data.token.csrfToken;
      authStore.user = body.data.token.user;
      setUser(body.data.token.user);
      return body.data;
    },
    async logout() {
      try { await apiPost('/auth/logout'); } catch (e) { /* cookie may be gone */ }
      authStore.accessToken = null;
      authStore.csrfToken = null;
      authStore.user = null;
      setUser(null);
    },
    async refresh() {
      const body = await apiPost('/auth/refresh');
      authStore.accessToken = body.data.accessToken;
      authStore.csrfToken = body.data.csrfToken;
      authStore.user = body.data.user;
      setUser(body.data.user);
      return body.data;
    },
    setUser,
    errorOf: apiError,
  }), [user, ready]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
