/** logica frontend din profile.ts */

import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { UserService } from '../../services/user.service';
import { User } from '../../models/user.model';
import { AuthService } from '../../services/auth.service';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { UiDialogService } from '../../services/ui-dialog.service';
import { resolveBackendUrl } from '../../config/api.config';

/** gestioneaza profilul utilizatorului, parola si fotografia de profil */
@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule, NavbarComponent],
  templateUrl: './profile.html',
  styleUrls: ['./profile.scss']
})
export class ProfileComponent implements OnInit {
  user: User = {
    username: '',
    email: '',
    role: 'USER'
  };

  defaultAvatarUrl = '/Dog-Face-icon.png';

  editMode = false;
  loading = false;
  error = '';
  successMessage = '';


  showPasswordChange = false;
  oldPassword = '';
  newPassword = '';
  confirmPassword = '';

  constructor(
    private userService: UserService,
    private authService: AuthService,
    private router: Router,
    private uiDialog: UiDialogService
  ) {}
  /** initializeaza datele si abonarile necesare componentei */
  ngOnInit(): void {
    window.scrollTo({ top: 0, left: 0, behavior: 'auto' });
    this.loadUserProfile();
  }
  /** incarca datele pentru load user profile */
  loadUserProfile(): void {
    this.loading = true;


    const currentUser = this.authService.getCurrentUser();

    if (!currentUser) {

      this.error = 'Please login to view your profile';
      this.loading = false;
      setTimeout(() => {
        this.router.navigate(['/login']);
      }, 1500);
      return;
    }


    this.user = {
      id: currentUser.id,
      username: currentUser.username,
      email: currentUser.email,
      role: currentUser.role,
      firstName: currentUser.firstName || '',
      lastName: currentUser.lastName || '',
      phone: currentUser.phone || '',
      address: currentUser.address || '',
      city: currentUser.city || '',
      country: currentUser.country || '',
      avatar: currentUser.avatar || '',
      createdAt: currentUser.createdAt
    };
    this.loading = false;
  }
  /** comuta starea pentru toggle edit mode */
  toggleEditMode(): void {
    this.editMode = !this.editMode;
    if (!this.editMode) {
      this.loadUserProfile();
    }
  }
  /** gestioneaza pasul save profile din fluxul componentei */
  saveProfile(): void {
    this.error = '';
    this.successMessage = '';

    const username = this.user.username?.trim();
    if (!username || username.length < 3) {
      this.error = 'Username must be at least 3 characters';
      return;
    }

    this.user.username = username;
    this.loading = true;


    this.userService.updateProfile(this.user).subscribe({
      next: (response) => {

        this.user = response.user;
        this.authService.updateCurrentUser(response.user, response.token);

        this.successMessage = 'Profile updated successfully!';
        this.editMode = false;
        this.loading = false;

        setTimeout(() => {
          this.successMessage = '';
        }, 3000);
      },
      error: (err) => {
        console.error('Error updating profile:', err);
        this.error = err.message;
        this.loading = false;
      }
    });
  }
  /** comuta starea pentru toggle password change */
  togglePasswordChange(): void {
    this.showPasswordChange = !this.showPasswordChange;
    this.oldPassword = '';
    this.newPassword = '';
    this.confirmPassword = '';
  }
  /** gestioneaza pasul change password din fluxul componentei */
  changePassword(): void {
    if (this.newPassword !== this.confirmPassword) {
      this.error = 'Passwords do not match';
      return;
    }

    if (this.newPassword.length < 6) {
      this.error = 'Password must be at least 6 characters';
      return;
    }

    this.loading = true;
    this.error = '';
    this.successMessage = '';


    this.userService.updatePassword(this.oldPassword, this.newPassword).subscribe({
      next: () => {
        this.successMessage = 'Password changed successfully!';
        this.showPasswordChange = false;
        this.oldPassword = '';
        this.newPassword = '';
        this.confirmPassword = '';
        this.loading = false;
        window.scrollTo({ top: 0, behavior: 'smooth' });

        setTimeout(() => {
          this.successMessage = '';
        }, 3000);
      },
      error: (err) => {
        console.error('Error changing password:', err);
        this.error = err.message;
        this.loading = false;
      }
    });
  }
  /**
   * trateaza evenimentul on file selected
   *
   * @param event evenimentul declansat din interfata
   */
  onFileSelected(event: any): void {
    const file = event.target.files[0];
    if (file) {

      if (!file.type.startsWith('image/')) {
        this.error = 'Please select an image file';
        return;
      }


      if (file.size > 5 * 1024 * 1024) {
        this.error = 'File size must be less than 5MB';
        return;
      }

      this.loading = true;


      this.userService.uploadAvatar(file).subscribe({
        next: (response) => {

          this.user.avatar = `${resolveBackendUrl(response.avatarUrl)}?t=${Date.now()}`;

          this.syncCurrentUserAvatar(this.user.avatar);

          this.successMessage = 'Avatar updated successfully!';
          this.loading = false;

          setTimeout(() => {
            this.successMessage = '';
          }, 3000);
        },
        error: (err) => {
          console.error('Error uploading avatar:', err);
          this.error = err.message;
          this.loading = false;
        }
      });
    }
  }
  /**
   * construieste adresa sigura pentru fotografia de profil
   *
   * @return adresa pregatita pentru afisare in interfata
   */
  getAvatarUrl(): string {
    return this.user.avatar || this.defaultAvatarUrl;
  }
  /**
   * verifica starea pentru is default avatar
   *
   * @return true daca verificarea este indeplinita, altfel false
   */
  isDefaultAvatar(): boolean {

    return !this.user.avatar ||
           this.user.avatar === '' ||
           this.user.avatar === this.defaultAvatarUrl ||
           this.user.avatar === '/Dog-Face-icon.png' ||
           this.user.avatar === '/POZE_PRIN_APP/Dog-Face-icon.png' ||
           this.user.avatar === '/uploads/avatars/Dog-Face-icon.png' ||
           this.user.avatar === resolveBackendUrl('/uploads/avatars/Dog-Face-icon.png');
  }

  /**
   * confirma stergerea pozei de profil si actualizeaza utilizatorul curent
   */
  async deleteAvatar(): Promise<void> {
    const shouldDelete = await this.uiDialog.confirm(
      'Are you sure you want to delete your profile photo?',
      'Delete profile photo'
    );

    if (!shouldDelete) {
      return;
    }

    this.loading = true;

    this.userService.deleteAvatar().subscribe({
      next: () => {
        this.user.avatar = '';

        this.syncCurrentUserAvatar('');

        this.successMessage = 'Profile photo deleted successfully!';
        this.loading = false;

        setTimeout(() => {
          this.successMessage = '';
        }, 3000);
      },
      error: (err) => {
        console.error('Error deleting avatar:', err);
        this.error = err.message;
        this.loading = false;
      }
    });
  }
  /**
   * intoarce valoarea calculata pentru get role badge class
   *
   * @return clasa CSS folosita pentru afisare
   */
  getRoleBadgeClass(): string {
    switch (this.user.role) {
      case 'ADMIN': return 'badge-admin';
      case 'VET': return 'badge-vet';
      case 'USER': return 'badge-user';
      default: return 'badge-user';
    }
  }
  /** inchide sesiunea curenta si readuce utilizatorul la starea neautentificata */
  logout(): void {
    this.authService.logout();
    this.router.navigate(['/']);
  }
  /**
   * gestioneaza pasul sync current user avatar din fluxul componentei
   *
   * @param avatar adresa avatarului care trebuie sincronizata local
   */
  private syncCurrentUserAvatar(avatar: string): void {
    const currentUser = this.authService.getCurrentUser();
    if (!currentUser) {
      return;
    }

    this.authService.updateCurrentUser({
      ...currentUser,
      avatar
    });
  }
}
