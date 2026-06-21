import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { CanActivateFn } from '@angular/router';

export const authGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);


  const token = sessionStorage.getItem('jwtToken');
  const currentUser = sessionStorage.getItem('currentUser');

  if (token && currentUser) {
    return true;
  }


  router.navigate(['/login']);
  return false;
};

export const loginGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);


  const token = sessionStorage.getItem('jwtToken');
  const currentUser = sessionStorage.getItem('currentUser');

  if (token && currentUser) {
    router.navigate(['/main-page']);
    return false;
  }

  return true;
};

export const adminGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);
  const currentUser = sessionStorage.getItem('currentUser');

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

export const vetStaffGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);
  const currentUser = sessionStorage.getItem('currentUser');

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
