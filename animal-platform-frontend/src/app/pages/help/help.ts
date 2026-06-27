/** logica frontend din help.ts */

import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { AuthService, User } from '../../services/auth.service';

interface HelpAction {
  title: string;
  text: string;
}

interface HelpSection {
  title: string;
  text: string;
  actions: HelpAction[];
}

/** afiseaza ghiduri si instructiuni adaptate rolului utilizatorului */
@Component({
  selector: 'app-help',
  standalone: true,
  imports: [CommonModule, RouterLink, NavbarComponent],
  templateUrl: './help.html',
  styleUrls: ['./help.scss']
})
export class HelpComponent implements OnInit {
  user: User | null = null;
  role = 'USER';
  /** initializeaza datele si abonarile necesare componentei */
  ngOnInit(): void {
    window.scrollTo(0, 0);
    this.user = this.authService.getCurrentUser();
    this.role = (this.user?.role || 'USER').toUpperCase();
  }

  /**
   * primeste serviciul din care se citeste utilizatorul autentificat
   *
   * @param authService serviciul care pastreaza datele contului curent
   */
  constructor(private authService: AuthService) {}

  get roleTitle(): string {
    switch (this.role) {
      case 'ADMIN':
        return 'Manager Help Guide';
      case 'VET':
        return 'Veterinarian Help Guide';
      default:
        return 'Adopter Help Guide';
    }
  }

  get roleIntro(): string {
    switch (this.role) {
      case 'ADMIN':
        return 'A quick guide for coordinating animals, adoption requests, veterinarians, user conversations, and AI-assisted veterinary support.';
      case 'VET':
        return 'Everything you need to work with animal medical histories, medical records, and the AI veterinary assistant.';
      default:
        return 'A simple guide for finding the right animal, sending an adoption request, and following the response.';
    }
  }

  get roleBadge(): string {
    switch (this.role) {
      case 'ADMIN':
        return 'Manager';
      case 'VET':
        return 'Veterinarian';
      default:
        return 'Adopter';
    }
  }

  get sections(): HelpSection[] {
    if (this.role === 'ADMIN') {
      return [
        {
          title: 'Animal Management',
          text: 'From Our Animals, you can search, filter, and open any animal profile. Managers can add new animals, edit information, change photos, and update availability status.',
          actions: [
            { title: 'Add a new animal', text: 'Use the plus button in the animal list to create a new animal profile.' },
            { title: 'Update status', text: 'On the animal page, quickly mark it as Available, Reserved, Adopted, or Medical Treatment.' },
            { title: 'Edit details', text: 'Use Edit to update general information and save the changes in the animal profile.' }
          ]
        },
        {
          title: 'Adoption Requests',
          text: 'Animals with pending adoption requests are highlighted in the list. Open the animal profileto to review, track, approve, reject, or revoke adoption requests.',
          actions: [
            { title: 'Check new requests', text: 'The Adoption Request badge appears on animals that have pending applications.' },
            { title: 'Reply to adopters', text: 'In the Adoption Requests tab, review the message and send the right decision.' },
            { title: 'Keep status accurate', text: 'After approval, update the animal status so availability stays clear.' }
          ]
        },
        {
          title: 'Medical Team and Communication',
          text: 'Managers can create veterinarian accounts, review the vet list, and manage conversations with users securely and efficiently.',
          actions: [
            { title: 'Manage veterinarians', text: 'Our Vets is the manager area for creating, searching, and checking veterinarian accounts.' },
            { title: 'Follow messages', text: 'Contact and Dashboard highlight new conversations about adoption or medical questions.' },
            { title: 'Use AI support when needed', text: 'Vet AI Chat is available for clinical support and case guidance.' }
          ]
        }
      ];
    }

    if (this.role === 'VET') {
      return [
        {
          title: 'Working With Animals',
          text: 'From Our Animals, you can search and filter animals, then open each profile to review general and medical information.',
          actions: [
            { title: 'Find the patient', text: 'Use search and filters by species, status, gender, or age to reach the animal quickly.' },
            { title: 'Review history', text: 'In Medical Info, you can see vaccinations, neutering status, and existing medical records.' },
            { title: 'Check status', text: 'The animal status shows whether it is available, reserved, adopted, or under treatment.' }
          ]
        },
        {
          title: 'Medical Records',
          text: 'Veterinarians can add, edit, and delete medical records for each animal, keeping symptoms, diagnoses and treatments notes organized.',
          actions: [
            { title: 'Add consultations', text: 'In Medical Info, use Add Medical Record for symptoms, diagnosis, treatment, and medication.' },
            { title: 'Update treatment', text: 'Edit a record when new information appears or the medical plan changes.' },
            { title: 'Keep history clear', text: 'Complete the record type and date so the animal evolution is easy to follow.' }
          ]
        },
        {
          title: 'AI-Assisted Diagnosis',
          text: 'The AI Diagnosis tab and Vet AI Chat start a guided consultation with clinical questions and a differential diagnosis report.',
          actions: [
            { title: 'Start the case', text: 'Open the animal profile, go to AI Diagnosis, and begin with the patient details already filled in.' },
            { title: 'Read the report', text: 'Review the primary diagnosis, model confidence, urgency, and recommended investigations.' },
            { title: 'Use AI as support', text: 'AI results are advisory and should be checked against the clinical exam and veterinary expertise.' }
          ]
        }
      ];
    }

    return [
      {
        title: 'Finding the Right Animal',
        text: 'From Our Animals, you can explore shelter animals and narrow the list using the criteria that matter to you. For a guided search, use the Pet Finder chatbot on Home: it helps you find a good match based on your preferences.',
        actions: [
          { title: 'Use the Home chatbot', text: 'The Pet Finder chatbot asks a few questions and opens the animal list with matching filters already applied.' },
          { title: 'Search by name or breed', text: 'Use the search bar for name, breed, or species.' },
          { title: 'Apply filters', text: 'Filter by species, status, gender, or age range to find a compatible animal faster.' }
        ]
      },
      {
        title: 'Adoption Request',
        text: 'If the animal is available, you can send an adoption request directly from its profile. The form helps the shelter understand your home environment, experience, lifestyle, availability, and motivation before reviewing your application.',
        actions: [
          { title: 'Check availability', text: 'The adoption button appears for animals marked as Available.' },
          { title: 'Write a clear message', text: 'In the form, describe your experience, home situation, and why you want to adopt the animal.' },
          { title: 'Submit the application', text: 'After submission, the request goes to the manager for review.' }
        ]
      },
      {
        title: 'Following the Response',
        text: 'After submitting, the Adoption Info tab shows your request status and the manager response. You can return to the same animal profile anytime to see whether the request is still pending, approved, or rejected by the shelter team.',
        actions: [
          { title: 'Pending', text: 'Your request is being reviewed and you should wait for the team decision from the shelter.' },
          { title: 'Approved', text: 'Your request was approved and you will be contacted with the next steps.' },
          { title: 'Rejected', text: 'Your request was not approved; read the manager response for more details.' }
        ]
      }
    ];
  }

  get primaryLink(): string {
    return this.role === 'ADMIN' ? '/our-vets' : '/animals';
  }

  get primaryLabel(): string {
    return this.role === 'ADMIN' ? 'Manage Vets' : 'Our Animals';
  }

  get secondaryLink(): string {
    return '/profile';
  }

  get secondaryLabel(): string {
    return 'My Profile';
  }

  get supportTitle(): string {
    switch (this.role) {
      case 'ADMIN':
        return 'Need to move around the platform?';
      case 'VET':
        return 'Need a quick next step?';
      default:
        return 'Need a quick next step?';
    }
  }

  get supportText(): string {
    switch (this.role) {
      case 'ADMIN':
        return 'Use the navbar to reach the main management areas whenever you need to review animals, check requests, manage veterinarians, or return to the general platform pages.';
      case 'VET':
        return 'Use the main action above to open the animal list, or return Home whenever you want to get back to the general platform overview.';
      default:
        return 'Start with the main action above, or return Home whenever you want to browse, use the Pet Finder chatbot to filter animals, or get back to the shelter overview.';
    }
  }
}
