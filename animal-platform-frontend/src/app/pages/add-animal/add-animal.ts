/** logica frontend din add-animal.ts */

import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AnimalService } from '../../services/animal.service';
import { Animal } from '../../models/animal.model';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { resolveBackendUrl } from '../../config/api.config';

/** gestioneaza formularul prin care administratorul adauga animale noi */
@Component({
  selector: 'app-add-animal',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule, NavbarComponent],
  templateUrl: './add-animal.html',
  styleUrls: ['./add-animal.scss']
})
export class AddAnimalComponent implements OnInit {
  animal: Animal = {
    name: '',
    species: '',
    breed: '',
    age: 0,
    gender: 'Male',
    description: '',
    status: 'Available',
    weight: 0,
    color: '',
    vaccinated: false,
    neutered: false
  };

  selectedFile: File | null = null;
  imagePreview: string | null = null;
  loading = false;
  error = '';
  successMessage = '';

  readonly customSpeciesValue = '__custom_species__';
  speciesOptions: string[] = [];
  selectedSpecies = this.customSpeciesValue;
  customSpecies = '';
  genderOptions = ['Male', 'Female'];
  statusOptions = ['Available', 'Reserved', 'Medical Treatment', 'Adopted'];

  constructor(
    private animalService: AnimalService,
    private router: Router
  ) {}
  /** initializeaza datele si abonarile necesare componentei */
  ngOnInit(): void {
    this.loadSpeciesOptions();
  }
  /** incarca datele pentru load species options */
  private loadSpeciesOptions(): void {
    this.animalService.getDistinctSpecies().subscribe({
      next: (species) => {
        this.speciesOptions = species;
        this.syncSpeciesSelection();
      },
      error: () => {
        this.speciesOptions = ['Dog', 'Cat', 'Rabbit', 'Bird'];
        this.syncSpeciesSelection();
      }
    });
  }
  /** gestioneaza pasul sync species selection din fluxul componentei */
  private syncSpeciesSelection(): void {
    const normalizedCurrent = this.normalizeSpeciesValue(this.animal.species);

    if (normalizedCurrent && this.speciesOptions.includes(normalizedCurrent)) {
      this.selectedSpecies = normalizedCurrent;
      this.animal.species = normalizedCurrent;
      this.customSpecies = '';
      return;
    }

    if (normalizedCurrent) {
      this.selectedSpecies = this.customSpeciesValue;
      this.customSpecies = normalizedCurrent;
      this.animal.species = normalizedCurrent;
      return;
    }

    if (this.speciesOptions.length > 0) {
      this.selectedSpecies = this.speciesOptions[0];
      this.animal.species = this.speciesOptions[0];
      return;
    }

    this.selectedSpecies = this.customSpeciesValue;
    this.animal.species = '';
    this.customSpecies = '';
  }
  /**
   * trateaza evenimentul on species selection change
   *
   * @param selected valoarea selectata de utilizator
   */
  onSpeciesSelectionChange(selected: string): void {
    this.selectedSpecies = selected;

    if (selected === this.customSpeciesValue) {
      this.animal.species = this.normalizeSpeciesValue(this.customSpecies);
      return;
    }

    this.customSpecies = '';
    this.animal.species = selected;
  }
  /**
   * trateaza evenimentul on custom species change
   *
   * @param value valoarea care trebuie curatata sau formatata
   */
  onCustomSpeciesChange(value: string): void {
    this.customSpecies = value;
    this.animal.species = this.normalizeSpeciesValue(value);
  }
  /**
   * gestioneaza pasul normalize species value din fluxul componentei
   *
   * @param value valoarea care trebuie curatata sau formatata
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private normalizeSpeciesValue(value: string): string {
    return (value || '').trim().replace(/\s+/g, ' ');
  }
  /**
   * gestioneaza pasul resolve species for save din fluxul componentei
   *
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private resolveSpeciesForSave(): string {
    if (this.selectedSpecies === this.customSpeciesValue) {
      return this.normalizeSpeciesValue(this.customSpecies);
    }

    return this.normalizeSpeciesValue(this.selectedSpecies);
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

      this.selectedFile = file;
      this.error = '';


      const reader = new FileReader();
      reader.onload = (e: any) => {
        this.imagePreview = e.target.result;
      };
      reader.readAsDataURL(file);
    }
  }
  /** gestioneaza pasul remove image din fluxul componentei */
  removeImage(): void {
    this.selectedFile = null;
    this.imagePreview = null;
  }

  /**
   * valideaza formularul, incarca imaginea daca exista si salveaza animalul in backend
   */
  async saveAnimal(): Promise<void> {
    const resolvedSpecies = this.resolveSpeciesForSave();


    if (!this.animal.name || !resolvedSpecies || !this.animal.gender) {
      this.error = 'Please fill in all required fields (Name, Species, Gender)';
      return;
    }

    this.loading = true;
    this.error = '';
    this.successMessage = '';

    try {

      let imageUrl = '';
      if (this.selectedFile) {
        try {
          const uploadResponse = await this.animalService.uploadAnimalImage(this.selectedFile).toPromise();
          imageUrl = resolveBackendUrl(uploadResponse.imageUrl);
        } catch (uploadError) {
          console.error('Error uploading image:', uploadError);
          this.error = 'Failed to upload image. Please try again.';
          this.loading = false;
          return;
        }
      }


      const animalToCreate = {
        ...this.animal,
        species: resolvedSpecies,
        imageUrl: imageUrl || undefined
      };

      this.animalService.createAnimal(animalToCreate).subscribe({
        next: (createdAnimal) => {
          this.successMessage = 'Animal added successfully!';
          this.loading = false;

          setTimeout(() => {
            this.router.navigate(['/animals']);
          }, 1500);
        },
        error: (err) => {
          console.error('Error creating animal:', err);
          this.error = 'Failed to create animal. Please try again.';
          this.loading = false;
        }
      });
    } catch (error) {
      console.error('Unexpected error:', error);
      this.error = 'An unexpected error occurred. Please try again.';
      this.loading = false;
    }
  }
  /** verifica permisiunea pentru cancel */
  cancel(): void {
    this.router.navigate(['/animals']);
  }
}
