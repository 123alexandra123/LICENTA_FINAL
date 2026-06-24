/** protejează rutele în funcție de autentificare și rol */

import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { CanActivateFn } from '@angular/router';
/** expune configurația authGuard folosită de aplicație */
export const authGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);


  const token = sessionStorage.getItem('jwtToken');
  const currentUser = sessionStorage.getItem('currentUser');
  /** gestionează pasul if din fluxul componentei */
  if (token && currentUser) {
    return true;
  }


  router.navigate(['/login']);
  return false;
};
/** expune configurația loginGuard folosită de aplicație */
export const loginGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);


  const token = sessionStorage.getItem('jwtToken');
  const currentUser = sessionStorage.getItem('currentUser');
  /** gestionează pasul if din fluxul componentei */
  if (token && currentUser) {
    router.navigate(['/main-page']);
    return false;
  }

  return true;
};
/** expune configurația adminGuard folosită de aplicație */
export const adminGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);
  const currentUser = sessionStorage.getItem('currentUser');
  /** gestionează pasul if din fluxul componentei */
  if (!currentUser) {
    router.navigate(['/login']);
    return false;
  }

  try {
    const user = JSON.parse(currentUser);
    const role = user?.role?.toUpperCase();
    if (role === 'ADMIN') {
      return true;
    }
  } catch {

  }

  router.navigate(['/main-page']);
  return false;
};
/** expune configurația vetStaffGuard folosită de aplicație */
export const vetStaffGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);
  const currentUser = sessionStorage.getItem('currentUser');
  /** gestionează pasul if din fluxul componentei */
  if (!currentUser) {
    router.navigate(['/login']);
    return false;
  }

  try {
    const user = JSON.parse(currentUser);
    const role = user?.role?.toUpperCase();
    if (role === 'ADMIN' || role === 'VET') {
      return true;
    }
  } catch {

  }

  router.navigate(['/main-page']);
  return false;
};
