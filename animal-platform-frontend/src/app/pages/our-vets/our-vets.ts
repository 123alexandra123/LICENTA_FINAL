/** logica frontend din our-vets.ts */

import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { User } from '../../models/user.model';
import { CreateVetAccountRequest, UserService } from '../../services/user.service';
import { AuthService } from '../../services/auth.service';
import { UiDialogService } from '../../services/ui-dialog.service';
import { resolveBackendUrl } from '../../config/api.config';

/** afiseaza medicii veterinari si actiunile administrative asupra conturilor lor */
@Component({
  selector: 'app-our-vets',
  standalone: true,
  imports: [CommonModule, FormsModule, NavbarComponent],
  templateUrl: './our-vets.html',
  styleUrl: './our-vets.scss'
})
export class OurVetsComponent implements OnInit {
  loading = true;
  error = '';
  searchQuery = '';
  vetUsers: User[] = [];
  readonly pageSize = 10;
  currentPage = 1;
  showAddVetForm = false;
  creatingVet = false;
  addVetError = '';
  addVetSuccess = '';
  deletingVetId: number | null = null;
  selectedVet: User | null = null;
  copiedEmailVetId: number | null = null;
  filterPopupOpen = false;
  filters = { city: '', country: '', year: '' };

  newVet: CreateVetAccountRequest = {
    username: '',
    email: '',
    password: '',
    firstName: '',
    lastName: '',
    phone: '',
    address: '',
    city: '',
    country: ''
  };

  constructor(
    private userService: UserService,
    private authService: AuthService,
    private router: Router,
    private uiDialog: UiDialogService
  ) {}
  /** initializeaza datele si abonarile necesare componentei */
  ngOnInit(): void {
    const currentUser = this.authService.getCurrentUser();
    const role = currentUser?.role?.toUpperCase();
    if (!currentUser || role !== 'ADMIN') {
      this.router.navigate(['/main-page']);
      return;
    }

    this.loadVets();
  }
  /** incarca datele pentru load vets */
  loadVets(): void {
    this.loading = true;
    this.error = '';
    this.currentPage = 1;

    this.userService.getVetDetailsForAdmin().subscribe({
      next: (users) => {
        this.vetUsers = users || [];
        this.ensureCurrentPageInRange();
        this.loading = false;
      },
      error: (err) => {
        this.error = err?.message || 'Failed to load veterinarians.';
        this.loading = false;
      }
    });
  }

  get filteredVets(): User[] {
    const q = this.searchQuery.trim().toLowerCase();
    return this.vetUsers.filter((vet) => {
      if (q) {
        const fullName = `${vet.firstName || ''} ${vet.lastName || ''}`.trim().toLowerCase();
        const match =
          (vet.username || '').toLowerCase().includes(q)
          || (vet.email || '').toLowerCase().includes(q)
          || fullName.includes(q)
          || (vet.city || '').toLowerCase().includes(q);
        if (!match) return false;
      }
      if (this.filters.city && (vet.city || '') !== this.filters.city) return false;
      if (this.filters.country && (vet.country || '') !== this.filters.country) return false;
      if (this.filters.year) {
        const vetYear = vet.createdAt ? new Date(vet.createdAt).getFullYear().toString() : '';
        if (vetYear !== this.filters.year) return false;
      }
      return true;
    }).sort((a, b) => this.getVetDisplayName(a).localeCompare(this.getVetDisplayName(b), undefined, { sensitivity: 'base' }));
  }

  get totalPages(): number {
    return Math.max(1, Math.ceil(this.filteredVets.length / this.pageSize));
  }

  get paginatedVets(): User[] {
    const start = (this.currentPage - 1) * this.pageSize;
    const end = start + this.pageSize;
    return this.filteredVets.slice(start, end);
  }
  /** trateaza evenimentul on search query change */
  onSearchQueryChange(): void {
    this.currentPage = 1;
  }
  /** comuta starea pentru toggle filter popup */
  toggleFilterPopup(): void {
    this.filterPopupOpen = !this.filterPopupOpen;
  }
  /** inchide sectiunea asociata cu close filter popup */
  closeFilterPopup(): void {
    this.filterPopupOpen = false;
  }
  /** reseteaza filtrele la valorile initiale */
  clearFilters(): void {
    this.filters = { city: '', country: '', year: '' };
    this.currentPage = 1;
  }
  /** trateaza evenimentul on filter change */
  onFilterChange(): void {
    this.currentPage = 1;
  }

  get activeFilterCount(): number {
    return [this.filters.city, this.filters.country, this.filters.year].filter(Boolean).length;
  }

  get cityOptions(): string[] {
    return [...new Set(this.vetUsers.map(v => v.city || '').filter(Boolean))].sort();
  }

  get countryOptions(): string[] {
    return [...new Set(this.vetUsers.map(v => v.country || '').filter(Boolean))].sort();
  }

  get yearOptions(): string[] {
    const years = this.vetUsers
      .map(v => v.createdAt ? new Date(v.createdAt).getFullYear().toString() : '')
      .filter(Boolean);
    return [...new Set(years)].sort().reverse();
  }
  /** revine la pagina anterioara daca aceasta exista */
  previousPage(): void {
    if (this.currentPage > 1) {
      this.currentPage -= 1;
    }
  }
  /** trece la pagina urmatoare daca aceasta exista */
  nextPage(): void {
    if (this.currentPage < this.totalPages) {
      this.currentPage += 1;
    }
  }
  /** gestioneaza pasul ensure current page in range din fluxul componentei */
  private ensureCurrentPageInRange(): void {
    if (this.currentPage > this.totalPages) {
      this.currentPage = this.totalPages;
    }
    if (this.currentPage < 1) {
      this.currentPage = 1;
    }
  }

  get activeCount(): number {
    return this.filteredVets.length;
  }

  get withPhoneCount(): number {
    return this.filteredVets.filter((vet) => !!vet.phone && vet.phone.trim() !== '').length;
  }

  get withCityCount(): number {
    return this.filteredVets.filter((vet) => !!vet.city && vet.city.trim() !== '').length;
  }
  /**
   * intoarce valoarea calculata pentru get vet display name
   *
   * @param vet medicul veterinar selectat sau afisat
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private getVetDisplayName(vet: User): string {
    return `${vet.firstName || ''} ${vet.lastName || ''}`.trim() || vet.username || vet.email || '';
  }
  /**
   * construieste adresa sigura pentru fotografia de profil
   *
   * @param user utilizatorul pentru care se pregatesc datele afisate
   * @return adresa pregatita pentru afisare in interfata
   */
  getAvatarUrl(user: User): string {
    const avatar = user.avatar?.trim();
    if (!avatar) {
      return '/Dog-Face-icon.png';
    }

    if (avatar.startsWith('http://') || avatar.startsWith('https://')) {
      return avatar;
    }

    if (avatar.endsWith('Dog-Face-icon.png')) {
      return '/Dog-Face-icon.png';
    }

    if (avatar.startsWith('/uploads/') || avatar.startsWith('uploads/')) {
      return resolveBackendUrl(avatar);
    }

    return avatar.startsWith('/') ? avatar : resolveBackendUrl(avatar);
  }
  /**
   * gestioneaza pasul copy email din fluxul componentei
   *
   * @param vet medicul veterinar selectat sau afisat
   */
  copyEmail(vet: User): void {
    const email = vet.email;
    if (!email) return;
    navigator.clipboard.writeText(email)
      .then(() => {
        this.copiedEmailVetId = vet.id || null;
        setTimeout(() => {
          if (this.copiedEmailVetId === vet.id) {
            this.copiedEmailVetId = null;
          }
        }, 2000);
      })
      .catch(() => {

      });
  }
  /**
   * gestioneaza pasul select vet din fluxul componentei
   *
   * @param vet medicul veterinar selectat sau afisat
   */
  selectVet(vet: User): void {
    this.selectedVet = this.selectedVet?.id === vet.id ? null : vet;
  }
  /**
   * verifica permisiunea pentru can create vet account
   *
   * @return true daca verificarea este indeplinita, altfel false
   */
  canCreateVetAccount(): boolean {
    const role = this.authService.getCurrentUser()?.role?.toUpperCase();
    return role === 'ADMIN';
  }

  /**
   * confirma stergerea contului de medic veterinar si trimite cererea catre backend
   *
   * @param vet contul medicului veterinar care trebuie sters
   */
  async deleteVetAccount(vet: User): Promise<void> {
    if (!this.canCreateVetAccount() || !vet.id) {
      return;
    }

    const displayName = `${vet.firstName || ''} ${vet.lastName || ''}`.trim() || vet.username;
    const confirmed = await this.uiDialog.confirm(
      `Delete veterinarian account ${displayName}? This action cannot be undone.`,
      'Delete veterinarian account',
      'Delete',
      'Cancel'
    );

    if (!confirmed) {
      return;
    }

    this.addVetError = '';
    this.addVetSuccess = '';
    this.deletingVetId = vet.id;

    this.userService.deleteUserById(vet.id).subscribe({
      next: () => {
        this.vetUsers = this.vetUsers.filter((v) => v.id !== vet.id);
        this.ensureCurrentPageInRange();
        this.deletingVetId = null;
        this.selectedVet = null;
        this.addVetSuccess = 'Veterinarian account deleted successfully.';
        window.scrollTo({ top: 0, behavior: 'smooth' });
        setTimeout(() => {
          this.addVetSuccess = '';
        }, 5000);
      },
      error: (err) => {
        this.deletingVetId = null;
        this.addVetError = err?.message || 'Failed to delete veterinarian account.';
      }
    });
  }
  /** comuta starea pentru toggle add vet form */
  toggleAddVetForm(): void {
    this.showAddVetForm = !this.showAddVetForm;
    this.addVetError = '';
    this.addVetSuccess = '';
    if (!this.showAddVetForm) {
      this.resetVetForm();
    }
  }
  /** creeaza inregistrarea pentru create vet account */
  createVetAccount(): void {
    this.addVetError = '';
    this.addVetSuccess = '';

    if (!this.newVet.username?.trim() || !this.newVet.email?.trim() || !this.newVet.password?.trim()) {
      this.addVetError = 'Username, email and password are required.';
      return;
    }

    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
    if (!emailPattern.test(this.newVet.email.trim())) {
      this.addVetError = 'Please enter a valid email address.';
      return;
    }

    if (this.newVet.password.length < 6) {
      this.addVetError = 'Password must be at least 6 characters.';
      return;
    }

    this.creatingVet = true;
    this.userService.createVetAccount(this.newVet).subscribe({
      next: () => {
        this.addVetSuccess = 'Veterinarian account created successfully.';
        this.creatingVet = false;
        this.showAddVetForm = false;
        this.resetVetForm();
        this.loadVets();
        setTimeout(() => {
          this.addVetSuccess = '';
        }, 5000);
      },
      error: (err) => {
        this.addVetError = err?.message || 'Failed to create veterinarian account.';
        this.creatingVet = false;
      }
    });
  }
  /** gestioneaza pasul reset vet form din fluxul componentei */
  private resetVetForm(): void {
    this.newVet = {
      username: '',
      email: '',
      password: '',
      firstName: '',
      lastName: '',
      phone: '',
      address: '',
      city: '',
      country: ''
    };
  }
}
