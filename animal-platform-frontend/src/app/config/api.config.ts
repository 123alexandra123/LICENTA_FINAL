const browserWindow = typeof window !== 'undefined' ? window : undefined;

const isLocalAngularRuntime =
  !!browserWindow &&
  (browserWindow.location.hostname === 'localhost' ||
    browserWindow.location.hostname === '127.0.0.1') &&
  (browserWindow.location.port === '4200' ||
    browserWindow.location.port === '9876');

export const BACKEND_ORIGIN = isLocalAngularRuntime
  ? 'http://localhost:8080'
  : browserWindow?.location.origin ?? 'http://localhost:8080';

export const API_BASE_URL = `${BACKEND_ORIGIN}/api`;
export const WS_BASE_URL = `${BACKEND_ORIGIN}/ws`;

export function resolveBackendUrl(path?: string | null): string {
  if (!path) {
    return '';
  }

  if (/^https?:\/\//i.test(path)) {
    return path;
  }

  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  return `${BACKEND_ORIGIN}${normalizedPath}`;
}
