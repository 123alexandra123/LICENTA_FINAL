/** defineste rutele si regulile de incarcare ale paginilor frontend */

import { Routes } from '@angular/router';
import { MainPage } from './pages/main-page/main-page';
import { Login } from './pages/login/login';
import { Register } from './pages/register/register';
import { ForgotPasswordComponent } from './pages/forgot-password/forgot-password';
import { ResetPasswordComponent } from './pages/reset-password/reset-password';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { AnimalsListComponent } from './pages/animals-list/animals-list';
import { AnimalDetailsComponent } from './pages/animal-details/animal-details';
import { AddAnimalComponent } from './pages/add-animal/add-animal';
import { ProfileComponent } from './pages/profile/profile';
import { VetAiChatComponent } from './pages/vet-ai-chat/vet-ai-chat';
import { OurVetsComponent } from './pages/our-vets/our-vets';
import { HelpComponent } from './pages/help/help';
import { authGuard, loginGuard, adminGuard, vetStaffGuard } from './guards/auth.guard';
/** expune configuratia routes folosita de aplicatie */
export const routes: Routes = [
  { path: '', component: MainPage },
  { path: 'login', component: Login, canActivate: [loginGuard] },
  { path: 'register', component: Register, canActivate: [loginGuard] },
  { path: 'forgot-password', component: ForgotPasswordComponent },
  { path: 'reset-password', component: ResetPasswordComponent },


  { path: 'animals', component: AnimalsListComponent },
  { path: 'animals/add', component: AddAnimalComponent, canActivate: [authGuard, adminGuard] },
  { path: 'animals/:id', component: AnimalDetailsComponent },


  { path: 'profile', component: ProfileComponent, canActivate: [authGuard] },
  { path: 'help', component: HelpComponent, canActivate: [authGuard] },
  { path: 'dashboard', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'admin-dashboard', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'vet-dashboard', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'main-page', component: MainPage, canActivate: [authGuard] },
  { path: 'our-vets', component: OurVetsComponent, canActivate: [authGuard, adminGuard] },


  { path: 'vet-ai-chat', component: VetAiChatComponent, canActivate: [authGuard, vetStaffGuard] },

  { path: '**', redirectTo: '' }
];
