/** calculează adresele backend-ului folosite de servicii */

const browserWindow = typeof window !== 'undefined' ? window : undefined;

const isLocalAngularRuntime =
  !!browserWindow &&
  (browserWindow.location.hostname === 'localhost' ||
    browserWindow.location.hostname === '127.0.0.1') &&
  (browserWindow.location.port === '4200' ||
    browserWindow.location.port === '9876');
/** expune configurația BACKEND_ORIGIN folosită de aplicație */
export const BACKEND_ORIGIN = isLocalAngularRuntime
  ? 'http://localhost:8080'
  : browserWindow?.location.origin ?? 'http://localhost:8080';
/** expune configurația API_BASE_URL folosită de aplicație */
export const API_BASE_URL = `${BACKEND_ORIGIN}/api`;
/** expune configurația WS_BASE_URL folosită de aplicație */
export const WS_BASE_URL = `${BACKEND_ORIGIN}/ws`;
/** gestionează pasul resolve backend url din fluxul componentei */
export function resolveBackendUrl(path?: string | null): string {
  /** gestionează pasul if din fluxul componentei */
  if (!path) {
    return '';
  }
  /** gestionează pasul if din fluxul componentei */
  if (/^https?:\/\//i.test(path)) {
    return path;
  }

  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  return `${BACKEND_ORIGIN}${normalizedPath}`;
}
