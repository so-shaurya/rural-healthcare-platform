const baseUrl = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');

export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
  ) {
    super(message);
  }
}

export const tokenStore = {
  get: () => sessionStorage.getItem('sih_access_token'),
  set: (value: string) => sessionStorage.setItem('sih_access_token', value),
  clear: () => sessionStorage.removeItem('sih_access_token'),
};

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = tokenStore.get();
  let response: Response;

  try {
    response = await fetch(`${baseUrl}${path}`, {
      ...options,
      headers: {
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...options.headers,
      },
    });
  } catch {
    throw new ApiError(0, 'Unable to reach the backend service. Please confirm the API server is running.');
  }

  if (response.status === 401 && !path.startsWith('/api/auth/login') && !path.startsWith('/api/auth/register')) {
    tokenStore.clear();
    window.dispatchEvent(new Event('sih:unauthorized'));
  }

  if (!response.ok) {
    const data = (await response.json().catch(() => null)) as
      | { error?: string; message?: string; details?: Record<string, string> }
      | null;
    const validation =
      data?.details && typeof data.details === 'object'
        ? Object.entries(data.details)
            .map(([field, msg]) => `${field}: ${msg}`)
            .join(', ')
        : '';
    const message =
      validation ||
      data?.error ||
      data?.message ||
      (response.status === 403
        ? 'You do not have permission to perform this action.'
        : response.status === 503
          ? 'A dependent clinical service is currently unavailable.'
          : `Request failed (${response.status})`);
    throw new ApiError(response.status, message);
  }

  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

export function buildQuery(params: Record<string, string | number | undefined | null>): string {
  const sp = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && String(v).trim() !== '') {
      sp.set(k, String(v));
    }
  });
  const q = sp.toString();
  return q ? `?${q}` : '';
}
