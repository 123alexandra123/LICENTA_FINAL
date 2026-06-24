/** logica frontend din animal-details.ts */

import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AnimalService } from '../../services/animal.service';
import { AuthService } from '../../services/auth.service';
import { AdoptionService, Adoption } from '../../services/adoption.service';
import { MedicalRecordService, MedicalRecord } from '../../services/medical-record.service';
import { Animal } from '../../models/animal.model';
import { User } from '../../models/user.model';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { UiDialogService } from '../../services/ui-dialog.service';
import { VetAiChatComponent } from '../vet-ai-chat/vet-ai-chat';
import { Subscription, interval } from 'rxjs';
import { resolveBackendUrl } from '../../config/api.config';
import { UserService } from '../../services/user.service';

/** gestionează pagina de detalii pentru animal, adopții și fișe medicale */
@Component({
  selector: 'app-animal-details',
  standalone: true,
  imports: [CommonModule, RouterModule, NavbarComponent, FormsModule, VetAiChatComponent],
  templateUrl: './animal-details.html',
  styleUrls: ['./animal-details.scss']
})
export class AnimalDetailsComponent implements OnInit, OnDestroy {
  animal: Animal | null = null;
  loading: boolean = true;
  error: string = '';
  defaultAnimalImageUrl: string = '/Dog-Face-icon.png';

  userRole: string = '';
  userId: number = 0;

  private currentAnimalId: number = 0;
  private refreshSubscription?: Subscription;
  private fragmentSubscription?: Subscription;

  activeTab: string = 'general';


  shelterContact = {
    addressLine1: '123 Animal Care Street',
    addressLine2: 'Pet City, PC 12345',
    phone: '+40726438272',
    email: 'info.animalcareprogram@gmail.com',
    hoursWeek: 'Mon-Fri: 8AM-6PM',
    hoursWeekend: 'Weekend: 9AM-5PM'
  };


  isEditMode: boolean = false;
  editedAnimal: Animal | null = null;


  adoptionMessage: string = '';
  showAdoptionModal: boolean = false;
  adoptionRequests: Adoption[] = [];
  adoptionRequestUsers = new Map<number, User>();
  loadingAdoptions: boolean = false;
  userAdoptionRequest: Adoption | null = null;


  medicalRecords: MedicalRecord[] = [];
  selectedMedicalRecord: MedicalRecord | null = null;
  medicalRecordCreators = new Map<number, User>();
  showMedicalModal: boolean = false;
  editingMedicalRecord: MedicalRecord | null = null;
  newMedicalRecord: MedicalRecord = {
    animalId: 0,
    vetId: 0,
    recordType: 'CHECKUP',
    isAiDiagnosis: false
  };

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private animalService: AnimalService,
    private authService: AuthService,
    private adoptionService: AdoptionService,
    private medicalRecordService: MedicalRecordService,
    private userService: UserService,
    private uiDialog: UiDialogService
  ) {}
  /** inițializează datele și abonările necesare componentei */
  ngOnInit(): void {
    window.scrollTo(0, 0);

    const user = this.authService.getCurrentUser();
    this.userRole = user?.role || 'USER';
    this.userId = user?.id || 0;

    this.fragmentSubscription = this.route.fragment.subscribe(fragment => {
      this.activeTab = this.normalizeTab(fragment);
    });

    this.route.params.subscribe(params => {
      const id = +params['id'];
      this.currentAnimalId = id;
      this.refreshSubscription?.unsubscribe();
      this.loadAnimal(id);
      this.refreshSubscription = interval(5000).subscribe(() => {
        if (this.currentAnimalId && !this.loading) {
          this.silentRefreshData(this.currentAnimalId);
        }
      });
    });
  }
  /** încarcă animalul și datele auxiliare afișate în pagină */
  loadAnimal(id: number): void {
    this.loading = true;
    this.animalService.getAnimalById(id).subscribe({
      next: (data) => {
        this.animal = data;
        this.editedAnimal = { ...data };
        this.newMedicalRecord.animalId = id;
        this.loading = false;


        if (this.isLoggedIn()) {
          this.loadMedicalRecords(id);
        }


        if (this.userRole === 'ADMIN') {
          this.loadAdoptionRequests(id);
        }


        if (this.isUser()) {
          this.loadUserAdoptionRequest(id);
        }
      },
      error: (err) => {
        console.error('Error loading animal:', err);
        this.error = 'Failed to load animal details.';
        this.loading = false;
      }
    });
  }
  /** gestionează pasul set active tab din fluxul componentei */
  setActiveTab(tab: string): void {
    this.activeTab = this.normalizeTab(tab);
    this.router.navigate([], {
      relativeTo: this.route,
      fragment: this.activeTab,
      queryParamsHandling: 'preserve',
      replaceUrl: true,
    });
  }
  /** gestionează pasul normalize tab din fluxul componentei */
  private normalizeTab(tab: string | null | undefined): string {
    const requested = (tab || 'general').trim();
    const availableTabs = ['general', 'medical'];

    if (this.isUser()) {
      availableTabs.push('adoption', 'shelter');
    }

    if (this.canEdit()) {
      availableTabs.push('adoptions');
    }

    if (this.isVet()) {
      availableTabs.push('ai-diagnosis');
    }

    return availableTabs.includes(requested) ? requested : 'general';
  }
  /** formatează vârsta animalului pentru afișare */
  getAgeDisplay(ageInMonths: number | undefined): string {
    if (!ageInMonths) return 'Unknown';
    if (ageInMonths < 12) {
      return `${ageInMonths} months`;
    }
    const years = Math.floor(ageInMonths / 12);
    const months = ageInMonths % 12;
    return months > 0 ? `${years} years ${months} months` : `${years} years`;
  }
  /** verifică dacă utilizatorul poate modifica înregistrarea */
  canEdit(): boolean {
    return this.userRole === 'ADMIN';
  }
  /** verifică dacă utilizatorul poate șterge înregistrarea */
  canDelete(): boolean {
    return this.userRole === 'ADMIN';
  }
  /** verifică dacă există o sesiune validă în browser */
  isLoggedIn(): boolean {
    return this.authService.isLoggedIn();
  }
  /** gestionează pasul go to login din fluxul componentei */
  goToLogin(): void {
    this.router.navigate(['/login']);
  }
  /** gestionează pasul silent refresh data din fluxul componentei */
  silentRefreshData(id: number): void {
    if (this.activeTab === 'adoptions') {
      return;
    }

    this.animalService.getAnimalById(id).subscribe({
      next: (data) => {
        this.animal = data;
        if (!this.isEditMode) {
          this.editedAnimal = { ...data };
        }
        if (this.isLoggedIn()) {
          this.loadMedicalRecords(id);
        }
        if (this.userRole === 'ADMIN') {
          this.loadAdoptionRequests(id);
        }
        if (this.isUser()) {
          this.loadUserAdoptionRequest(id);
        }
      },
      error: () => {}
    });
  }
  /** eliberează abonările și resursele folosite de componentă */
  ngOnDestroy(): void {
    this.refreshSubscription?.unsubscribe();
    this.fragmentSubscription?.unsubscribe();
  }
  /** verifică starea pentru is vet */
  isVet(): boolean {
    return this.userRole === 'VET' || this.userRole === 'ADMIN';
  }
  /** verifică starea pentru is user */
  isUser(): boolean {
    return this.userRole === 'USER';
  }
  /** gestionează pasul enable edit mode din fluxul componentei */
  enableEditMode(): void {
    this.isEditMode = true;
    this.editedAnimal = { ...this.animal! };
  }
  /** verifică permisiunea pentru cancel edit */
  cancelEdit(): void {
    this.isEditMode = false;
    this.editedAnimal = { ...this.animal! };
  }
  /** salvează modificările făcute asupra animalului */
  saveAnimal(): void {
    if (!this.editedAnimal || !this.animal?.id) return;
    this.loading = true;

    this.animalService.updateAnimal(this.animal.id, this.editedAnimal).subscribe({
      next: (updated) => {
        this.animal = updated;
        this.editedAnimal = { ...updated };
        this.isEditMode = false;
        this.loading = false;
        void this.uiDialog.alert('Animal updated successfully!', 'Success');
      },
      error: (err) => {
        console.error('Error updating animal:', err);
        this.loading = false;
        void this.uiDialog.alert('Failed to update animal', 'Error');
      }
    });
  }
  /** întoarce valoarea calculată pentru get animal image url */
  getAnimalImageUrl(): string {
    if (this.isEditMode) {
      return this.editedAnimal?.imageUrl || this.defaultAnimalImageUrl;
    }
    return this.animal?.imageUrl || this.defaultAnimalImageUrl;
  }
  /** verifică starea pentru is default animal image */
  isDefaultAnimalImage(): boolean {
    const url = this.isEditMode ? this.editedAnimal?.imageUrl : this.animal?.imageUrl;
    return !url ||
      url === '' ||
      url === this.defaultAnimalImageUrl ||
      url === '/Dog-Face-icon.png';
  }
  /** tratează evenimentul on animal image selected */
  onAnimalImageSelected(event: any): void {
    const file = event.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith('image/')) {
      void this.uiDialog.alert('Please select an image file', 'Validation');
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      void this.uiDialog.alert('File size must be less than 5MB', 'Validation');
      return;
    }

    if (!this.animal?.id) {
      void this.uiDialog.alert('Animal not loaded yet', 'Error');
      return;
    }

    const animalId = this.animal.id;
    this.loading = true;
    this.animalService.uploadAnimalImage(file).subscribe({
      next: (response) => {
        const imageUrl = `${resolveBackendUrl(response.imageUrl)}?t=${Date.now()}`;
        const payload: Animal = this.isEditMode && this.editedAnimal
          ? { ...this.editedAnimal, imageUrl }
          : { ...this.animal!, imageUrl };

        this.animalService.updateAnimal(animalId, payload).subscribe({
          next: (updated) => {
            this.animal = updated;
            if (this.isEditMode) {
              this.editedAnimal = { ...updated };
            }
            this.loading = false;
            void this.uiDialog.alert('Animal photo updated successfully!', 'Success');
          },
          error: (err) => {
            console.error('Error saving animal image URL:', err);
            this.loading = false;
            void this.uiDialog.alert('Failed to save animal photo', 'Error');
          }
        });
      },
      error: (err) => {
        console.error('Error uploading animal image:', err);
        this.loading = false;
        void this.uiDialog.alert('Failed to upload animal photo', 'Error');
      }
    });

    event.target.value = '';
  }

  async removeAnimalImage(): Promise<void> {
    if (!this.animal?.id || this.isDefaultAnimalImage()) return;

    const shouldDelete = await this.uiDialog.confirm(
      'Are you sure you want to use the default photo for this animal?',
      'Delete animal photo'
    );

    if (!shouldDelete) return;

    this.loading = true;
    const payload: Animal = this.isEditMode && this.editedAnimal
      ? { ...this.editedAnimal, imageUrl: '' }
      : { ...this.animal, imageUrl: '' };

    this.animalService.updateAnimal(this.animal.id, payload).subscribe({
      next: (updated) => {
        this.animal = updated;
        if (this.isEditMode) {
          this.editedAnimal = { ...updated };
        }
        this.loading = false;
        void this.uiDialog.alert('Animal photo removed successfully!', 'Success');
      },
      error: (err) => {
        console.error('Error removing animal photo:', err);
        this.loading = false;
        void this.uiDialog.alert('Failed to remove animal photo', 'Error');
      }
    });
  }

  async deleteAnimal(): Promise<void> {
    if (!this.animal?.id) return;

    const shouldDelete = await this.uiDialog.confirm(
      'Are you sure you want to delete this animal? This action cannot be undone.',
      'Delete animal'
    );

    if (!shouldDelete) {
      return;
    }

    this.animalService.deleteAnimal(this.animal.id).subscribe({
      next: () => {
        void this.uiDialog.alert('Animal deleted successfully', 'Success');
        this.router.navigate(['/animals']);
      },
      error: (err) => {
        console.error('Error deleting animal:', err);
        void this.uiDialog.alert('Failed to delete animal', 'Error');
      }
    });
  }
  /** trimite noua stare a animalului către backend */
  changeStatus(newStatus: string): void {
    if (!this.animal?.id) return;

    this.animalService.updateAnimalStatus(this.animal.id, newStatus).subscribe({
      next: (updated) => {
        this.animal = updated;
        void this.uiDialog.alert('Status updated successfully!', 'Success');
      },
      error: (err) => {
        console.error('Error updating status:', err);
        void this.uiDialog.alert('Failed to update status', 'Error');
      }
    });
  }


  async openAdoptionModal(): Promise<void> {
    if (!this.authService.getCurrentUser()) {
      await this.uiDialog.alert(
        'You must be logged in to submit an adoption request.',
        'Login Required'
      );
      this.router.navigate(['/login']);
      return;
    }

    if (this.userAdoptionRequest) {
      await this.uiDialog.alert(
        `You already have an adoption request for this animal. Current status: ${this.userAdoptionRequest.status}.`,
        'Adoption request already sent'
      );
      return;
    }

    this.adoptionMessage = '';
    this.showAdoptionModal = true;
  }
  /** închide secțiunea asociată cu close adoption modal */
  closeAdoptionModal(): void {
    this.showAdoptionModal = false;
    this.adoptionMessage = '';
  }
  /** trimite mesajul prin care utilizatorul solicită adopția */
  submitAdoptionRequest(): void {
    if (!this.animal?.id || !this.adoptionMessage.trim()) {
      void this.uiDialog.alert('Please provide a message with your adoption request', 'Validation');
      return;
    }

    const adoption: Adoption = {
      animalId: this.animal.id,
      userId: this.userId,
      status: 'PENDING',
      message: this.adoptionMessage
    };

    this.adoptionService.createAdoptionRequest(adoption).subscribe({
      next: (created) => {
        this.userAdoptionRequest = created;
        void this.uiDialog.alert('Adoption request submitted successfully! The admin will review it soon.', 'Success');
        this.closeAdoptionModal();
        if (this.animal?.id) {
          this.loadUserAdoptionRequest(this.animal.id);
        }
      },
      error: (err) => {
        console.error('Error submitting adoption request:', err);
        const message = err?.status === 409
          ? 'You already have an adoption request for this animal.'
          : 'Failed to submit adoption request';
        void this.uiDialog.alert(message, 'Error');
      }
    });
  }
  /** încarcă cererile de adopție asociate animalului */
  loadAdoptionRequests(animalId: number): void {
    if (this.adoptionRequests.length === 0) {
      this.loadingAdoptions = true;
    }

    this.adoptionService.getAdoptionsByAnimal(animalId).subscribe({
      next: (requests) => {
        this.adoptionRequests = requests;
        this.loadAdoptionRequestUsers(requests);
        this.loadingAdoptions = false;
      },
      error: (err) => {
        console.error('Error loading adoption requests:', err);
        this.loadingAdoptions = false;
      }
    });
  }
  /** încarcă datele pentru load adoption request users */
  private loadAdoptionRequestUsers(requests: Adoption[]): void {
    const userIds = Array.from(new Set(
      requests
        .map(request => request.userId)
        .filter(id => !!id && !this.adoptionRequestUsers.has(id))
    ));

    userIds.forEach(id => {
      this.userService.getUserById(id).subscribe({
        next: (user) => this.adoptionRequestUsers.set(id, user),
        error: (err) => console.error('Error loading adoption requester:', err)
      });
    });
  }
  /** întoarce valoarea calculată pentru get adoption requester display */
  getAdoptionRequesterDisplay(request: Adoption): string {
    const user = this.adoptionRequestUsers.get(request.userId);
    if (!user) {
      return 'Loading...';
    }

    return user.username;
  }
  /** încarcă datele pentru load user adoption request */
  loadUserAdoptionRequest(animalId: number): void {
    if (!this.userId) {
      this.userAdoptionRequest = null;
      return;
    }

    this.adoptionService.getAdoptionsByUser(this.userId).subscribe({
      next: (requests) => {
        this.userAdoptionRequest = this.selectCurrentAnimalAdoptionRequest(requests, animalId);
      },
      error: (err) => {
        console.error('Error loading user adoption request:', err);
        this.userAdoptionRequest = null;
      }
    });
  }
  /** gestionează pasul select current animal adoption request din fluxul componentei */
  private selectCurrentAnimalAdoptionRequest(requests: Adoption[], animalId: number): Adoption | null {
    const statusPriority: Record<Adoption['status'], number> = {
      APPROVED: 3,
      PENDING: 2,
      REJECTED: 1
    };

    return requests
      .filter(req => req.animalId === animalId)
      .sort((a, b) => {
        const statusDiff = statusPriority[b.status] - statusPriority[a.status];
        if (statusDiff !== 0) return statusDiff;

        const dateA = a.requestDate ? new Date(a.requestDate).getTime() : 0;
        const dateB = b.requestDate ? new Date(b.requestDate).getTime() : 0;
        return dateB - dateA;
      })[0] || null;
  }

  async approveAdoption(adoptionId: number | undefined): Promise<void> {
    if (!adoptionId) return;

    const responseMessage = await this.uiDialog.prompt(
      'Enter a message for the adopter:',
      'Approve adoption'
    );
    if (responseMessage === null) return;

    this.adoptionService.approveAdoption(adoptionId, responseMessage).subscribe({
      next: () => {
        void this.uiDialog.alert('Adoption approved!', 'Success');
        if (this.animal?.id) {
          this.loadAdoptionRequests(this.animal.id);
          this.changeStatus('Reserved');
        }
      },
      error: (err) => {
        console.error('Error approving adoption:', err);
        void this.uiDialog.alert('Failed to approve adoption', 'Error');
      }
    });
  }

  async rejectAdoption(adoptionId: number | undefined): Promise<void> {
    if (!adoptionId) return;

    const responseMessage = await this.uiDialog.prompt(
      'Enter a reason for rejection:',
      'Reject adoption'
    );
    if (responseMessage === null) return;

    this.adoptionService.rejectAdoption(adoptionId, responseMessage).subscribe({
      next: () => {
        void this.uiDialog.alert('Adoption rejected', 'Success');
        if (this.animal?.id) {
          this.loadAdoptionRequests(this.animal.id);
        }
      },
      error: (err) => {
        console.error('Error rejecting adoption:', err);
        void this.uiDialog.alert('Failed to reject adoption', 'Error');
      }
    });
  }

  async revokeApproval(adoptionId: number | undefined): Promise<void> {
    if (!adoptionId) return;

    const confirmed = await this.uiDialog.confirm(
      'Revert this approval back to PENDING? The animal will be marked as Available again.',
      'Revoke Approval',
      'Yes, Revoke',
      'Cancel'
    );
    if (!confirmed) return;

    this.adoptionService.revokeApprovalAdoption(adoptionId, 'Approval revoked by admin').subscribe({
      next: () => {
        void this.uiDialog.alert('Approval revoked. Request is now PENDING again.', 'Done');
        if (this.animal?.id) {
          this.loadAdoptionRequests(this.animal.id);
          this.changeAnimalStatusSilent('Available');
        }
      },
      error: (err) => {
        console.error('Error revoking approval:', err);
        void this.uiDialog.alert('Failed to revoke approval', 'Error');
      }
    });
  }

  async cleanRejectedAdoptionRequests(): Promise<void> {
    if (!this.animal?.id) return;

    const confirmed = await this.uiDialog.confirm(
      `Clean all rejected adoption requests for ${this.animal.name}? Pending and approved requests will remain unchanged.`,
      'Clean adoption requests',
      'Clean',
      'Cancel'
    );
    if (!confirmed) return;

    this.adoptionService.cleanRejectedAdoptionsForAnimal(this.animal.id).subscribe({
      next: (response) => {
        const deletedCount = response.deletedCount || 0;
        const message = deletedCount > 0
          ? `${deletedCount} rejected adoption request${deletedCount === 1 ? '' : 's'} cleaned.`
          : 'There are no rejected adoption requests to clean.';
        void this.uiDialog.alert(message, 'Done');
        if (this.animal?.id) {
          this.loadAdoptionRequests(this.animal.id);
        }
      },
      error: (err) => {
        console.error('Error cleaning rejected adoption requests:', err);
        void this.uiDialog.alert('Failed to clean rejected adoption requests', 'Error');
      }
    });
  }
  /** gestionează pasul change animal status silent din fluxul componentei */
  changeAnimalStatusSilent(newStatus: string): void {
    if (!this.animal?.id) return;
    this.animalService.updateAnimalStatus(this.animal.id, newStatus).subscribe({
      next: (updated) => { this.animal = updated; },
      error: (err) => console.error('Error updating animal status:', err)
    });
  }
  /** încarcă fișele medicale ale animalului */
  loadMedicalRecords(animalId: number): void {
    this.medicalRecordService.getRecordsByAnimal(animalId).subscribe({
      next: (records) => {
        this.medicalRecords = records;
        this.loadMedicalRecordCreators(records);
      },
      error: (err) => {
        console.error('Error loading medical records:', err);
      }
    });
  }
  /** încarcă datele pentru load medical record creators */
  private loadMedicalRecordCreators(records: MedicalRecord[]): void {
    const creatorIds = Array.from(new Set(
      records
        .map(record => record.vetId)
        .filter(id => !!id && !this.medicalRecordCreators.has(id))
    ));

    creatorIds.forEach(id => {
      this.userService.getUserById(id).subscribe({
        next: (user) => this.medicalRecordCreators.set(id, user),
        error: (err) => console.error('Error loading medical record creator:', err)
      });
    });
  }
  /** întoarce valoarea calculată pentru get medical record creator display */
  getMedicalRecordCreatorDisplay(record: MedicalRecord): string {
    const creator = this.medicalRecordCreators.get(record.vetId);
    if (!creator) {
      return 'Created by: Loading...';
    }

    const fullName = `${creator.firstName || ''} ${creator.lastName || ''}`.trim() || creator.username;
    return `Created by: ${fullName} (${this.getCreatorRoleLabel(creator.role)})`;
  }
  /** întoarce valoarea calculată pentru get medical record type display */
  getMedicalRecordTypeDisplay(record: MedicalRecord): string {
    if (record.recordType === 'OTHER' && record.notes?.trim()) {
      return record.notes.trim();
    }

    return record.recordType;
  }
  /** întoarce valoarea calculată pentru get creator role label */
  private getCreatorRoleLabel(role: string): string {
    if (role === 'ADMIN') return 'Manager';
    if (role === 'VET') return 'Vet';
    return role;
  }
  /** deschide secțiunea asociată cu open medical modal */
  openMedicalModal(record?: MedicalRecord): void {
    if (record) {
      this.editingMedicalRecord = { ...record };
    } else {
      this.editingMedicalRecord = {
        animalId: this.animal?.id || 0,
        vetId: this.userId,
        recordType: 'CHECKUP',
        notes: '',
        isAiDiagnosis: false
      };
    }
    this.showMedicalModal = true;
  }
  /** închide secțiunea asociată cu close medical modal */
  closeMedicalModal(): void {
    this.showMedicalModal = false;
    this.editingMedicalRecord = null;
  }
  /** gestionează pasul select medical record din fluxul componentei */
  selectMedicalRecord(record: MedicalRecord): void {
    this.selectedMedicalRecord = this.selectedMedicalRecord?.id === record.id ? null : record;
  }
  /** tratează evenimentul on medical record type change */
  onMedicalRecordTypeChange(recordType: MedicalRecord['recordType']): void {
    if (this.editingMedicalRecord && recordType !== 'OTHER') {
      this.editingMedicalRecord.notes = '';
    }
  }
  /** salvează o fișă medicală nouă sau modificată */
  saveMedicalRecord(): void {
    if (!this.editingMedicalRecord) return;

    if (
      this.editingMedicalRecord.recordType === 'OTHER' &&
      !this.editingMedicalRecord.notes?.trim()
    ) {
      void this.uiDialog.alert('Please describe what the Other medical record type means.', 'Other details required');
      return;
    }

    if (this.editingMedicalRecord.id) {

      this.medicalRecordService.updateRecord(this.editingMedicalRecord.id, this.editingMedicalRecord).subscribe({
        next: () => {
          void this.uiDialog.alert('Medical record updated successfully!', 'Success');
          this.closeMedicalModal();
          if (this.animal?.id) {
            this.loadMedicalRecords(this.animal.id);
          }
        },
        error: (err) => {
          console.error('Error updating medical record:', err);
          void this.uiDialog.alert('Failed to update medical record', 'Error');
        }
      });
    } else {

      this.medicalRecordService.createRecord(this.editingMedicalRecord).subscribe({
        next: () => {
          void this.uiDialog.alert('Medical record added successfully!', 'Success');
          this.closeMedicalModal();
          if (this.animal?.id) {
            this.loadMedicalRecords(this.animal.id);
          }
        },
        error: (err) => {
          console.error('Error adding medical record:', err);
          void this.uiDialog.alert('Failed to add medical record', 'Error');
        }
      });
    }
  }

  async deleteMedicalRecord(recordId: number | undefined): Promise<void> {
    if (!recordId) return;

    const shouldDelete = await this.uiDialog.confirm(
      'Are you sure you want to delete this medical record?',
      'Delete medical record'
    );

    if (!shouldDelete) {
      return;
    }

    this.medicalRecordService.deleteRecord(recordId).subscribe({
      next: () => {
        void this.uiDialog.alert('Medical record deleted successfully!', 'Success');
        if (this.animal?.id) {
          this.loadMedicalRecords(this.animal.id);
        }
      },
      error: (err) => {
        console.error('Error deleting medical record:', err);
        void this.uiDialog.alert('Failed to delete medical record', 'Error');
      }
    });
  }

}

