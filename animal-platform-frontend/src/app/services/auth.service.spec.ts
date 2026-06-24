/** verifică autentificarea, înregistrarea și păstrarea sesiunii în serviciul frontend */

import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import {
  HttpClientTestingModule,
  HttpTestingController
} from '@angular/common/http/testing';
import { AuthService, LoginRequest, RegisterRequest, User, LoginResponse } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  const API_URL = 'http://localhost:8080/api/auth';

  const mockUser: User = {
    id: 1,
    username: 'ionpopescu',
    email: 'ion@example.com',
    role: 'USER',
    firstName: 'Ion',
    lastName: 'Popescu'
  };

  const mockLoginResponse: LoginResponse = {
    token: 'mock.jwt.token.xyz',
    user: mockUser
  };

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [AuthService]
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    sessionStorage.clear();
  });



  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should expose currentUser$ observable', () => {
    expect(service.currentUser$).toBeDefined();
  });



  it('login - POST catre /api/auth/login cu credentialele corecte', () => {
    const creds: LoginRequest = { email: 'ion@example.com', password: 'pass123' };

    service.login(creds).subscribe(user => {
      expect(user).toBeTruthy();
      expect(user.email).toBe('ion@example.com');
    });

    const req = httpMock.expectOne(`${API_URL}/login`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.email).toBe('ion@example.com');
    req.flush(mockLoginResponse);
  });

  it('login - salveaza token-ul in sessionStorage', () => {
    const creds: LoginRequest = { email: 'ion@example.com', password: 'pass123' };

    service.login(creds).subscribe();

    const req = httpMock.expectOne(`${API_URL}/login`);
    req.flush(mockLoginResponse);

    expect(sessionStorage.getItem('jwtToken')).toBe('mock.jwt.token.xyz');
  });

  it('login - actualizeaza currentUser$ dupa autentificare reusita', () => {
    const creds: LoginRequest = { email: 'ion@example.com', password: 'pass123' };
    let emittedUser: User | null = null;

    service.currentUser$.subscribe(u => emittedUser = u);
    service.login(creds).subscribe();

    const req = httpMock.expectOne(`${API_URL}/login`);
    req.flush(mockLoginResponse);

    expect((emittedUser as User | null)?.email).toBe('ion@example.com');
  });

  it('login - eroare 401 propaga mesajul "Invalid email or password"', () => {
    const creds: LoginRequest = { email: 'wrong@example.com', password: 'bad' };
    let errorMsg = '';

    service.login(creds).subscribe({
      error: (err: Error) => { errorMsg = err.message; }
    });

    const req = httpMock.expectOne(`${API_URL}/login`);
    req.flush('Unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(errorMsg).toContain('Invalid email or password');
  });

  it('login - eroare 0 (server oprit) propaga mesajul de conexiune', () => {
    const creds: LoginRequest = { email: 'ion@example.com', password: 'pass' };
    let errorMsg = '';

    service.login(creds).subscribe({
      error: (err: Error) => { errorMsg = err.message; }
    });

    const req = httpMock.expectOne(`${API_URL}/login`);
    req.flush(null, { status: 0, statusText: 'Unknown Error' });

    expect(errorMsg).toContain('Cannot connect to server');
  });



  it('register - POST catre /api/auth/register cu datele corecte', () => {
    const data: RegisterRequest = {
      username: 'ionpopescu',
      email: 'ion@example.com',
      password: 'parola123',
      role: 'USER',
      firstName: 'Ion',
      lastName: 'Popescu'
    };

    service.register(data).subscribe(response => {
      expect(response.token).toBe('mock.jwt.token.xyz');
    });

    const req = httpMock.expectOne(`${API_URL}/register`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.username).toBe('ionpopescu');
    req.flush(mockLoginResponse);
  });

  it('register - salveaza sesiunea dupa inregistrare reusita', () => {
    const data: RegisterRequest = {
      username: 'user2',
      email: 'user2@example.com',
      password: 'pass',
      role: 'USER'
    };

    service.register(data).subscribe();

    const req = httpMock.expectOne(`${API_URL}/register`);
    req.flush(mockLoginResponse);

    expect(sessionStorage.getItem('currentUser')).not.toBeNull();
  });

  it('register - fortseaza rolul USER in payload chiar daca formularul trimite alt rol', () => {
    const data: RegisterRequest = {
      username: 'adminfake',
      email: 'fake@example.com',
      password: 'pass',
      role: 'ADMIN'
    };

    service.register(data).subscribe();

    const req = httpMock.expectOne(`${API_URL}/register`);
    expect(req.request.body.role).toBe('USER');
    req.flush(mockLoginResponse);
  });

  it('register - eroare 400 propaga mesajul primit de la backend', () => {
    const data: RegisterRequest = {
      username: 'ionpopescu',
      email: 'ion@example.com',
      password: 'pass',
      role: 'USER'
    };
    let errorMsg = '';

    service.register(data).subscribe({
      error: (err: Error) => { errorMsg = err.message; }
    });

    const req = httpMock.expectOne(`${API_URL}/register`);
    req.flush('Email already exists', { status: 400, statusText: 'Bad Request' });

    expect(errorMsg).toBe('Email already exists');
  });



  it('forgotPassword - POST catre /api/auth/forgot-password si returneaza mesajul', () => {
    let message = '';

    service.forgotPassword({ email: 'ion@example.com' }).subscribe(result => {
      message = result;
    });

    const req = httpMock.expectOne(`${API_URL}/forgot-password`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.email).toBe('ion@example.com');
    req.flush({ message: 'If this email exists, a password reset link has been sent.' });

    expect(message).toContain('password reset link');
  });

  it('forgotPassword - eroare 400 propaga campul error', () => {
    let errorMsg = '';

    service.forgotPassword({ email: '' }).subscribe({
      error: (err: Error) => { errorMsg = err.message; }
    });

    const req = httpMock.expectOne(`${API_URL}/forgot-password`);
    req.flush({ error: 'Email is required' }, { status: 400, statusText: 'Bad Request' });

    expect(errorMsg).toBe('Email is required');
  });

  it('resetPassword - POST catre /api/auth/reset-password si returneaza mesajul', () => {
    let message = '';

    service.resetPassword({ token: 'reset-token', newPassword: 'newSecret123' }).subscribe(result => {
      message = result;
    });

    const req = httpMock.expectOne(`${API_URL}/reset-password`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ token: 'reset-token', newPassword: 'newSecret123' });
    req.flush({ message: 'Password reset successfully' });

    expect(message).toBe('Password reset successfully');
  });

  it('resetPassword - eroare server oprit propaga mesajul de conexiune', () => {
    let errorMsg = '';

    service.resetPassword({ token: 'reset-token', newPassword: 'newSecret123' }).subscribe({
      error: (err: Error) => { errorMsg = err.message; }
    });

    const req = httpMock.expectOne(`${API_URL}/reset-password`);
    req.flush(null, { status: 0, statusText: 'Unknown Error' });

    expect(errorMsg).toContain('Cannot connect to server');
  });



  it('logout - curata sessionStorage', () => {
    sessionStorage.setItem('jwtToken', 'some.token');
    sessionStorage.setItem('currentUser', JSON.stringify(mockUser));

    service.logout();

    expect(sessionStorage.getItem('jwtToken')).toBeNull();
    expect(sessionStorage.getItem('currentUser')).toBeNull();
  });

  it('logout - seteaza currentUser$ la null', () => {
    let lastUser: User | null = mockUser;
    service.currentUser$.subscribe(u => lastUser = u);

    service.logout();

    expect(lastUser).toBeNull();
  });



  it('isLoggedIn - returneaza false daca nu exista utilizator in sesiune', () => {
    sessionStorage.clear();
    expect(service.isLoggedIn()).toBeFalse();
  });

  it('getCurrentUser - returneaza null daca nu este autentificat', () => {
    sessionStorage.clear();
    expect(service.getCurrentUser()).toBeNull();
  });

  it('getAuthToken - returneaza token-ul din sessionStorage', () => {
    sessionStorage.setItem('jwtToken', 'test.token.value');
    expect(service.getAuthToken()).toBe('test.token.value');
  });

  it('hasRole - compara rolurile case-insensitive', () => {
    service.updateCurrentUser(mockUser);
    expect(service.hasRole('user')).toBeTrue();
    expect(service.hasRole('ADMIN')).toBeFalse();
  });

  it('checkBackendConnection - returneaza true cand /health raspunde', () => {
    let result = false;

    service.checkBackendConnection().subscribe(value => {
      result = value;
    });

    const req = httpMock.expectOne(`${API_URL}/health`);
    expect(req.request.method).toBe('GET');
    req.flush('Backend is running!');

    expect(result).toBeTrue();
  });

  it('checkBackendConnection - eroare cand backend-ul nu raspunde', () => {
    let errorMsg = '';

    service.checkBackendConnection().subscribe({
      error: (err: Error) => { errorMsg = err.message; }
    });

    const req = httpMock.expectOne(`${API_URL}/health`);
    req.flush(null, { status: 0, statusText: 'Unknown Error' });

    expect(errorMsg).toBe('Backend server is not available');
  });

  it('getDashboardRoute - returneaza ruta corecta pentru roluri', () => {
    expect(service.getDashboardRoute('ADMIN')).toBe('/admin-dashboard');
    expect(service.getDashboardRoute('VET')).toBe('/vet-dashboard');
    expect(service.getDashboardRoute('USER')).toBe('/dashboard');
    expect(service.getDashboardRoute('unknown')).toBe('/dashboard');
  });

  it('getRoleDescription - returneaza descrieri pentru rolurile cunoscute', () => {
    expect(service.getRoleDescription('ADMIN')).toContain('Manager');
    expect(service.getRoleDescription('VET')).toContain('Veterinarian');
    expect(service.getRoleDescription('USER')).toContain('Pet Adopter');
    expect(service.getRoleDescription('OTHER')).toBe('User');
  });
});
