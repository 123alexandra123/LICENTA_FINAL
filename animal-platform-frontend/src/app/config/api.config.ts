/** calculeaza adresele backend-ului folosite de servicii */

const browserWindow = typeof window !== 'undefined' ? window : undefined;

const isLocalAngularRuntime =
  !!browserWindow &&
  (browserWindow.location.hostname === 'localhost' ||
    browserWindow.location.hostname === '127.0.0.1') &&
  (browserWindow.location.port === '4200' ||
    browserWindow.location.port === '9876');
/** expune configuratia BACKEND_ORIGIN folosita de aplicatie */
export const BACKEND_ORIGIN = isLocalAngularRuntime
  ? 'http://localhost:8080'
  : browserWindow?.location.origin ?? 'http://localhost:8080';
/** expune configuratia API_BASE_URL folosita de aplicatie */
export const API_BASE_URL = `${BACKEND_ORIGIN}/api`;
/** expune configuratia WS_BASE_URL folosita de aplicatie */
export const WS_BASE_URL = `${BACKEND_ORIGIN}/ws`;
/**
 * gestioneaza pasul resolve backend url din fluxul componentei
 *
 * @param path calea care trebuie transformata in adresa de backend
 * @return adresa pregatita pentru afisare in interfata
 */
export function resolveBackendUrl(path?: string | null): string {
  /** gestioneaza pasul if din fluxul componentei */
  if (!path) {
    return '';
  }
  /** gestioneaza pasul if din fluxul componentei */
  if (/^https?:\/\//i.test(path)) {
    return path;
  }

  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  return `${BACKEND_ORIGIN}${normalizedPath}`;
}
