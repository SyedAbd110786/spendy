import axios from 'axios';

/**
 * SPENDY API client. Same-origin /api contract: the token lives in memory,
 * the refresh token in the __Host-spendy_rt httpOnly cookie, and the CSRF
 * token travels in the X-CSRF-Token header on refresh calls.
 */
export const authStore = {
  accessToken: null,
  csrfToken: null,
  user: null,
};

export const http = axios.create({ baseURL: '/api' });

let refreshing = null;

async function refreshSession() {
  if (!refreshing) {
    refreshing = http
      .post('/auth/refresh', null, {
        headers: authStore.csrfToken ? { 'X-CSRF-Token': authStore.csrfToken } : {},
      })
      .then((res) => {
        authStore.accessToken = res.data.data.accessToken;
        authStore.csrfToken = res.data.data.csrfToken;
        authStore.user = res.data.data.user;
        return authStore.accessToken;
      })
      .finally(() => {
        refreshing = null;
      });
  }
  return refreshing;
}

http.interceptors.request.use((config) => {
  if (authStore.accessToken) {
    config.headers.Authorization = `Bearer ${authStore.accessToken}`;
  }
  return config;
});

http.interceptors.response.use(
  (res) => res,
  async (error) => {
    const original = error.config;
    const status = error.response?.status;
    const code = error.response?.data?.code;
    const canRefresh = original && !original._retried
      && status === 401 && !original.url.includes('/auth/login')
      && !original.url.includes('/auth/register')
      && !original.url.includes('/auth/refresh')
      && !original.url.includes('/auth/recovery');
    if (canRefresh) {
      try {
        await refreshSession();
        original._retried = true;
        return http(original);
      } catch (e) {
        authStore.accessToken = null;
      }
    }
    return Promise.reject(error);
  }
);

/** Normalized error for screens: { status, code, message, fieldErrors } */
export function apiError(err) {
  const d = err.response?.data;
  return {
    status: d?.status ?? err.response?.status ?? 0,
    code: d?.code ?? 'NETWORK',
    message: d?.message ?? 'Cannot reach the server — check your connection',
    fieldErrors: d?.fieldErrors ?? {},
  };
}

export async function apiGet(url) {
  const res = await http.get(url);
  return res.data;
}

export async function apiPost(url, body) {
  const res = await http.post(url, body ?? {});
  return res.data;
}

export async function apiPut(url, body) {
  const res = await http.put(url, body ?? {});
  return res.data;
}

export async function apiDelete(url) {
  const res = await http.delete(url);
  return res.data;
}
