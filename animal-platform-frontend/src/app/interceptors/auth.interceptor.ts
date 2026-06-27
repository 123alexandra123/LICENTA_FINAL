/** ataseaza tokenul de autentificare la cererile http */

import { HttpInterceptorFn } from '@angular/common/http';
/**
 * expune configuratia authInterceptor folosita de aplicatie
 *
 * @param req cererea HTTP care trebuie verificata inainte de trimitere
 * @param next functia care trimite cererea mai departe dupa interceptor
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = sessionStorage.getItem('jwtToken');
  /** gestioneaza pasul if din fluxul componentei */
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
