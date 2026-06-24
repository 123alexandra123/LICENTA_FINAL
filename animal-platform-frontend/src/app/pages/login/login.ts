/** logica frontend din login.ts */

import { Component } from '@angular/core';
import { RouterLink, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { AuthService, LoginRequest } from '../../services/auth.service';

/** gestionează formularul de autentificare și validarea lui de bază */
@Component({
  selector: 'app-login',
  imports: [RouterLink, FormsModule, CommonModule],
  templateUrl: './login.html',
  styleUrl: './login.scss'
})
export class Login {
  loginData: LoginRequest = {
    email: '',
    password: ''
  };

  isLoading = false;
  errorMessage = '';
  showPassword = false;

  constructor(
    private authService: AuthService,
    private router: Router
  ) {
    setTimeout(() => {
      this.loginData.email = '';
      this.loginData.password = '';
    }, 200);
  }
  /** validează formularul și trimite datele către serviciul potrivit */
  onSubmit(): void {
    if (!this.loginData.email || !this.loginData.password) {
      this.errorMessage = 'Please fill in all fields';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.authService.login(this.loginData).subscribe({
      next: (user) => {
        this.router.navigate(['/main-page']);
        this.isLoading = false;
      },
      error: (error) => {
        this.errorMessage = error.message;
        this.isLoading = false;
      }
    });
  }
  /** schimbă vizibilitatea câmpului de parolă */
  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }


}
