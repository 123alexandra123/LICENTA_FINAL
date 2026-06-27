/** logica frontend din auth.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, BehaviorSubject, throwError } from 'rxjs';
import { map, catchError } from 'rxjs/operators';
import { API_BASE_URL, resolveBackendUrl } from '../config/api.config';
/** descrie datele unui utilizator pastrate in sesiune sau primite de la backend */
export interface User {
  id?: number;
  username: string;
  email: string;
  password?: string;
  role: string;
  createdAt?: string;
  firstName?: string;
  lastName?: string;
  phone?: string;
  address?: string;
  city?: string;
  country?: string;
  avatar?: string;
}
/** descrie datele trimise la autentificare */
export interface LoginRequest {
  email: string;
  password: string;
}
/** descrie datele trimise la inregistrare */
export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
  role: string;
  firstName?: string;
  lastName?: string;
  phone?: string;
  address?: string;
  city?: string;
  country?: string;
}
/** descrie raspunsul primit dupa autentificare */
export interface LoginResponse {
  token: string;
  user: User;
}
/** descrie un raspuns simplu cu mesaj de la backend */
export interface ApiResponse {
  success: boolean;
  message: string;
  data?: any;
}
/** descrie cererea de recuperare a parolei */
export interface ForgotPasswordRequest {
  email: string;
}
/** descrie cererea de salvare a unei parole noi */
export interface ResetPasswordRequest {
  token: string;
  newPassword: string;
}

/** gestioneaza autentificarea, sesiunea locala si recuperarea parolei */
@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly API_URL = `${API_BASE_URL}/auth`;

  private currentUserSubject = new BehaviorSubject<User | null>(null);
  public currentUser$ = this.currentUserSubject.asObservable();

  private httpOptions = {
    headers: new HttpHeaders({
      'Content-Type': 'application/json',
      'Accept': 'application/json'
    })
  };
  /**
   * pregateste serviciul de autentificare si reface sesiunea salvata in browser, daca exista
   *
   * @param http clientul Angular folosit pentru cererile catre backend
   */
  constructor(private http: HttpClient) {


    localStorage.removeItem('currentUser');
    localStorage.removeItem('jwtToken');

    const savedUser = sessionStorage.getItem('currentUser');
    if (savedUser) {
      this.currentUserSubject.next(this.normalizeUser(JSON.parse(savedUser)));
    }
  }
  /**
   * salveaza utilizatorul si tokenul in sesiunea browserului dupa autentificare
   *
   * @param user utilizatorul primit de la backend
   * @param token tokenul jwt primit la login sau register
   */
  private storeAuthenticatedSession(user: User, token?: string): void {
    const normalizedUser = this.normalizeUser(user);
    sessionStorage.setItem('currentUser', JSON.stringify(normalizedUser));
    if (token) {
      sessionStorage.setItem('jwtToken', token);
    }
    this.currentUserSubject.next(normalizedUser);
  }
  /**
   * normalizeaza datele utilizatorului inainte sa fie pastrate in sesiune
   *
   * @param user utilizatorul primit de la backend sau citit din sesiune
   * @return utilizatorul cu valorile ajustate pentru afisarea in frontend
   */
  private normalizeUser(user: User): User {
    if (user.avatar === '/uploads/avatars/Dog-Face-icon.png') {
      return { ...user, avatar: '/Dog-Face-icon.png' };
    }
    return user;
  }
  /**
   * trimite datele de autentificare si salveaza sesiunea primita
   *
   * @param loginData e-mailul si parola completate in formularul de login
   * @return un observable cu utilizatorul autentificat
   */
  login(loginData: LoginRequest): Observable<User> {
    const loginPayload = {
      email: loginData.email,
      password: loginData.password
    };

    return this.http.post<LoginResponse>(`${this.API_URL}/login`, loginPayload, this.httpOptions)
      .pipe(
        map(response => {
          const user = response.user;

          if (user.avatar && user.avatar.startsWith('/uploads/')) {
            user.avatar = resolveBackendUrl(user.avatar);
          }
          this.storeAuthenticatedSession(user, response.token);
          return user;
        }),
        catchError(error => {
          let errorMessage = 'Login failed. Please try again.';

          if (error.status === 401) {
            errorMessage = 'Invalid email or password';
          } else if (error.status === 0 || error.status === undefined) {
            errorMessage = 'Cannot connect to server. Please check if backend is running.';
          } else if (error.status === 500) {
            errorMessage = 'Server error. Please try again later.';
          } else if (error.error && typeof error.error === 'string') {
            errorMessage = error.error;
          }

          return throwError(() => new Error(errorMessage));
        })
      );
  }
  /**
   * trimite datele pentru crearea unui cont nou si salveaza sesiunea primita
   *
   * @param registerData datele completate in formularul de inregistrare
   * @return un observable cu tokenul si utilizatorul creat
   */
  register(registerData: RegisterRequest): Observable<LoginResponse> {
    const registerPayload = {
      username: registerData.username,
      email: registerData.email,
      password: registerData.password,
      role: 'USER',
      firstName: registerData.firstName,
      lastName: registerData.lastName,
      phone: registerData.phone,
      address: registerData.address,
      city: registerData.city,
      country: registerData.country
    };

    return this.http.post<LoginResponse>(`${this.API_URL}/register`, registerPayload, this.httpOptions)
      .pipe(
        map(response => {
          const user = response.user;

          if (user.avatar && user.avatar.startsWith('/uploads/')) {
            user.avatar = resolveBackendUrl(user.avatar);
          }
          this.storeAuthenticatedSession(user, response.token);
          return response;
        }),
        catchError(error => {
          let errorMessage = 'Registration failed. Please try again.';

          if (error.status === 400) {
            errorMessage = error.error || 'Registration data is invalid';
          } else if (error.status === 0) {
            errorMessage = 'Cannot connect to server. Please check if backend is running.';
          } else if (error.error && typeof error.error === 'string') {
            errorMessage = error.error;
          }

          return throwError(() => new Error(errorMessage));
        })
      );
  }
  /**
   * porneste fluxul de recuperare a parolei pentru adresa indicata
   *
   * @param payload adresa de e-mail pentru care se cere resetarea parolei
   * @return un observable cu mesajul de confirmare primit de la backend
   */
  forgotPassword(payload: ForgotPasswordRequest): Observable<string> {
    return this.http.post<{ message: string }>(`${this.API_URL}/forgot-password`, payload, this.httpOptions)
      .pipe(
        map(response => response.message),
        catchError(error => {
          let errorMessage = 'Failed to request password reset.';

          if (error.status === 400 && error.error?.error) {
            errorMessage = error.error.error;
          } else if (error.status === 0 || error.status === undefined) {
            errorMessage = 'Cannot connect to server. Please check if backend is running.';
          }

          return throwError(() => new Error(errorMessage));
        })
      );
  }
  /**
   * trimite tokenul si parola noua catre backend
   *
   * @param payload tokenul de resetare si parola noua aleasa de utilizator
   * @return un observable cu mesajul de confirmare primit de la backend
   */
  resetPassword(payload: ResetPasswordRequest): Observable<string> {
    return this.http.post<{ message: string }>(`${this.API_URL}/reset-password`, payload, this.httpOptions)
      .pipe(
        map(response => response.message),
        catchError(error => {
          let errorMessage = 'Failed to reset password.';

          if (error.status === 400 && error.error?.error) {
            errorMessage = error.error.error;
          } else if (error.status === 0 || error.status === undefined) {
            errorMessage = 'Cannot connect to server. Please check if backend is running.';
          }

          return throwError(() => new Error(errorMessage));
        })
      );
  }
  /**
   * inchide sesiunea curenta si readuce utilizatorul la starea neautentificata
   */
  logout(): void {
    localStorage.removeItem('currentUser');
    localStorage.removeItem('jwtToken');
    sessionStorage.clear();
    this.currentUserSubject.next(null);
  }
  /**
   * verifica daca exista o sesiune activa in browser
   *
   * @return true daca exista utilizator autentificat in sesiune, altfel false
   */
  isLoggedIn(): boolean {
    return this.currentUserSubject.value !== null;
  }
  /**
   * intoarce utilizatorul salvat in sesiunea curenta
   *
   * @return utilizatorul autentificat sau null daca nu exista sesiune
   */
  getCurrentUser(): User | null {
    return this.currentUserSubject.value;
  }
  /**
   * actualizeaza datele utilizatorului din sesiune
   *
   * @param user noile date ale utilizatorului
   * @param token tokenul nou, daca backend-ul a trimis unul
   */
  updateCurrentUser(user: User, token?: string): void {
    this.storeAuthenticatedSession(user, token);
  }
  /**
   * verifica rolul utilizatorului curent
   *
   * @param role rolul care trebuie comparat cu rolul utilizatorului autentificat
   * @return true daca utilizatorul are rolul cerut, altfel false
   */
  hasRole(role: string): boolean {
    const user = this.getCurrentUser();
    return user ? user.role.toLowerCase() === role.toLowerCase() : false;
  }
  /**
   * intoarce tokenul pastrat in session storage
   *
   * @return tokenul jwt al sesiunii curente sau null daca utilizatorul nu este autentificat
   */
  getAuthToken(): string | null {
    return sessionStorage.getItem('jwtToken');
  }
  /**
   * verifica rapid daca backend-ul raspunde
   *
   * @return un observable care intoarce true daca backend-ul este disponibil
   */
  checkBackendConnection(): Observable<boolean> {
    return this.http.get(`${this.API_URL}/health`, {
      ...this.httpOptions,
      responseType: 'text'
    }).pipe(
      map(() => true),
      catchError(() => {
        return throwError(() => new Error('Backend server is not available'));
      })
    );
  }
  /**
   * alege ruta de dashboard potrivita rolului
   *
   * @param role rolul utilizatorului autentificat
   * @return ruta frontend catre dashboard-ul potrivit
   */
  getDashboardRoute(role: string): string {
    switch (role.toLowerCase()) {
      case 'admin': return '/admin-dashboard';
      case 'vet': return '/vet-dashboard';
      case 'user': return '/dashboard';
      default: return '/dashboard';
    }
  }
  /**
   * intoarce descrierea pe intelesul utilizatorului pentru un rol
   *
   * @param role rolul pentru care se construieste descrierea
   * @return textul afisat in interfata pentru rolul respectiv
   */
  getRoleDescription(role: string): string {
    switch (role.toLowerCase()) {
      case 'admin': return 'Manager - Full platform coordination';
      case 'vet': return 'Veterinarian - Medical management';
      case 'user': return 'Pet Adopter - Browse and adopt';
      default: return 'User';
    }
  }
}
