/** logica frontend din user.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { User } from '../models/user.model';
import { API_BASE_URL } from '../config/api.config';
/** descrie răspunsul primit după actualizarea profilului */
export interface UpdateProfileResponse {
  token: string;
  user: User;
}
/** descrie datele necesare pentru crearea unui cont de veterinar */
export interface CreateVetAccountRequest {
  username: string;
  email: string;
  password: string;
  firstName?: string;
  lastName?: string;
  phone?: string;
  address?: string;
  city?: string;
  country?: string;
}

/** apelează endpoint-urile pentru profiluri și administrarea utilizatorilor */
@Injectable({
  providedIn: 'root'
})
export class UserService {
  private apiUrl = `${API_BASE_URL}/users`;

  constructor(private http: HttpClient) {}
  /** gestionează pasul map api error din fluxul componentei */
  private mapApiError(error: any, fallbackMessage: string) {
    let errorMessage = fallbackMessage;

    if (typeof error?.error === 'string' && error.error.trim()) {
      errorMessage = error.error;
    } else if (typeof error?.error?.error === 'string' && error.error.error.trim()) {
      errorMessage = error.error.error;
    } else if (typeof error?.message === 'string' && error.message.trim()) {
      errorMessage = error.message;
    } else if (error?.status === 0 || error?.status === undefined) {
      errorMessage = 'Cannot connect to server. Please check if backend is running.';
    }

    return throwError(() => new Error(errorMessage));
  }
  /** întoarce utilizatorul salvat în sesiunea curentă */
  getCurrentUser(): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/me`);
  }
  /** întoarce valoarea calculată pentru get user by id */
  getUserById(id: number): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/${id}`);
  }
  /** actualizează datele pentru update profile */
  updateProfile(user: User): Observable<UpdateProfileResponse> {
    return this.http.put<UpdateProfileResponse>(`${this.apiUrl}/profile`, user)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to update profile in database'))
      );
  }
  /** actualizează datele pentru update password */
  updatePassword(oldPassword: string, newPassword: string): Observable<any> {
    return this.http.put(`${this.apiUrl}/password`, { oldPassword, newPassword })
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to change password.'))
      );
  }
  /** trimite fotografia de profil către backend */
  uploadAvatar(file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post(`${this.apiUrl}/avatar`, formData)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to upload avatar to database'))
      );
  }
  /** șterge fotografia de profil curentă */
  deleteAvatar(): Observable<any> {
    return this.http.delete(`${this.apiUrl}/avatar`)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to delete profile photo'))
      );
  }
  /** întoarce valoarea calculată pentru get users by role */
  getUsersByRole(role: string): Observable<User[]> {
    return this.http.get<User[]>(`${this.apiUrl}/role/${role}`);
  }
  /** întoarce valoarea calculată pentru get vet details for admin */
  getVetDetailsForAdmin(): Observable<User[]> {
    return this.http.get<User[]>(`${this.apiUrl}/vets/details`);
  }
  /** creează înregistrarea pentru create vet account */
  createVetAccount(payload: CreateVetAccountRequest): Observable<User> {
    return this.http.post<User>(`${this.apiUrl}/vets`, payload)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to create veterinarian account'))
      );
  }
  /** șterge înregistrarea pentru delete user by id */
  deleteUserById(userId: number): Observable<{ message: string }> {
    return this.http.delete<{ message: string }>(`${this.apiUrl}/${userId}`)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to delete user account'))
      );
  }
  /** întoarce valoarea calculată pentru get all users */
  getAllUsers(): Observable<User[]> {
    return this.http.get<User[]>(this.apiUrl);
  }
}
