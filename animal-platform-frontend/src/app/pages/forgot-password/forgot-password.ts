/** logica frontend din forgot-password.ts */

import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

/** gestioneaza cererea de trimitere a linkului pentru resetarea parolei */
@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './forgot-password.html',
  styleUrl: './forgot-password.scss'
})
export class ForgotPasswordComponent {
  email = '';
  loading = false;
  errorMessage = '';
  successMessage = '';

  /**
   * primeste serviciul folosit pentru trimiterea cererii de resetare a parolei
   *
   * @param authService serviciul care trimite cererea de resetare catre backend
   */
  constructor(private authService: AuthService) {}

  /** valideaza formularul si trimite datele catre serviciul potrivit */
  onSubmit(): void {
    if (!this.email.trim()) {
      this.errorMessage = 'Please enter your email.';
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.authService.forgotPassword({ email: this.email.trim() }).subscribe({
      next: (message) => {
        this.successMessage = message;
        this.loading = false;
      },
      error: (error) => {
        this.errorMessage = error.message;
        this.loading = false;
      }
    });
  }
}
