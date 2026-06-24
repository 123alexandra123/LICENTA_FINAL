/** atașează tokenul de autentificare la cererile http */

import { HttpInterceptorFn } from '@angular/common/http';
/** expune configurația authInterceptor folosită de aplicație */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = sessionStorage.getItem('jwtToken');
  /** gestionează pasul if din fluxul componentei */
  if (token) {
    const clonedRequest = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`
      }
    });
    return next(clonedRequest);
  }

  return next(req);
};
