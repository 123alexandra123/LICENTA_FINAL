/** logica frontend din register.ts */

import { Component } from '@angular/core';
import { RouterLink, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { AuthService, RegisterRequest } from '../../services/auth.service';

/** gestioneaza formularul de creare a unui cont nou */
@Component({
  selector: 'app-register',
  imports: [RouterLink, FormsModule, CommonModule],
  templateUrl: './register.html',
  styleUrl: './register.scss'
})
export class Register {
  registerData: RegisterRequest = {
    username: '',
    email: '',
    password: '',
    role: 'USER',
    firstName: '',
    lastName: '',
    phone: '',
    address: '',
    city: '',
    country: ''
  };

  confirmPassword = '';
  isLoading = false;
  errorMessage = '';
  successMessage = '';
  showPassword = false;
  showConfirmPassword = false;

  availableRoles = [
    { value: 'USER', label: 'Pet Adopter', description: 'Browse and adopt animals' }
  ];

  constructor(
    private authService: AuthService,
    private router: Router
  ) {

    setTimeout(() => {
      this.registerData.username = '';
      this.registerData.email = '';
      this.registerData.password = '';
      this.registerData.firstName = '';
      this.registerData.lastName = '';
      this.registerData.phone = '';
      this.registerData.address = '';
      this.registerData.city = '';
      this.registerData.country = '';
      this.confirmPassword = '';
    }, 200);
  }
  /** valideaza formularul si trimite datele catre serviciul potrivit */
  onSubmit(): void {
    this.registerData.username = this.registerData.username.trim();
    this.registerData.email = this.registerData.email.trim();

    if (!this.isFormValid()) {
      return;
    }

    if (this.registerData.password !== this.confirmPassword) {
      this.errorMessage = 'Passwords do not match';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.authService.register(this.registerData).subscribe({
      next: (response) => {
        this.successMessage = 'Account created successfully! Redirecting...';

        setTimeout(() => {
          this.router.navigate(['/main-page']);
        }, 1500);

        this.isLoading = false;
      },
      error: (error) => {
        this.errorMessage = error.message;
        this.isLoading = false;
      }
    });
  }
  /**
   * verifica daca formularul contine date suficiente pentru trimitere
   *
   * @return true daca verificarea este indeplinita, altfel false
   */
  isFormValid(): boolean {
    if (!this.registerData.username || !this.registerData.email ||
        !this.registerData.password || !this.confirmPassword ||
        !this.registerData.firstName || !this.registerData.lastName ||
        !this.registerData.phone || !this.registerData.city || !this.registerData.country) {
      this.errorMessage = 'Please fill in all required fields';
      return false;
    }

    if (this.registerData.username.length < 3) {
      this.errorMessage = 'Username must be at least 3 characters';
      return false;
    }

    if (this.registerData.password.length < 6) {
      this.errorMessage = 'Password must be at least 6 characters';
      return false;
    }

    if (!this.isValidEmail(this.registerData.email)) {
      this.errorMessage = 'Please enter a valid email address';
      return false;
    }

    return true;
  }
  /**
   * verifica formatul de baza al unei adrese de e-mail
   *
   * @param email adresa de e-mail care trebuie verificata
   * @return true daca verificarea este indeplinita, altfel false
   */
  isValidEmail(email: string): boolean {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return emailRegex.test(email);
  }
  /** schimba vizibilitatea campului de parola */
  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }
  /** schimba vizibilitatea confirmarii parolei */
  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword = !this.showConfirmPassword;
  }
  /**
   * intoarce valoarea calculata pentru get role info
   *
   * @param roleValue valoarea rolului selectat in formular
   */
  getRoleInfo(roleValue: string) {
    return this.availableRoles.find(role => role.value === roleValue);
  }


}
