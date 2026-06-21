import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, BehaviorSubject, throwError } from 'rxjs';
import { map, catchError } from 'rxjs/operators';
import { API_BASE_URL, resolveBackendUrl } from '../config/api.config';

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

export interface LoginRequest {
  email: string;
  password: string;
}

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

export interface LoginResponse {
  token: string;
  user: User;
}

export interface ApiResponse {
  success: boolean;
  message: string;
  data?: any;
}

export interface ForgotPasswordRequest {
  email: string;
}

export interface ResetPasswordRequest {
  token: string;
  newPassword: string;
}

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

  constructor(private http: HttpClient) {


    localStorage.removeItem('currentUser');
    localStorage.removeItem('jwtToken');

    const savedUser = sessionStorage.getItem('currentUser');
    if (savedUser) {
      this.currentUserSubject.next(this.normalizeUser(JSON.parse(savedUser)));
    }
  }

  private storeAuthenticatedSession(user: User, token?: string): void {
    const normalizedUser = this.normalizeUser(user);
    sessionStorage.setItem('currentUser', JSON.stringify(normalizedUser));
    if (token) {
      sessionStorage.setItem('jwtToken', token);
    }
    this.currentUserSubject.next(normalizedUser);
  }

  private normalizeUser(user: User): User {
    if (user.avatar === '/uploads/avatars/Dog-Face-icon.png') {
      return { ...user, avatar: '/Dog-Face-icon.png' };
    }
    return user;
  }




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




  logout(): void {
    localStorage.removeItem('currentUser');
    localStorage.removeItem('jwtToken');
    sessionStorage.clear();
    this.currentUserSubject.next(null);
  }




  isLoggedIn(): boolean {
    return this.currentUserSubject.value !== null;
  }




  getCurrentUser(): User | null {
    return this.currentUserSubject.value;
  }

  updateCurrentUser(user: User, token?: string): void {
    this.storeAuthenticatedSession(user, token);
  }




  hasRole(role: string): boolean {
    const user = this.getCurrentUser();
    return user ? user.role.toLowerCase() === role.toLowerCase() : false;
  }




  getAuthToken(): string | null {
    return sessionStorage.getItem('jwtToken');
  }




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





  getDashboardRoute(role: string): string {
    switch (role.toLowerCase()) {
      case 'admin': return '/admin-dashboard';
      case 'vet': return '/vet-dashboard';
      case 'user': return '/dashboard';
      default: return '/dashboard';
    }
  }




  getRoleDescription(role: string): string {
    switch (role.toLowerCase()) {
      case 'admin': return 'Manager - Full platform coordination';
      case 'vet': return 'Veterinarian - Medical management';
      case 'user': return 'Pet Adopter - Browse and adopt';
      default: return 'User';
    }
  }
}
