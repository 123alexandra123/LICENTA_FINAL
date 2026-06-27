/** logica frontend din navbar.component.ts */

import { Component, HostListener, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, NavigationEnd } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { UiDialogService } from '../../services/ui-dialog.service';
import { Subscription, filter } from 'rxjs';
import { ChatNotificationService } from '../../services/chat-notification.service';
import { resolveBackendUrl } from '../../config/api.config';

/** gestioneaza bara de navigare, starea autentificarii si adaptarea vizuala la scroll */
@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './navbar.component.html',
  styleUrls: ['./navbar.component.scss']
})
export class NavbarComponent implements OnInit, OnDestroy {
  isLoggedIn = false;
  username = '';
  userRole = '';
  menuOpen = false;
  isOnLightBackground = false;
  activeSection: string | null = null;
  readonly defaultLogo = '/animalcare-logo.svg';
  readonly darkLogo = '/animalcare-logo-dark.svg';
  private readonly defaultAvatar = '/Dog-Face-icon.png';
  private readonly homeSections = ['about', 'features', 'services', 'free-guides', 'contact'];
  hasUnreadContactMessages = false;
  private notificationsSub?: Subscription;
  private routerSub?: Subscription;

  constructor(
    private authService: AuthService,
    private router: Router,
    private uiDialog: UiDialogService,
    private chatNotificationService: ChatNotificationService
  ) {}
  /** initializeaza datele si abonarile necesare componentei */
  ngOnInit(): void {
    this.checkAuthStatus();
    this.updateNavbarContrast();

    this.routerSub = this.router.events.pipe(
      filter(e => e instanceof NavigationEnd)
    ).subscribe((e: any) => {
      const url: string = e.urlAfterRedirects || e.url;
      if (url !== '/' && !url.startsWith('/#')) {
        this.activeSection = null;
      } else {
        setTimeout(() => this.updateActiveSection(), 100);
      }
    });

    setTimeout(() => this.updateActiveSection(), 100);


    this.authService.currentUser$.subscribe(user => {
      this.isLoggedIn = !!user;
      this.username = user?.username || '';
      this.userRole = user?.role || '';

      if (user?.id) {
        this.chatNotificationService.start(user.id);
      } else {
        this.chatNotificationService.stop();
      }
    });

    this.notificationsSub = this.chatNotificationService.summary$.subscribe((summary) => {
      this.hasUnreadContactMessages = summary.totalCount > 0;
    });
  }
  /** elibereaza abonarile si resursele folosite de componenta */
  ngOnDestroy(): void {
    this.notificationsSub?.unsubscribe();
    this.routerSub?.unsubscribe();
  }

  @HostListener('window:scroll')
  @HostListener('window:resize')
  /** trateaza evenimentul on viewport changed */
  onViewportChanged(): void {
    this.updateNavbarContrast();
    this.updateActiveSection();
  }
  /** gestioneaza pasul check auth status din fluxul componentei */
  checkAuthStatus(): void {
    this.isLoggedIn = this.authService.isLoggedIn();
    const user = this.authService.getCurrentUser();
    this.username = user?.username || '';
    this.userRole = user?.role || '';
  }
  /**
   * verifica permisiunea pentru can use vet ai
   *
   * @return true daca verificarea este indeplinita, altfel false
   */
  canUseVetAI(): boolean {
    const role = this.userRole.toUpperCase();
    return this.isLoggedIn && (role === 'VET' || role === 'ADMIN');
  }
  /**
   * verifica permisiunea pentru can access our vets
   *
   * @return true daca verificarea este indeplinita, altfel false
   */
  canAccessOurVets(): boolean {
    if (!this.isLoggedIn) {
      return false;
    }
    const role = this.userRole.toUpperCase();
    return role === 'ADMIN';
  }

  /**
   * duce utilizatorul la profil sau ii cere autentificarea daca nu este logat
   */
  async goToProfile(): Promise<void> {
    if (this.isLoggedIn) {
      this.router.navigate(['/profile']);
    } else {
      await this.uiDialog.alert('Please create an account or login', 'Authentication required');
      this.router.navigate(['/login']);
    }
  }
  /**
   * gestioneaza pasul navigate to section din fluxul componentei
   *
   * @param section sectiunea din pagina catre care se face navigarea
   */
  navigateToSection(section: string): void {
    this.activeSection = section;
    history.replaceState(null, '', '/#' + section);

    if (this.router.url !== '/' && this.router.url !== '') {
      this.router.navigate(['/']).then(() => {
        setTimeout(() => {
          this.scrollToSection(section);
        }, 100);
      });
    } else {
      this.scrollToSection(section);
    }
  }
  /** gestioneaza pasul scroll to top din fluxul componentei */
  scrollToTop(): void {
    this.activeSection = null;
    history.replaceState(null, '', '/');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  get isHomeActive(): boolean {
    return this.isOnHomePage() && !this.activeSection;
  }
  /**
   * verifica starea pentru is on home page
   *
   * @return true daca verificarea este indeplinita, altfel false
   */
  private isOnHomePage(): boolean {
    const url = this.router.url;
    return url === '/' || url === '' || url.startsWith('/#');
  }
  /** actualizeaza datele pentru update active section */
  private updateActiveSection(): void {
    if (!this.isOnHomePage()) return;

    const navbarHeight = 90;
    let activeId: string | null = null;

    for (const sectionId of [...this.homeSections].reverse()) {
      const el = document.getElementById(sectionId);
      if (!el) continue;
      const rect = el.getBoundingClientRect();
      if (rect.top <= navbarHeight) {
        activeId = sectionId;
        break;
      }
    }

    this.activeSection = activeId;
    if (activeId) {
      history.replaceState(null, '', '/#' + activeId);
    } else {
      history.replaceState(null, '', '/');
    }
  }
  /**
   * gestioneaza pasul scroll to section din fluxul componentei
   *
   * @param section sectiunea din pagina catre care se face navigarea
   */
  private scrollToSection(section: string): void {
    const element = document.getElementById(section);
    if (element) {
      element.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  }
  /** inchide sesiunea curenta si readuce utilizatorul la starea neautentificata */
  logout(): void {

    window.scrollTo(0, 0);


    this.authService.logout();
    this.router.navigate(['/']);
  }
  /** comuta starea pentru toggle menu */
  toggleMenu(): void {
    this.menuOpen = !this.menuOpen;
  }
  /** inchide sectiunea asociata cu close menu */
  closeMenu(): void {
    this.menuOpen = false;
  }
  /** actualizeaza datele pentru update navbar contrast */
  private updateNavbarContrast(): void {
    const sampleX = Math.max(1, Math.floor(window.innerWidth / 2));
    const navbarHeight = 72;
    const sampleY = Math.min(window.innerHeight - 1, navbarHeight + 8);

    const elementUnderNavbar = document.elementFromPoint(sampleX, sampleY) as HTMLElement | null;
    if (!elementUnderNavbar) {
      this.isOnLightBackground = false;
      return;
    }

    const bgColor = this.findEffectiveBackgroundColor(elementUnderNavbar) || this.findEffectiveBackgroundColor(document.body);
    this.isOnLightBackground = this.isLightColor(bgColor);
  }
  /**
   * gestioneaza pasul find effective background color din fluxul componentei
   *
   * @param startElement elementul de la care incepe cautarea culorii de fundal
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private findEffectiveBackgroundColor(startElement: HTMLElement | null): string {
    let element: HTMLElement | null = startElement;
    while (element) {
      const bg = window.getComputedStyle(element).backgroundColor;
      if (bg && !this.isTransparentColor(bg)) {
        return bg;
      }
      element = element.parentElement;
    }
    return 'rgb(44, 62, 80)';
  }
  /**
   * verifica starea pentru is transparent color
   *
   * @param color culoarea CSS care trebuie verificata
   * @return true daca verificarea este indeplinita, altfel false
   */
  private isTransparentColor(color: string): boolean {
    return color === 'transparent' || color === 'rgba(0, 0, 0, 0)';
  }
  /**
   * verifica starea pentru is light color
   *
   * @param color culoarea CSS care trebuie verificata
   * @return true daca verificarea este indeplinita, altfel false
   */
  private isLightColor(color: string): boolean {
    const rgb = this.parseRgb(color);
    if (!rgb) {
      return false;
    }
    const [r, g, b] = rgb;
    const luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
    return luminance > 0.72;
  }
  /**
   * gestioneaza pasul parse rgb din fluxul componentei
   *
   * @param color culoarea CSS care trebuie verificata
   * @return valoarea numerica folosita de interfata
   */
  private parseRgb(color: string): [number, number, number] | null {
    const match = color.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)/i);
    if (!match) {
      return null;
    }
    return [Number(match[1]), Number(match[2]), Number(match[3])];
  }
  /**
   * intoarce valoarea calculata pentru get navbar avatar url
   *
   * @return adresa pregatita pentru afisare in interfata
   */
  getNavbarAvatarUrl(): string {
    const user = this.authService.getCurrentUser();
    const avatar = user?.avatar;

    if (!avatar || avatar.trim() === '') {
      return this.defaultAvatar;
    }

    if (avatar === this.defaultAvatar || avatar === '/uploads/avatars/Dog-Face-icon.png') {
      return this.defaultAvatar;
    }

    if (avatar.startsWith('http://') || avatar.startsWith('https://')) {
      return avatar;
    }

    return resolveBackendUrl(avatar);
  }
  /**
   * intoarce valoarea calculata pentru get navbar logo url
   *
   * @return adresa pregatita pentru afisare in interfata
   */
  getNavbarLogoUrl(): string {
    return this.isOnLightBackground && !this.menuOpen ? this.darkLogo : this.defaultLogo;
  }
}
