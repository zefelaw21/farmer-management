const BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');
const TOKEN_STORAGE_KEY = 'agrifin_jwt_token';

export function resolveAssetUrl(path) {
  if (!path) return '';
  if (path.startsWith('http://') || path.startsWith('https://') || path.startsWith('data:')) {
    return path;
  }
  return path.startsWith('/') ? `${BASE_URL}${path}` : `${BASE_URL}/${path}`;
}

let unauthorizedHandler = null;

export function setUnauthorizedHandler(fn) {
  unauthorizedHandler = fn;
}

export function getStoredToken() {
  return localStorage.getItem(TOKEN_STORAGE_KEY);
}

export function setStoredToken(token) {
  if (token) {
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
  }
}

export class ApiError extends Error {
  constructor(message, { status = 0, validationErrors = null, path = '', isNetworkError = false } = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.validationErrors = validationErrors;
    this.path = path;
    this.isNetworkError = isNetworkError;
  }
}

export async function apiRequest(path, { method = 'GET', body = undefined, skipAuth = false, suppressAuthRedirect = false } = {}) {
  const headers = {
    Accept: 'application/json',
  };
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  const token = getStoredToken();
  if (!skipAuth && token) {
    headers.Authorization = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(`${BASE_URL}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError('Network connection unavailable. Please check your internet or server connection.', {
      status: 0,
      path,
      isNetworkError: true,
    });
  }

  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get('content-type') || '';
  const data = contentType.includes('application/json')
    ? await response.json().catch(() => null)
    : await response.text().catch(() => null);

  if (!response.ok) {
    if (response.status === 401 && !suppressAuthRedirect && unauthorizedHandler) {
      unauthorizedHandler();
    }
    const message = (data && typeof data === 'object' && data.message)
      ? data.message
      : (typeof data === 'string' && data) || `Request failed with status ${response.status}`;
    const validationErrors = (data && typeof data === 'object' && data.validationErrors) ? data.validationErrors : null;
    throw new ApiError(message, {
      status: response.status,
      validationErrors,
      path: (data && data.path) || path,
    });
  }

  return data;
}

export async function uploadFile(file) {
  const formData = new FormData();
  formData.append('file', file);
  const headers = { Accept: 'application/json' };
  const token = getStoredToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  let response;
  try {
    response = await fetch(`${BASE_URL}/api/files/upload`, {
      method: 'POST',
      headers,
      body: formData,
    });
  } catch {
    throw new ApiError('Network connection unavailable during upload.', { status: 0, isNetworkError: true });
  }
  const contentType = response.headers.get('content-type') || '';
  const data = contentType.includes('application/json')
    ? await response.json().catch(() => null)
    : await response.text().catch(() => null);
  if (!response.ok) {
    if (response.status === 401 && unauthorizedHandler) {
      unauthorizedHandler();
    }
    const message = (data && typeof data === 'object' && data.message)
      ? data.message
      : (typeof data === 'string' && data) || `Upload failed (${response.status})`;
    const validationErrors = (data && typeof data === 'object' && data.validationErrors) ? data.validationErrors : null;
    throw new ApiError(message, {
      status: response.status,
      validationErrors,
      path: (data && typeof data === 'object' && data.path) || '/api/files/upload',
    });
  }
  return data;
}
