/** protejeaza rutele in functie de autentificare si rol */

import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { CanActivateFn } from '@angular/router';
/**
 * expune configuratia authGuard folosita de aplicatie
 *
 * @param route ruta Angular pentru care se verifica accesul
 * @param state starea navigarii folosita la decizia de acces
 */
export const authGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);


  const token = sessionStorage.getItem('jwtToken');
  const currentUser = sessionStorage.getItem('currentUser');
  /** gestioneaza pasul if din fluxul componentei */
  if (token && currentUser) {
    return true;
  }


  router.navigate(['/login']);
  return false;
};
/**
 * expune configuratia loginGuard folosita de aplicatie
 *
 * @param route ruta Angular pentru care se verifica accesul
 * @param state starea navigarii folosita la decizia de acces
 */
export const loginGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);


  const token = sessionStorage.getItem('jwtToken');
  const currentUser = sessionStorage.getItem('currentUser');
  /** gestioneaza pasul if din fluxul componentei */
  if (token && currentUser) {
    router.navigate(['/main-page']);
    return false;
  }

  return true;
};
/**
 * expune configuratia adminGuard folosita de aplicatie
 *
 * @param route ruta Angular pentru care se verifica accesul
 * @param state starea navigarii folosita la decizia de acces
 */
export const adminGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);
  const currentUser = sessionStorage.getItem('currentUser');
  /** gestioneaza pasul if din fluxul componentei */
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
/**
 * expune configuratia vetStaffGuard folosita de aplicatie
 *
 * @param route ruta Angular pentru care se verifica accesul
 * @param state starea navigarii folosita la decizia de acces
 */
export const vetStaffGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);
  const currentUser = sessionStorage.getItem('currentUser');
  /** gestioneaza pasul if din fluxul componentei */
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
