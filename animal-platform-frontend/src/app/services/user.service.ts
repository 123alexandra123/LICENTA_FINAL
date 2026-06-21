import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { User } from '../models/user.model';
import { API_BASE_URL } from '../config/api.config';

export interface UpdateProfileResponse {
  token: string;
  user: User;
}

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

@Injectable({
  providedIn: 'root'
})
export class UserService {
  private apiUrl = `${API_BASE_URL}/users`;

  constructor(private http: HttpClient) {}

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

  getCurrentUser(): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/me`);
  }

  getUserById(id: number): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/${id}`);
  }

  updateProfile(user: User): Observable<UpdateProfileResponse> {
    return this.http.put<UpdateProfileResponse>(`${this.apiUrl}/profile`, user)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to update profile in database'))
      );
  }

  updatePassword(oldPassword: string, newPassword: string): Observable<any> {
    return this.http.put(`${this.apiUrl}/password`, { oldPassword, newPassword })
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to change password.'))
      );
  }

  uploadAvatar(file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post(`${this.apiUrl}/avatar`, formData)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to upload avatar to database'))
      );
  }

  deleteAvatar(): Observable<any> {
    return this.http.delete(`${this.apiUrl}/avatar`)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to delete profile photo'))
      );
  }

  getUsersByRole(role: string): Observable<User[]> {
    return this.http.get<User[]>(`${this.apiUrl}/role/${role}`);
  }

  getVetDetailsForAdmin(): Observable<User[]> {
    return this.http.get<User[]>(`${this.apiUrl}/vets/details`);
  }

  createVetAccount(payload: CreateVetAccountRequest): Observable<User> {
    return this.http.post<User>(`${this.apiUrl}/vets`, payload)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to create veterinarian account'))
      );
  }

  deleteUserById(userId: number): Observable<{ message: string }> {
    return this.http.delete<{ message: string }>(`${this.apiUrl}/${userId}`)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to delete user account'))
      );
  }

  getAllUsers(): Observable<User[]> {
    return this.http.get<User[]>(this.apiUrl);
  }
}
