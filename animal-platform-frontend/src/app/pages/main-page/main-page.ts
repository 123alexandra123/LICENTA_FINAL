/** logica frontend din main-page.ts */

import { Component, OnInit, OnDestroy, ViewChild, ElementRef, AfterViewChecked } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { Router, RouterModule } from '@angular/router';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { ChatService, ChatMessage, ChatMessageEvent } from '../../services/chat.service';
import { AuthService } from '../../services/auth.service';
import { UserService } from '../../services/user.service';
import { ContactService, ContactPayload } from '../../services/contact.service';
import { User } from '../../models/user.model';
import { Subscription } from 'rxjs';
import { trigger, state, style, transition, animate } from '@angular/animations';
import { UiDialogService } from '../../services/ui-dialog.service';
import { ChatNotificationService } from '../../services/chat-notification.service';
import { AnimalService } from '../../services/animal.service';
import { Animal } from '../../models/animal.model';
import { API_BASE_URL, resolveBackendUrl } from '../../config/api.config';

/** coordoneaza pagina principala, contactul si conversatiile rapide */
@Component({
  selector: 'app-main-page',
  imports: [NavbarComponent, CommonModule, FormsModule, RouterModule],
  templateUrl: './main-page.html',
  styleUrl: './main-page.scss',
  animations: [
    trigger('slideDown', [
      transition(':enter', [
        style({ height: '0', opacity: 0, overflow: 'hidden' }),
        animate('300ms ease-out', style({ height: '*', opacity: 1 }))
      ]),
      transition(':leave', [
        style({ height: '*', opacity: 1, overflow: 'hidden' }),
        animate('300ms ease-in', style({ height: '0', opacity: 0 }))
      ])
    ])
  ]
})
export class MainPage implements OnInit, OnDestroy, AfterViewChecked {
  showChatModal = false;
  chatMessages: ChatMessage[] = [];
  newMessage = '';
  currentChatType: 'ADOPTION_INFO' | 'MEDICAL_INFO' | null = null;
  currentReceiverId: number | null = null;
  currentReceiverName = '';
  currentReceiverRole = '';
  currentReceiverAvatar: string | null = null;
  loadingMessages = false;
  currentUser: any = null;
  isLoggedIn = false;
  private pollingSubscription?: Subscription;
  private chatEventSubscription?: Subscription;
  private unreadSummarySubscription?: Subscription;
  messageContextMenu: {
    visible: boolean;
    x: number;
    y: number;
    message: ChatMessage | null;
  } = {
    visible: false,
    x: 0,
    y: 0,
    message: null
  };
  editingMessageId: number | null = null;
  editingMessageText = '';
  unreadByRole: Record<string, number> = {};
  unreadBySender: Record<number, { count: number; role: string }> = {};
  totalUnreadCount = 0;


  adminUsers: User[] = [];
  vetUsers: User[] = [];
  normalUsers: User[] = [];
  loadingUsers = false;
  showUsersList = false;
  showVetsList = false;
  showAdminsList = false;
  showAdoptersList = false;
  isSubmittingContact = false;
  contactStatusMessage = '';
  contactStatusType: 'success' | 'error' | '' = '';
  private contactStatusTimer?: ReturnType<typeof setTimeout>;


  wizardStarted = false;
  wizardStep = 0;
  wizardMessages: Array<{type: 'bot' | 'user'; text: string}> = [];
  wizardCurrentOptions: Array<{label: string; value: string; ageMin?: number; ageMax?: number}> = [];
  wizardAnswers: {species: string; breed: string; gender: string; ageMin?: number; ageMax?: number} = {
    species: '', breed: '', gender: '', ageMin: undefined, ageMax: undefined
  };
  wizardTyping = false;
  wizardNoResults = false;
  wizardMatchCount = 0;
  private wizardTypingTimer?: ReturnType<typeof setTimeout>;
  private wizardShouldScroll = false;
  @ViewChild('chatScrollRef') chatScrollRef?: ElementRef<HTMLElement>;

  contactForm: ContactPayload = {
    name: '',
    email: '',
    subject: '',
    message: ''
  };

  contactErrors: { name: string; email: string; subject: string; message: string } = {
    name: '',
    email: '',
    subject: '',
    message: ''
  };

  constructor(
    private chatService: ChatService,
    private authService: AuthService,
    private userService: UserService,
    private contactService: ContactService,
    private uiDialog: UiDialogService,
    private chatNotificationService: ChatNotificationService,
    private router: Router,
    private animalService: AnimalService,
    private http: HttpClient
  ) {}
  /** initializeaza datele si abonarile necesare componentei */
  ngOnInit(): void {
    window.scrollTo(0, 0);


    this.currentUser = this.authService.getCurrentUser();
    this.isLoggedIn = !!this.currentUser;

    if (this.isLoggedIn) {
      this.loadUserLists();

      this.chatNotificationService.start(this.currentUser.id);
      this.unreadSummarySubscription = this.chatNotificationService.summary$.subscribe((summary) => {
        this.totalUnreadCount = summary.totalCount;
        this.unreadByRole = summary.byRole;
        this.unreadBySender = summary.bySender;
      });


      this.chatService.connect(this.currentUser.id);


      this.pollingSubscription = this.chatService.messages$.subscribe({
        next: (message) => {

          if (this.showChatModal &&
              ((message.senderId === this.currentReceiverId && message.receiverId === this.currentUser.id) ||
               (message.senderId === this.currentUser.id && message.receiverId === this.currentReceiverId))) {
            const exists = this.chatMessages.some(m => m.id === message.id);
            if (!exists) {
              this.chatMessages.push(message);
              this.scrollToBottom();
            }

            if (message.senderId === this.currentReceiverId) {
              this.chatNotificationService.markConversationAsRead(this.currentReceiverId!, this.currentUser.id);
            }
          }

          this.chatNotificationService.refreshNow();
        },
        error: (err) => console.error('Error receiving WebSocket message:', err)
      });

      this.chatEventSubscription = this.chatService.messageEvents$.subscribe({
        next: (event) => this.handleChatMessageEvent(event),
        error: (err) => console.error('Error receiving WebSocket message event:', err)
      });
    }
  }
  /** incarca datele pentru load user lists */
  loadUserLists(): void {
    this.loadingUsers = true;

    if (this.currentUser.role === 'ADMIN') {

      this.userService.getUsersByRole('USER').subscribe({
        next: (users) => this.normalUsers = this.sortUsersByName(
          users.filter(u => u.id !== this.currentUser.id)
        ),
        error: (err) => console.error('Error loading users:', err)
      });

      this.userService.getUsersByRole('VET').subscribe({
        next: (vets) => {
          this.vetUsers = this.sortUsersByName(
            vets.filter(v => v.id !== this.currentUser.id)
          );
          this.loadingUsers = false;
        },
        error: (err) => {
          console.error('Error loading vets:', err);
          this.loadingUsers = false;
        }
      });
    } else if (this.currentUser.role === 'VET') {

      this.userService.getUsersByRole('USER').subscribe({
        next: (users) => this.normalUsers = this.sortUsersByName(users),
        error: (err) => console.error('Error loading users:', err)
      });

      this.userService.getUsersByRole('VET').subscribe({
        next: (vets) => this.vetUsers = this.sortUsersByName(
          vets.filter(v => v.id !== this.currentUser.id)
        ),
        error: (err) => console.error('Error loading vets:', err)
      });

      this.userService.getUsersByRole('ADMIN').subscribe({
        next: (admins) => {
          this.adminUsers = this.sortUsersByName(admins);
          this.loadingUsers = false;
        },
        error: (err) => {
          console.error('Error loading admins:', err);
          this.loadingUsers = false;
        }
      });
    } else if (this.currentUser.role === 'USER') {

      this.userService.getUsersByRole('USER').subscribe({
        next: (users) => this.normalUsers = this.sortUsersByName(
          users.filter(u => u.id !== this.currentUser.id)
        ),
        error: (err) => console.error('Error loading users:', err)
      });

      this.userService.getUsersByRole('VET').subscribe({
        next: (vets) => this.vetUsers = this.sortUsersByName(vets),
        error: (err) => console.error('Error loading vets:', err)
      });

      this.userService.getUsersByRole('ADMIN').subscribe({
        next: (admins) => {
          this.adminUsers = this.sortUsersByName(admins);
          this.loadingUsers = false;
        },
        error: (err) => {
          console.error('Error loading admins:', err);
          this.loadingUsers = false;
        }
      });
    }
  }
  /**
   * gestioneaza pasul sort users by name din fluxul componentei
   *
   * @param users lista de utilizatori care trebuie prelucrata
   * @return lista construita pentru afisare sau procesare
   */
  private sortUsersByName(users: User[]): User[] {
    return [...users].sort((first, second) =>
      this.getUserDisplayName(first).localeCompare(
        this.getUserDisplayName(second),
        undefined,
        { sensitivity: 'base' }
      )
    );
  }
  /**
   * intoarce valoarea calculata pentru get user display name
   *
   * @param user utilizatorul pentru care se pregatesc datele afisate
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private getUserDisplayName(user: User): string {
    const fullName = `${user.firstName || ''} ${user.lastName || ''}`.trim();
    return fullName || user.username || '';
  }
  /** elibereaza abonarile si resursele folosite de componenta */
  ngOnDestroy(): void {

    if (this.pollingSubscription) {
      this.pollingSubscription.unsubscribe();
    }

    if (this.unreadSummarySubscription) {
      this.unreadSummarySubscription.unsubscribe();
    }

    if (this.chatEventSubscription) {
      this.chatEventSubscription.unsubscribe();
    }

    this.clearContactStatusTimer();


    this.chatService.disconnect();
  }
  /** gestioneaza pasul scroll to chat din fluxul componentei */
  scrollToChat(): void {
    if (!this.isLoggedIn) {
      void this.uiDialog.alert('You must be logged in to send us a message.', 'Login Required').then(() => {
        this.router.navigate(['/login']);
      });
      return;
    }

    const chatSection = document.querySelector('.chat-buttons-section');
    if (chatSection) {
      chatSection.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  }
  /**
   * descarca ghidul cerut de utilizator
   *
   * @param guidePath calea ghidului care trebuie descarcat
   */
  downloadGuide(guidePath: string): void {
    if (!this.isLoggedIn) {
      void this.uiDialog.alert('You must be logged in to download our free guides.', 'Login Required').then(() => {
        this.router.navigate(['/login']);
      });
      return;
    }

    const filename = guidePath.split('/').pop() || guidePath;
    this.http.get(`${API_BASE_URL}/guides/${encodeURIComponent(filename)}`, { responseType: 'blob' }).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = filename;
        link.click();
        window.URL.revokeObjectURL(url);
        console.info('[Guides] PDF downloaded.');
      },
      error: () => {
        void this.uiDialog.alert('The guide could not be downloaded. Please try again.', 'Download failed');
      }
    });
  }
  /** gestioneaza pasul start adoption chat din fluxul componentei */
  startAdoptionChat(): void {
    if (!this.isLoggedIn) {
      void this.uiDialog.alert('You must be logged in to chat with our team about adoptions.', 'Login Required').then(() => {
        this.router.navigate(['/login']);
      });
      return;
    }


    this.showUsersList = false;
    this.showAdoptersList = false;


    if (this.adminUsers.length === 0) {
      this.userService.getUsersByRole('ADMIN').subscribe({
        next: (admins) => {
          if (admins.length > 0) {
            const admin = admins[0];
            this.currentChatType = 'ADOPTION_INFO';
            this.currentReceiverId = admin.id!;
            this.currentReceiverName = `${admin.firstName || ''} ${admin.lastName || ''}`.trim() || admin.username;
            this.currentReceiverRole = 'ADMIN';
            this.currentReceiverAvatar = this.getAvatarUrl(admin);
            this.openChat();
          } else {
            void this.uiDialog.alert('No admin available', 'Unavailable');
          }
        },
        error: (err) => {
          console.error('Error loading admin:', err);
          void this.uiDialog.alert('Failed to load admin', 'Error');
        }
      });
      return;
    }

    const admin = this.adminUsers[0];
    this.currentChatType = 'ADOPTION_INFO';
    this.currentReceiverId = admin.id!;
    this.currentReceiverName = `${admin.firstName || ''} ${admin.lastName || ''}`.trim() || admin.username;
    this.currentReceiverRole = 'ADMIN';
    this.currentReceiverAvatar = this.getAvatarUrl(admin);
    this.openChat();
  }
  /** comuta starea pentru toggle users list */
  toggleUsersList(): void {
    this.showUsersList = !this.showUsersList;
    if (this.showUsersList) {
      this.showVetsList = false;
      this.showAdminsList = false;
      this.showAdoptersList = false;
    }
  }
  /** comuta starea pentru toggle vets list */
  toggleVetsList(): void {
    this.showVetsList = !this.showVetsList;
    if (this.showVetsList) {
      this.showUsersList = false;
      this.showAdminsList = false;
      this.showAdoptersList = false;
    }
  }
  /** comuta starea pentru toggle admins list */
  toggleAdminsList(): void {
    this.showAdminsList = !this.showAdminsList;
    if (this.showAdminsList) {
      this.showUsersList = false;
      this.showVetsList = false;
      this.showAdoptersList = false;
    }
  }
  /** comuta starea pentru toggle adopters list */
  toggleAdoptersList(): void {
    this.showAdoptersList = !this.showAdoptersList;
    if (this.showAdoptersList) {
      this.showUsersList = false;
      this.showVetsList = false;
      this.showAdminsList = false;
    }
  }
  /**
   * gestioneaza pasul start chat with user din fluxul componentei
   *
   * @param user utilizatorul pentru care se pregatesc datele afisate
   * @param chatType tipul conversatiei care trebuie pornita
   */
  startChatWithUser(user: User, chatType: 'ADOPTION_INFO' | 'MEDICAL_INFO'): void {
    if (!this.isLoggedIn) {
      void this.uiDialog.alert('You must be logged in to start a chat.', 'Login Required').then(() => {
        this.router.navigate(['/login']);
      });
      return;
    }


    this.showUsersList = false;
    this.showVetsList = false;
    this.showAdminsList = false;
    this.showAdoptersList = false;

    this.currentChatType = chatType;
    this.currentReceiverId = user.id!;
    this.currentReceiverName = `${user.firstName || ''} ${user.lastName || ''}`.trim() || user.username;
    this.currentReceiverRole = user.role;
    this.currentReceiverAvatar = this.getAvatarUrl(user);
    this.openChat();
  }
  /** gestioneaza pasul start medical chat din fluxul componentei */
  startMedicalChat(): void {
    if (!this.isLoggedIn) {
      void this.uiDialog.alert('You must be logged in to chat with a veterinarian.', 'Login Required').then(() => {
        this.router.navigate(['/login']);
      });
      return;
    }

    if (this.vetUsers.length === 0) {
      void this.uiDialog.alert('No veterinarians available', 'Unavailable');
      return;
    }

    const vet = this.vetUsers[0];
    this.currentChatType = 'MEDICAL_INFO';
    this.currentReceiverId = vet.id!;
    this.currentReceiverName = `${vet.firstName || ''} ${vet.lastName || ''}`.trim() || vet.username;
    this.currentReceiverRole = 'VET';
    this.currentReceiverAvatar = this.getAvatarUrl(vet);
    this.openChat();
  }
  /** trateaza evenimentul on contact submit */
  onContactSubmit(): void {
    if (!this.isLoggedIn) {
      void this.uiDialog.alert('You must be logged in to send us a message.', 'Login Required').then(() => {
        this.router.navigate(['/login']);
      });
      return;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    this.contactErrors = {
      name: !this.contactForm.name.trim() ? 'Name is required.' : '',
      email: !this.contactForm.email.trim()
        ? 'Email is required.'
        : !emailRegex.test(this.contactForm.email.trim())
          ? 'Please enter a valid email address.'
          : '',
      subject: !this.contactForm.subject.trim() ? 'Subject is required.' : '',
      message: !this.contactForm.message.trim() ? 'Message is required.' : ''
    };

    const hasErrors = Object.values(this.contactErrors).some(e => e !== '');
    if (hasErrors) {
      return;
    }

    const payload: ContactPayload = {
      name: this.contactForm.name.trim(),
      email: this.contactForm.email.trim(),
      subject: this.contactForm.subject.trim(),
      message: this.contactForm.message.trim()
    };

    this.isSubmittingContact = true;
    this.clearContactStatusTimer();
    this.contactStatusType = '';
    this.contactStatusMessage = '';

    this.contactService.sendContactForm(payload).subscribe({
      next: () => {
        this.isSubmittingContact = false;
        this.contactStatusType = 'success';
        this.contactStatusMessage = 'Message sent successfully. We will contact you soon on email.';
        this.contactForm = { name: '', email: '', subject: '', message: '' };
        this.contactErrors = { name: '', email: '', subject: '', message: '' };
        this.scheduleContactStatusClear();
      },
      error: (err) => {
        console.error('Error sending contact form:', err);
        this.isSubmittingContact = false;
        this.contactStatusType = 'error';
        this.contactStatusMessage =
          err?.error?.error ||
          err?.error?.message ||
          'Failed to send your message. Please try again.';
        this.scheduleContactStatusClear();
      }
    });
  }
  /** gestioneaza pasul schedule contact status clear din fluxul componentei */
  private scheduleContactStatusClear(): void {
    this.clearContactStatusTimer();
    this.contactStatusTimer = setTimeout(() => {
      this.contactStatusMessage = '';
      this.contactStatusType = '';
      this.contactStatusTimer = undefined;
    }, 3000);
  }
  /** gestioneaza pasul clear contact status timer din fluxul componentei */
  private clearContactStatusTimer(): void {
    if (this.contactStatusTimer) {
      clearTimeout(this.contactStatusTimer);
      this.contactStatusTimer = undefined;
    }
  }
  /** deschide fereastra conversatiei curente */
  openChat(): void {
    if (!this.currentReceiverId || !this.currentChatType) {
      return;
    }

    this.showChatModal = true;
    this.loadChatMessages();
  }
  /** inchide fereastra conversatiei curente */
  closeChat(): void {
    this.showChatModal = false;
    this.newMessage = '';
    this.chatMessages = [];
    this.currentReceiverAvatar = null;
    this.cancelEditMessage();
    this.closeMessageContextMenu();
  }
  /** incarca istoricul conversatiei selectate */
  loadChatMessages(): void {
    if (!this.currentReceiverId) return;

    this.loadingMessages = true;
    const userId = this.currentUser.id;

    this.chatService.getConversation(userId, this.currentReceiverId).subscribe({
      next: (messages) => {
        this.chatMessages = messages;
        this.loadingMessages = false;
        this.scrollToBottom();


        this.chatNotificationService.markConversationAsRead(this.currentReceiverId!, userId);
      },
      error: (err) => {
        console.error('Error loading messages:', err);
        this.loadingMessages = false;
      }
    });
  }
  /** trimite mesajul curent in conversatie */
  sendChatMessage(): void {
    if (!this.newMessage.trim() || !this.currentReceiverId || !this.currentChatType) {
      return;
    }

    const message: ChatMessage = {
      senderId: this.currentUser.id,
      receiverId: this.currentReceiverId,
      senderName: this.currentUser.firstName + ' ' + this.currentUser.lastName,
      receiverName: this.currentReceiverName,
      senderRole: this.currentUser.role,
      receiverRole: this.currentReceiverRole,
      message: this.newMessage,
      chatType: this.currentChatType
    };


    if (this.chatService.isConnected()) {
      this.chatService.sendMessageViaWebSocket(message);
      this.newMessage = '';
      this.scrollToBottom();
    } else {

      this.chatService.sendMessage(message).subscribe({
        next: (savedMessage) => {
          this.chatMessages.push(savedMessage);
          this.newMessage = '';
          this.scrollToBottom();
        },
        error: (err) => {
          console.error('Error sending message:', err);
          void this.uiDialog.alert('Failed to send message', 'Error');
        }
      });
    }
  }
  /** duce conversatia la ultimul mesaj afisat */
  scrollToBottom(): void {
    setTimeout(() => {
      const chatContainer = document.querySelector('.chat-messages');
      if (chatContainer) {
        chatContainer.scrollTop = chatContainer.scrollHeight;
      }
    }, 100);
  }
  /**
   * verifica starea pentru is sent by current user
   *
   * @param message mesajul de chat verificat sau modificat
   * @return true daca verificarea este indeplinita, altfel false
   */
  isSentByCurrentUser(message: ChatMessage): boolean {
    return message.senderId === this.currentUser?.id;
  }
  /**
   * gestioneaza pasul handle chat message event din fluxul componentei
   *
   * @param event evenimentul declansat din interfata
   */
  private handleChatMessageEvent(event: ChatMessageEvent): void {
    if (!this.showChatModal || !this.isChatEventForActiveConversation(event)) {
      this.chatNotificationService.refreshNow();
      return;
    }

    if (event.type === 'UPDATED' && event.message) {
      this.chatMessages = this.chatMessages.map(message =>
        message.id === event.message!.id ? event.message! : message
      );
      if (this.editingMessageId === event.message.id) {
        this.cancelEditMessage();
      }
    }

    if (event.type === 'DELETED' && event.messageId) {
      this.chatMessages = this.chatMessages.filter(message => message.id !== event.messageId);
      if (this.editingMessageId === event.messageId) {
        this.cancelEditMessage();
      }
    }

    this.chatNotificationService.refreshNow();
  }
  /**
   * verifica starea pentru is chat event for active conversation
   *
   * @param event evenimentul declansat din interfata
   * @return true daca verificarea este indeplinita, altfel false
   */
  private isChatEventForActiveConversation(event: ChatMessageEvent): boolean {
    if (!this.currentReceiverId || !this.currentUser?.id) {
      return false;
    }

    return (
      (event.senderId === this.currentReceiverId && event.receiverId === this.currentUser.id) ||
      (event.senderId === this.currentUser.id && event.receiverId === this.currentReceiverId)
    );
  }
  /**
   * verifica daca mesajul poate fi editat sau sters de utilizator
   *
   * @param message mesajul de chat verificat sau modificat
   * @return true daca verificarea este indeplinita, altfel false
   */
  canModifyMessage(message: ChatMessage | null): boolean {
    return !!message?.id && message.senderId === this.currentUser?.id;
  }
  /**
   * verifica starea pentru is editing message
   *
   * @param message mesajul de chat verificat sau modificat
   * @return true daca verificarea este indeplinita, altfel false
   */
  isEditingMessage(message: ChatMessage): boolean {
    return !!message.id && this.editingMessageId === message.id;
  }
  /**
   * gestioneaza pasul track message by id din fluxul componentei
   *
   * @param index pozitia elementului in lista randata
   * @param message mesajul de chat verificat sau modificat
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  trackMessageById(index: number, message: ChatMessage): number | string {
    return message.id ?? `${message.senderId}-${message.receiverId}-${message.sentAt || index}`;
  }
  /**
   * deschide sectiunea asociata cu open message context menu
   *
   * @param event evenimentul declansat din interfata
   * @param message mesajul de chat verificat sau modificat
   */
  openMessageContextMenu(event: MouseEvent, message: ChatMessage): void {
    event.preventDefault();
    event.stopPropagation();
    this.messageContextMenu = {
      visible: true,
      x: event.clientX,
      y: event.clientY,
      message
    };
  }
  /** inchide sectiunea asociata cu close message context menu */
  closeMessageContextMenu(): void {
    this.messageContextMenu = {
      visible: false,
      x: 0,
      y: 0,
      message: null
    };
  }
  /** copiaza textul mesajului selectat */
  copyMessageFromMenu(): void {
    const text = this.messageContextMenu.message?.message || '';
    if (!text) {
      this.closeMessageContextMenu();
      return;
    }

    if (navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(text).catch(() => this.fallbackCopyText(text));
    } else {
      this.fallbackCopyText(text);
    }

    this.closeMessageContextMenu();
  }
  /** gestioneaza pasul start edit message from menu din fluxul componentei */
  startEditMessageFromMenu(): void {
    const message = this.messageContextMenu.message;
    if (!this.canModifyMessage(message)) {
      this.closeMessageContextMenu();
      return;
    }

    this.editingMessageId = message!.id!;
    this.editingMessageText = message!.message;
    this.closeMessageContextMenu();
  }
  /**
   * salveaza textul modificat al mesajului
   *
   * @param message mesajul de chat verificat sau modificat
   */
  saveEditedMessage(message: ChatMessage): void {
    const text = this.editingMessageText.trim();
    if (!message.id || !text || !this.canModifyMessage(message)) {
      return;
    }

    if (this.chatService.isConnected()) {
      this.chatService.updateMessageViaWebSocket(message.id, this.currentUser.id, text);
      this.cancelEditMessage();
      return;
    }

    this.chatService.updateMessage(message.id, this.currentUser.id, text).subscribe({
      next: (updatedMessage) => {
        this.chatMessages = this.chatMessages.map(m => m.id === updatedMessage.id ? updatedMessage : m);
        this.cancelEditMessage();
        this.chatNotificationService.refreshNow();
      },
      error: (err) => {
        console.error('Error editing message:', err);
        void this.uiDialog.alert('Failed to edit message', 'Error');
      }
    });
  }
  /**
   * trateaza evenimentul on edit keydown
   *
   * @param event evenimentul declansat din interfata
   * @param message mesajul de chat verificat sau modificat
   */
  onEditKeydown(event: KeyboardEvent, message: ChatMessage): void {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.saveEditedMessage(message);
    }
  }
  /** verifica permisiunea pentru cancel edit message */
  cancelEditMessage(): void {
    this.editingMessageId = null;
    this.editingMessageText = '';
  }
  /** sterge mesajul selectat din meniul contextual */
  deleteMessageFromMenu(): void {
    const message = this.messageContextMenu.message;
    if (!this.canModifyMessage(message)) {
      this.closeMessageContextMenu();
      return;
    }

    const messageId = message!.id;
    if (!messageId) {
      this.chatMessages = this.chatMessages.filter(m => m !== message);
      this.closeMessageContextMenu();
      return;
    }

    if (this.chatService.isConnected()) {
      this.chatService.deleteMessageViaWebSocket(messageId, this.currentUser.id);
      this.closeMessageContextMenu();
      return;
    }

    this.chatService.deleteMessage(messageId, this.currentUser.id).subscribe({
      next: () => {
        this.chatMessages = this.chatMessages.filter(m => m.id !== messageId);
        this.closeMessageContextMenu();
        this.chatNotificationService.refreshNow();
      },
      error: (err) => {
        console.error('Error deleting message:', err);
        this.closeMessageContextMenu();
        void this.uiDialog.alert('Failed to delete message', 'Error');
      }
    });
  }
  /**
   * gestioneaza pasul fallback copy text din fluxul componentei
   *
   * @param text textul care trebuie copiat sau prelucrat
   */
  private fallbackCopyText(text: string): void {
    const textarea = document.createElement('textarea');
    textarea.value = text;
    textarea.style.position = 'fixed';
    textarea.style.opacity = '0';
    document.body.appendChild(textarea);
    textarea.select();
    document.execCommand('copy');
    document.body.removeChild(textarea);
  }
  /**
   * construieste adresa sigura pentru fotografia de profil
   *
   * @param user utilizatorul pentru care se pregatesc datele afisate
   * @return adresa pregatita pentru afisare in interfata
   */
  getAvatarUrl(user: User): string | null {
    const avatar = user.avatar?.trim();

    if (!avatar || avatar === 'Dog-Face-icon.png' || avatar.endsWith('/Dog-Face-icon.png')) {
      return '/Dog-Face-icon.png';
    }


    if (avatar.startsWith('http://') || avatar.startsWith('https://')) {
      return avatar;
    }

    if (avatar.startsWith('/') && !avatar.startsWith('/uploads')) {
      return avatar;
    }


    return resolveBackendUrl(avatar);
  }
  /**
   * intoarce valoarea calculata pentru get admin user
   *
   * @return valoarea gasita sau null daca nu exista una potrivita
   */
  getAdminUser(): User | null {
    return this.adminUsers.length > 0 ? this.adminUsers[0] : null;
  }
  /**
   * trateaza evenimentul on key press
   *
   * @param event evenimentul declansat din interfata
   */
  onKeyPress(event: KeyboardEvent): void {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.sendChatMessage();
    }
  }
  /**
   * gestioneaza pasul has unread for role din fluxul componentei
   *
   * @param role rolul folosit pentru filtrare sau verificare
   * @return true daca verificarea este indeplinita, altfel false
   */
  hasUnreadForRole(role: string): boolean {
    const normalizedRole = role.toUpperCase();
    const roleUnread = this.unreadByRole[normalizedRole] || 0;

    if (!this.showChatModal || !this.currentReceiverId) {
      return roleUnread > 0;
    }

    const activePartnerUnread = this.unreadBySender[this.currentReceiverId];
    if (!activePartnerUnread || activePartnerUnread.role !== normalizedRole) {
      return roleUnread > 0;
    }

    return roleUnread - activePartnerUnread.count > 0;
  }
  /**
   * gestioneaza pasul has unread from user din fluxul componentei
   *
   * @param userId id-ul utilizatorului pentru care se lucreaza
   * @return true daca verificarea este indeplinita, altfel false
   */
  hasUnreadFromUser(userId?: number): boolean {
    if (!userId) {
      return false;
    }
    if (this.showChatModal && this.currentReceiverId === userId) {
      return false;
    }
    return (this.unreadBySender[userId]?.count || 0) > 0;
  }
  /**
   * intoarce valoarea calculata pentru get visible total unread
   *
   * @return valoarea numerica folosita de interfata
   */
  getVisibleTotalUnread(): number {
    if (!this.showChatModal || !this.currentReceiverId) {
      return this.totalUnreadCount;
    }
    return Math.max(0, this.totalUnreadCount - (this.unreadBySender[this.currentReceiverId]?.count || 0));
  }
  /** aplica ajustarile care trebuie facute dupa actualizarea interfetei */
  ngAfterViewChecked(): void {
    if (this.wizardShouldScroll) {
      this.wizardShouldScroll = false;
      const el = this.chatScrollRef?.nativeElement;
      if (el) el.scrollTop = el.scrollHeight;
    }
  }
  /** gestioneaza pasul scroll chat to bottom din fluxul componentei */
  private scrollChatToBottom(): void {
    this.wizardShouldScroll = true;
  }
  /** porneste ghidajul pas cu pas pentru gasirea animalelor potrivite */
  startWizard(): void {
    this.wizardAnswers = { species: '', breed: '', gender: '', ageMin: undefined, ageMax: undefined };
    this.wizardMessages = [];
    this.wizardCurrentOptions = [];
    this.wizardNoResults = false;
    this.wizardMatchCount = 0;
    this.wizardStarted = true;
    this.showWizardStep(1);
  }
  /** reseteaza ghidajul la primul pas */
  resetWizard(): void {
    if (this.wizardTypingTimer) clearTimeout(this.wizardTypingTimer);
    this.wizardStarted = false;
    this.wizardStep = 0;
    this.wizardMessages = [];
    this.wizardCurrentOptions = [];
    this.wizardTyping = false;
    this.wizardNoResults = false;
    this.wizardMatchCount = 0;
  }

  /**
   * salveaza optiunea aleasa in ghidaj si trece la pasul urmator
   *
   * @param opt optiunea selectata de utilizator in ghidajul de cautare
   */
  selectWizardOption(opt: {label: string; value: string; ageMin?: number; ageMax?: number}): void {
    this.wizardMessages.push({ type: 'user', text: opt.label });
    this.scrollChatToBottom();
    switch (this.wizardStep) {
      case 1: this.wizardAnswers.species = opt.value; this.showWizardStep(2); break;
      case 2: this.wizardAnswers.breed  = opt.value; this.showWizardStep(3); break;
      case 3: this.wizardAnswers.gender = opt.value; this.showWizardStep(4); break;
      case 4:
        this.wizardAnswers.ageMin = opt.ageMin;
        this.wizardAnswers.ageMax = opt.ageMax;
        this.showWizardStep(5);
        break;
    }
  }
  /**
   * gestioneaza pasul show wizard step din fluxul componentei
   *
   * @param step pasul din ghidul vizual care trebuie afisat
   */
  showWizardStep(step: number): void {
    this.wizardStep = step;
    this.wizardTyping = true;
    this.wizardCurrentOptions = [];
    this.scrollChatToBottom();

    if (step === 1) {
      this.animalService.getDistinctSpecies().subscribe({
        next: (species: string[]) => {
          this.wizardTypingTimer = setTimeout(() => {
            this.wizardTyping = false;
            this.wizardMessages.push({ type: 'bot', text: "Hello! 🐾 I'm PetFinder, your adoption assistant! What type of animal are you looking for?" });
            this.wizardCurrentOptions = [
              ...species.map(s => ({ label: s, value: s })),
              { label: 'Any species', value: '' },
            ];
            this.scrollChatToBottom();
          }, 800);
        },
        error: () => {
          this.wizardTypingTimer = setTimeout(() => {
            this.wizardTyping = false;
            this.wizardMessages.push({ type: 'bot', text: "Hello! 🐾 I'm PetFinder, your adoption assistant! What type of animal are you looking for?" });
            this.wizardCurrentOptions = [{ label: 'Any species', value: '' }];
            this.scrollChatToBottom();
          }, 800);
        }
      });
      return;
    }

    if (step === 2) {
      const obs = this.wizardAnswers.species
        ? this.animalService.getAnimalsBySpecies(this.wizardAnswers.species)
        : this.animalService.getAllAnimals();
      obs.subscribe({
        next: (animals: Animal[]) => {
          const breeds = [...new Set(animals.map(a => a.breed).filter((b): b is string => !!b))].sort();
          this.wizardTypingTimer = setTimeout(() => {
            this.wizardTyping = false;
            this.wizardMessages.push({ type: 'bot', text: 'Do you have a preferred breed in mind?' });
            this.wizardCurrentOptions = [
              { label: '🌟 Any breed', value: '' },
              ...breeds.map(b => ({ label: b, value: b }))
            ];
            this.scrollChatToBottom();
          }, 800);
        },
        error: () => {
          this.wizardTypingTimer = setTimeout(() => {
            this.wizardTyping = false;
            this.wizardMessages.push({ type: 'bot', text: 'Do you have a preferred breed in mind?' });
            this.wizardCurrentOptions = [{ label: '🌟 Any breed', value: '' }];
            this.scrollChatToBottom();
          }, 800);
        }
      });
      return;
    }

    this.wizardTypingTimer = setTimeout(() => {
      this.wizardTyping = false;
      switch (step) {
        case 3:
          this.wizardMessages.push({ type: 'bot', text: 'Great choice! Do you have a gender preference?' });
          this.wizardCurrentOptions = [
            { label: '♂ Male',          value: 'Male'   },
            { label: '♀ Female',        value: 'Female' },
            { label: '💛 No preference', value: ''       },
          ];
          break;
        case 4:
          this.wizardMessages.push({ type: 'bot', text: 'Almost done! What age range are you looking for?' });
          this.wizardCurrentOptions = [
            { label: '🍼 Baby (0–1 year)',    value: 'baby',   ageMin: 0, ageMax: 1 },
            { label: '🌱 Young (1–3 years)',  value: 'young',  ageMin: 1, ageMax: 3 },
            { label: '🌳 Adult (3–7 years)',  value: 'adult',  ageMin: 3, ageMax: 7 },
            { label: '🏆 Senior (7+ years)',  value: 'senior', ageMin: 7, ageMax: undefined },
            { label: '✨ Any age',            value: 'any',    ageMin: undefined, ageMax: undefined },
          ];
          break;
        case 5: {

          this.animalService.getAllAnimals().subscribe({
            next: (animals: Animal[]) => {
              const species = this.wizardAnswers.species.toLowerCase();
              const breed   = this.wizardAnswers.breed.toLowerCase();
              const gender  = this.wizardAnswers.gender.toLowerCase();
              const ageMinM = this.wizardAnswers.ageMin !== undefined ? this.wizardAnswers.ageMin * 12 : undefined;
              const ageMaxM = this.wizardAnswers.ageMax !== undefined ? this.wizardAnswers.ageMax * 12 : undefined;

              const matched = animals.filter(a => {
                const sp = (a.species || '').toLowerCase();
                const br = (a.breed   || '').toLowerCase();
                const ge = (a.gender  || '').toLowerCase();
                const ag = a.age;
                return (!species || sp === species)
                  && (!breed   || br.includes(breed))
                  && (!gender  || ge === gender)
                  && (ageMinM === undefined || (ag !== undefined && ag >= ageMinM))
                  && (ageMaxM === undefined || (ag !== undefined && ag <= ageMaxM));
              });

              this.wizardTyping = false;
              this.wizardNoResults = matched.length === 0;
              this.wizardMatchCount = matched.length;

              if (matched.length === 0) {
                this.wizardMessages.push({ type: 'bot', text: "😔 Sorry, I couldn't find any animals matching your preferences. Try different criteria!" });
              } else {
                this.wizardMessages.push({ type: 'bot', text: `🎉 Great news! I found ${matched.length} animal${matched.length > 1 ? 's' : ''} matching your preferences. Click below to meet them!` });
              }
              this.scrollChatToBottom();
            },
            error: () => {
              this.wizardTyping = false;
              this.wizardMessages.push({ type: 'bot', text: "🎉 Perfect! I've gathered all your preferences. Click below to meet your future companion!" });
              this.scrollChatToBottom();
            }
          });
          return;
        }
      }
      this.scrollChatToBottom();
    }, 800);
  }
  /** navigheaza catre lista de animale cu filtrele potrivite */
  goToAnimals(): void {
    const params: Record<string, string | number> = {};
    if (this.wizardAnswers.species)             params['species'] = this.wizardAnswers.species;
    if (this.wizardAnswers.breed)               params['breed']   = this.wizardAnswers.breed;
    if (this.wizardAnswers.gender)              params['gender']  = this.wizardAnswers.gender;
    if (this.wizardAnswers.ageMin !== undefined) params['ageMin'] = this.wizardAnswers.ageMin;
    if (this.wizardAnswers.ageMax !== undefined) params['ageMax'] = this.wizardAnswers.ageMax;
    void this.router.navigate(['/animals'], { queryParams: params });
  }
}
