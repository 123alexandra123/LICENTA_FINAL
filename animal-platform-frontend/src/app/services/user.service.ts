/** logica frontend din user.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { User } from '../models/user.model';
import { API_BASE_URL } from '../config/api.config';
/** descrie raspunsul primit dupa actualizarea profilului */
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

/** apeleaza endpoint-urile pentru profiluri si administrarea utilizatorilor */
@Injectable({
  providedIn: 'root'
})
export class UserService {
  private apiUrl = `${API_BASE_URL}/users`;

  /**
   * pregateste serviciul care comunica cu endpoint-urile pentru utilizatori
   *
   * @param http clientul Angular folosit pentru cererile catre backend
   */
  constructor(private http: HttpClient) {}

  /**
   * transforma erorile primite de la backend intr-un mesaj usor de afisat in interfata
   *
   * @param error eroarea primita de la cererea HTTP
   * @param fallbackMessage mesajul folosit daca backend-ul nu trimite o explicatie clara
   * @return un observable de eroare cu mesajul pregatit pentru utilizator
   */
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
  /**
   * cere de la backend utilizatorul autentificat in sesiunea curenta
   *
   * @return un observable cu datele utilizatorului curent
   */
  getCurrentUser(): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/me`);
  }
  /**
   * cere datele unui utilizator dupa identificator
   *
   * @param id identificatorul utilizatorului cautat
   * @return un observable cu datele utilizatorului
   */
  getUserById(id: number): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/${id}`);
  }
  /**
   * trimite modificarile profilului catre backend
   *
   * @param user noile date ale profilului
   * @return un observable cu utilizatorul actualizat si tokenul nou
   */
  updateProfile(user: User): Observable<UpdateProfileResponse> {
    return this.http.put<UpdateProfileResponse>(`${this.apiUrl}/profile`, user)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to update profile in database'))
      );
  }
  /**
   * trimite parola veche si parola noua pentru schimbarea parolei contului
   *
   * @param oldPassword parola actuala introdusa de utilizator
   * @param newPassword parola noua care trebuie salvata
   * @return un observable cu mesajul de confirmare primit de la backend
   */
  updatePassword(oldPassword: string, newPassword: string): Observable<any> {
    return this.http.put(`${this.apiUrl}/password`, { oldPassword, newPassword })
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to change password.'))
      );
  }
  /**
   * trimite fotografia de profil catre backend
   *
   * @param file imaginea aleasa de utilizator pentru avatar
   * @return un observable cu avatarul salvat si datele actualizate ale utilizatorului
   */
  uploadAvatar(file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post(`${this.apiUrl}/avatar`, formData)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to upload avatar to database'))
      );
  }
  /**
   * sterge fotografia de profil curenta
   *
   * @return un observable cu mesajul de confirmare si utilizatorul actualizat
   */
  deleteAvatar(): Observable<any> {
    return this.http.delete(`${this.apiUrl}/avatar`)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to delete profile photo'))
      );
  }
  /**
   * cere utilizatorii care au un anumit rol
   *
   * @param role rolul dupa care se filtreaza utilizatorii
   * @return un observable cu lista utilizatorilor care au rolul cerut
   */
  getUsersByRole(role: string): Observable<User[]> {
    return this.http.get<User[]>(`${this.apiUrl}/role/${role}`);
  }
  /**
   * cere detaliile medicilor veterinari pentru zona de administrare
   *
   * @return un observable cu lista conturilor de medic veterinar
   */
  getVetDetailsForAdmin(): Observable<User[]> {
    return this.http.get<User[]>(`${this.apiUrl}/vets/details`);
  }
  /**
   * creeaza un cont nou de medic veterinar
   *
   * @param payload datele completate de administrator pentru contul de veterinar
   * @return un observable cu utilizatorul creat
   */
  createVetAccount(payload: CreateVetAccountRequest): Observable<User> {
    return this.http.post<User>(`${this.apiUrl}/vets`, payload)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to create veterinarian account'))
      );
  }
  /**
   * sterge un cont de utilizator dupa identificator
   *
   * @param userId identificatorul utilizatorului care trebuie sters
   * @return un observable cu mesajul de confirmare primit de la backend
   */
  deleteUserById(userId: number): Observable<{ message: string }> {
    return this.http.delete<{ message: string }>(`${this.apiUrl}/${userId}`)
      .pipe(
        catchError(error => this.mapApiError(error, 'Failed to delete user account'))
      );
  }
  /**
   * cere lista tuturor utilizatorilor
   *
   * @return un observable cu lista utilizatorilor din platforma
   */
  getAllUsers(): Observable<User[]> {
    return this.http.get<User[]>(this.apiUrl);
  }
}
