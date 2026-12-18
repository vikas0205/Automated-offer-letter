import axios from 'axios';

export const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'
).replace(/\/+$/, '');

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('nc_access_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let refreshingPromise: Promise<string | null> | null = null;

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config;
    if (error.response?.status === 401 && !original?._retry && !original?.url?.includes('/auth/')) {
      original._retry = true;
      const refreshToken = localStorage.getItem('nc_refresh_token');
      if (refreshToken) {
        try {
          if (!refreshingPromise) {
            refreshingPromise = axios
              .post(`${API_BASE_URL}/auth/refresh`, { refreshToken })
              .then((res) => {
                const { accessToken, refreshToken: newRef } = res.data.data;
                localStorage.setItem('nc_access_token', accessToken);
                localStorage.setItem('nc_refresh_token', newRef);
                return accessToken as string;
              })
              .catch(() => {
                localStorage.removeItem('nc_access_token');
                localStorage.removeItem('nc_refresh_token');
                return null;
              })
              .finally(() => {
                refreshingPromise = null;
              });
          }
          const newAccess = await refreshingPromise;
          if (newAccess) {
            original.headers.Authorization = `Bearer ${newAccess}`;
            return apiClient(original);
          }
        } catch {
          // fall through
        }
      }
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export function getErrorMessage(err: any): string {
  return (
    err?.response?.data?.message ||
    err?.message ||
    'An unexpected error occurred'
  );
}
