// Thin wrapper around fetch: JSON in/out, session cookie, readable errors.

export class ApiError extends Error {
  constructor(message, status, fieldErrors) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors || null;
  }
}

let unauthorizedHandler = () => {};
export function onUnauthorized(handler) {
  unauthorizedHandler = handler;
}

async function request(method, url, body) {
  const options = { method, credentials: 'same-origin', headers: { Accept: 'application/json' } };
  if (body !== undefined) {
    options.headers['Content-Type'] = 'application/json';
    options.body = JSON.stringify(body);
  }
  let response;
  try {
    response = await fetch(url, options);
  } catch (e) {
    throw new ApiError('Cannot reach the server. Check that CampusPulse is running.', 0);
  }
  if (response.status === 401 && !url.startsWith('/api/auth/login') && !url.startsWith('/api/auth/me')) {
    unauthorizedHandler();
    throw new ApiError('Your session has expired. Please sign in again.', 401);
  }
  if (response.status === 204) return null;
  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch (e) {
    data = null;
  }
  if (!response.ok) {
    throw new ApiError((data && data.message) || `Request failed (${response.status})`, response.status, data && data.fieldErrors);
  }
  return data;
}

export const api = {
  get: (url) => request('GET', url),
  post: (url, body) => request('POST', url, body === undefined ? {} : body),
  put: (url, body) => request('PUT', url, body),
  patch: (url, body) => request('PATCH', url, body),
  del: (url) => request('DELETE', url),

  async download(url, filename) {
    let response;
    try {
      response = await fetch(url, { credentials: 'same-origin' });
    } catch (e) {
      throw new ApiError('Cannot reach the server. Check that CampusPulse is running.', 0);
    }
    if (!response.ok) {
      if (response.status === 401) unauthorizedHandler();
      throw new ApiError(`Download failed (${response.status})`, response.status);
    }
    const blob = await response.blob();
    const link = document.createElement('a');
    const href = URL.createObjectURL(blob);
    link.href = href;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(href), 1500);
  },
};
