import { useCallback, useEffect, useState } from 'react';

export class ApiError extends Error {
  constructor(status, message, fields = {}) {
    super(message);
    this.status = status;
    this.fields = fields;
  }
}

const csrfToken = () => document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)?.[1];

async function request(method, path, body) {
  const options = { method, headers: {} };
  if (method !== 'GET') {
    // The server hands out the token with any response: ask once if we have none yet.
    if (!csrfToken()) await fetch('/api/auth/me');
    options.headers['X-XSRF-TOKEN'] = decodeURIComponent(csrfToken() ?? '');
  }
  if (body instanceof URLSearchParams) {
    options.body = body;
  } else if (body !== undefined) {
    options.headers['Content-Type'] = 'application/json';
    options.body = JSON.stringify(body);
  }

  let response;
  try {
    response = await fetch(path, options);
  } catch {
    throw new ApiError(0, 'Connessione assente. Controlla la rete e riprova.');
  }
  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    // Not JSON: a proxy error page. The status is all we need.
  }
  if (!response.ok) {
    throw new ApiError(response.status, data?.detail ?? 'Qualcosa non ha funzionato. Riprova tra poco.', data?.fields);
  }
  return data;
}

export const api = {
  get: (path, params) => {
    const given = Object.entries(params ?? {}).filter(([, value]) => value != null && value !== '');
    return request('GET', given.length ? `${path}?${new URLSearchParams(given)}` : path);
  },
  post: (path, body) => request('POST', path, body),
  put: (path, body) => request('PUT', path, body),
  delete: (path) => request('DELETE', path),
};

/** Loads data and reloads it when the path or the parameters change; late answers are ignored. */
export function useApi(path, params) {
  const key = path && JSON.stringify([path, params]);
  const [state, setState] = useState({ data: null, error: null, key: null });
  const [version, setVersion] = useState(0);

  useEffect(() => {
    if (!key) return undefined;
    let current = true;
    const [url, query] = JSON.parse(key);
    api.get(url, query).then(
      (data) => current && setState({ data, error: null, key }),
      (error) => current && setState({ data: null, error, key }),
    );
    return () => { current = false; };
  }, [key, version]);

  const reload = useCallback(() => setVersion((v) => v + 1), []);
  return { data: state.data, error: state.error, loading: Boolean(key) && state.key !== key, reload };
}
