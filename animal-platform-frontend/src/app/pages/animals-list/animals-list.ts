/** logica frontend din animals-list.ts */

import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AnimalService } from '../../services/animal.service';
import { AuthService } from '../../services/auth.service';
import { AdoptionService } from '../../services/adoption.service';
import { Animal } from '../../models/animal.model';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { debounceTime, Subject, Subscription, interval } from 'rxjs';

/** afiseaza dashboardul de animale si aplica filtrele de cautare */
@Component({
  selector: 'app-animals-list',
  standalone: true,
  imports: [CommonModule, RouterModule, NavbarComponent, FormsModule],
  templateUrl: './animals-list.html',
  styleUrls: ['./animals-list.scss']
})
export class AnimalsListComponent implements OnInit, OnDestroy {
  animals: Animal[] = [];
  filteredAnimals: Animal[] = [];
  loading: boolean = true;
  error: string = '';
  readonly defaultAnimalImageUrl: string = '/Dog-Face-icon.png';
  readonly pageSize: number = 20;
  currentPage: number = 1;


  userRole: string = '';


  animalsWithPendingRequests: Set<number> = new Set();
  private adoptionPollSubscription?: Subscription;


  filterPopupOpen: boolean = false;

  /** schimba vizibilitatea panoului de filtre */
  toggleFilterPopup(): void { this.filterPopupOpen = !this.filterPopupOpen; }

  /** inchide panoul de filtre */
  closeFilterPopup(): void  { this.filterPopupOpen = false; }

  get activeFilterCount(): number {
    let count = 0;
    if (this.filters.species) count++;
    if (this.filters.status)  count++;
    if (this.filters.gender)  count++;
    if (this.filters.ageMin !== undefined) count++;
    if (this.filters.ageMax !== undefined) count++;
    return count;
  }


  filters = {
    species: '',
    status: '',
    ageMin: undefined as number | undefined,
    ageMax: undefined as number | undefined,
    gender: '',
    query: ''
  };

  private searchSubject = new Subject<void>();
  private readonly FILTERS_KEY = 'animals_list_filters';

  constructor(
    private animalService: AnimalService,
    private authService: AuthService,
    private adoptionService: AdoptionService,
    private route: ActivatedRoute
  ) {}
  /** initializeaza datele si abonarile necesare componentei */
  ngOnInit(): void {
    window.scrollTo(0, 0);

    const user = this.authService.getCurrentUser();
    this.userRole = user?.role || 'USER';


    const qp = this.route.snapshot.queryParams;
    const hasWizardParams = qp['species'] || qp['gender'] || qp['breed'] || qp['ageMin'] !== undefined || qp['ageMax'] !== undefined;
    if (hasWizardParams) {
      sessionStorage.removeItem(this.FILTERS_KEY);
      if (qp['species']) this.filters.species = qp['species'];
      if (qp['gender'])  this.filters.gender  = qp['gender'];
      if (qp['breed'])   this.filters.query   = qp['breed'];
      if (qp['ageMin'] !== undefined && qp['ageMin'] !== '') this.filters.ageMin = +qp['ageMin'];
      if (qp['ageMax'] !== undefined && qp['ageMax'] !== '') this.filters.ageMax = +qp['ageMax'];
    } else {

      const saved = sessionStorage.getItem(this.FILTERS_KEY);
      if (saved) {
        try {
          const { filters, page } = JSON.parse(saved);
          this.filters = { ...this.filters, ...filters };
          this.currentPage = page || 1;
        } catch {  }
      }
    }

    this.loadAnimals();
    if (this.userRole === 'ADMIN') {
      this.loadPendingAdoptionRequests();
      this.adoptionPollSubscription = interval(3000).subscribe(() => {
        this.loadPendingAdoptionRequests();
      });
    }


    this.searchSubject.pipe(
      debounceTime(300)
    ).subscribe(() => {
      this.applyFilters();
    });
  }
  /** incarca datele pentru load pending adoption requests */
  loadPendingAdoptionRequests(): void {
    this.adoptionService.getAllAdoptions().subscribe({
      next: (adoptions) => {
        this.animalsWithPendingRequests = new Set(
          adoptions
            .filter(a => a.status === 'PENDING')
            .map(a => a.animalId)
        );

        this.applyFilters(false);
      },
      error: (err) => console.error('Error loading adoption requests:', err)
    });
  }
  /**
   * gestioneaza pasul has adoption request din fluxul componentei
   *
   * @param animalId id-ul animalului pentru care se incarca datele
   * @return true daca verificarea este indeplinita, altfel false
   */
  hasAdoptionRequest(animalId: number): boolean {
    return this.animalsWithPendingRequests.has(animalId);
  }
  /** incarca animalele folosind filtrele curente */
  loadAnimals(): void {
    this.loading = true;

    this.animalService.getAllAnimals().subscribe({
      next: (data) => {
        this.animals = data;
        this.applyFilters(false);
        this.loading = false;
      },
      error: (err) => {
        console.error('Error loading animals:', err);
        this.error = 'Failed to load animals. Please try again later.';
        this.loading = false;
      }
    });
  }
  /** trateaza evenimentul on filter change */
  onFilterChange(): void {
    this.searchSubject.next();
  }
  /** reseteaza filtrele la valorile initiale */
  clearFilters(): void {
    this.filters = {
      species: '',
      status: '',
      ageMin: undefined,
      ageMax: undefined,
      gender: '',
      query: ''
    };
    this.currentPage = 1;
    sessionStorage.removeItem(this.FILTERS_KEY);
    this.applyFilters();
  }
  /**
   * aplica filtrele selectate si actualizeaza lista afisata
   *
   * @param resetPage arata daca paginarea trebuie resetata dupa filtrare
   */
  applyFilters(resetPage: boolean = true): void {
    const query = this.filters.query.trim().toLowerCase();
    const species = this.filters.species.trim().toLowerCase();
    const status = this.filters.status.trim().toLowerCase();
    const gender = this.filters.gender.trim().toLowerCase();
    const ageMinMonths = this.filters.ageMin !== undefined ? this.filters.ageMin * 12 : undefined;
    const ageMaxMonths = this.filters.ageMax !== undefined ? this.filters.ageMax * 12 : undefined;

    this.filteredAnimals = this.animals.filter((animal) => {
      const animalName = (animal.name || '').toLowerCase();
      const animalBreed = (animal.breed || '').toLowerCase();
      const animalSpecies = (animal.species || '').toLowerCase();
      const animalStatus = (animal.status || '').toLowerCase();
      const animalGender = (animal.gender || '').toLowerCase();
      const animalAge = animal.age;

      const matchesQuery = !query
        || animalName.includes(query)
        || animalBreed.includes(query)
        || animalSpecies.includes(query);
      const matchesSpecies = !species || animalSpecies === species;
      const matchesStatus = !status || animalStatus === status;
      const matchesGender = !gender || animalGender === gender;
      const matchesMinAge = ageMinMonths === undefined || (animalAge !== undefined && animalAge >= ageMinMonths);
      const matchesMaxAge = ageMaxMonths === undefined || (animalAge !== undefined && animalAge <= ageMaxMonths);

      return matchesQuery && matchesSpecies && matchesStatus && matchesGender && matchesMinAge && matchesMaxAge;
    });

    this.filteredAnimals.sort((a, b) => {
      if (this.userRole === 'ADMIN' && this.animalsWithPendingRequests.size > 0) {
        const aHas = this.animalsWithPendingRequests.has(a.id!);
        const bHas = this.animalsWithPendingRequests.has(b.id!);
        if (aHas && !bHas) return -1;
        if (!aHas && bHas) return 1;
      }

      return (a.name || '').localeCompare(b.name || '', undefined, { sensitivity: 'base' });
    });

    if (resetPage) {
      this.currentPage = 1;
    }


    sessionStorage.setItem(this.FILTERS_KEY, JSON.stringify({
      filters: this.filters,
      page: this.currentPage
    }));
  }

  get paginatedAnimals(): Animal[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredAnimals.slice(start, start + this.pageSize);
  }

  get totalPages(): number {
    return Math.max(1, Math.ceil(this.filteredAnimals.length / this.pageSize));
  }

  get speciesOptions(): string[] {
    return [...new Set(
      this.animals
        .map((animal) => (animal.species || '').trim())
        .filter((species) => species.length > 0)
    )].sort((a, b) => a.localeCompare(b));
  }
  /** trece la pagina urmatoare daca aceasta exista */
  nextPage(): void {
    if (this.currentPage < this.totalPages) {
      this.currentPage += 1;
      sessionStorage.setItem(this.FILTERS_KEY, JSON.stringify({ filters: this.filters, page: this.currentPage }));
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  }
  /** revine la pagina anterioara daca aceasta exista */
  previousPage(): void {
    if (this.currentPage > 1) {
      this.currentPage -= 1;
      sessionStorage.setItem(this.FILTERS_KEY, JSON.stringify({ filters: this.filters, page: this.currentPage }));
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  }
  /**
   * formateaza varsta animalului pentru afisare
   *
   * @param ageInMonths valoarea ageInMonths primita de metoda
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  getAgeDisplay(ageInMonths: number | undefined): string {
    if (!ageInMonths) return 'Unknown';
    if (ageInMonths < 12) {
      return `${ageInMonths} months`;
    }
    const years = Math.floor(ageInMonths / 12);
    const months = ageInMonths % 12;
    return months > 0 ? `${years}y ${months}m` : `${years} years`;
  }
  /**
   * alege clasa css potrivita starii animalului
   *
   * @param status statusul folosit pentru afisare sau filtrare
   * @return clasa CSS folosita pentru afisare
   */
  getStatusClass(status: string): string {
    return status.toLowerCase().replace(/\s+/g, '-');
  }
  /**
   * trateaza evenimentul on animal image error
   *
   * @param event evenimentul declansat din interfata
   */
  onAnimalImageError(event: Event): void {
    const img = event.target as HTMLImageElement;
    if (!img || img.src.includes(this.defaultAnimalImageUrl)) {
      return;
    }
    img.src = this.defaultAnimalImageUrl;
  }
  /**
   * verifica daca utilizatorul poate modifica inregistrarea
   *
   * @return true daca verificarea este indeplinita, altfel false
   */
  canEdit(): boolean {
    return this.userRole === 'ADMIN';
  }
  /** elibereaza abonarile si resursele folosite de componenta */
  ngOnDestroy(): void {
    this.adoptionPollSubscription?.unsubscribe();
  }
}
