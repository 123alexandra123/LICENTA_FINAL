/** logica frontend din chat-notification.service.ts */

import { Injectable, OnDestroy } from '@angular/core';
import { BehaviorSubject, Subscription, interval } from 'rxjs';
import { ChatMessage, ChatService } from './chat.service';
/** grupeaza numarul de mesaje necitite pe roluri si expeditori */
export interface UnreadSummary {
  totalCount: number;
  byRole: Record<string, number>;
  bySender: Record<number, { count: number; role: string }>;
}

/** tine evidenta mesajelor necitite pentru conversatiile utilizatorului */
@Injectable({
  providedIn: 'root'
})
export class ChatNotificationService implements OnDestroy {
  private currentUserId: number | null = null;
  private pollingSub: Subscription | null = null;
  private wsSub: Subscription | null = null;

  private readonly summarySubject = new BehaviorSubject<UnreadSummary>({
    totalCount: 0,
    byRole: {},
    bySender: {}
  });

  readonly summary$ = this.summarySubject.asObservable();

  /**
   * primeste serviciul de chat folosit pentru citirea mesajelor necitite
   *
   * @param chatService serviciul care comunica cu backend-ul pentru mesajele de chat
   */
  constructor(private chatService: ChatService) {}

  /**
   * gestioneaza pasul start din fluxul componentei
   *
   * @param userId id-ul utilizatorului pentru care se lucreaza
   */
  start(userId: number): void {
    if (!userId) {
      return;
    }

    if (this.currentUserId === userId && this.pollingSub) {
      return;
    }

    this.stop();
    this.currentUserId = userId;

    this.refreshNow();

    this.pollingSub = interval(1500).subscribe(() => {
      this.refreshNow();
    });

    this.wsSub = this.chatService.messages$.subscribe((msg) => {
      if (this.currentUserId && msg.receiverId === this.currentUserId) {
        this.refreshNow();
      }
    });
  }
  /** gestioneaza pasul stop din fluxul componentei */
  stop(): void {
    this.pollingSub?.unsubscribe();
    this.pollingSub = null;

    this.wsSub?.unsubscribe();
    this.wsSub = null;

    this.currentUserId = null;
    this.summarySubject.next({ totalCount: 0, byRole: {}, bySender: {} });
  }
  /** gestioneaza pasul refresh now din fluxul componentei */
  refreshNow(): void {
    if (!this.currentUserId) {
      return;
    }

    this.chatService.getUnreadMessages(this.currentUserId).subscribe({
      next: (messages) => {
        this.summarySubject.next(this.buildSummary(messages));
      },
      error: () => {

      }
    });
  }
  /**
   * marcheaza starea pentru mark conversation as read
   *
   * @param senderId id-ul utilizatorului care a trimis mesajul
   * @param receiverId id-ul utilizatorului care primeste mesajul
   */
  markConversationAsRead(senderId: number, receiverId: number): void {
    this.chatService.markAllAsRead(senderId, receiverId).subscribe({
      next: () => this.refreshNow(),
      error: () => this.refreshNow()
    });
  }
  /**
   * gestioneaza pasul has any unread din fluxul componentei
   *
   * @return true daca verificarea este indeplinita, altfel false
   */
  hasAnyUnread(): boolean {
    return this.summarySubject.value.totalCount > 0;
  }
  /**
   * gestioneaza pasul unread for role din fluxul componentei
   *
   * @param role rolul folosit pentru filtrare sau verificare
   * @return valoarea numerica folosita de interfata
   */
  unreadForRole(role: string): number {
    const normalizedRole = role.toUpperCase();
    return this.summarySubject.value.byRole[normalizedRole] || 0;
  }
  /**
   * gestioneaza pasul unread for sender din fluxul componentei
   *
   * @param senderId id-ul utilizatorului care a trimis mesajul
   * @return valoarea numerica folosita de interfata
   */
  unreadForSender(senderId: number): number {
    return this.summarySubject.value.bySender[senderId]?.count || 0;
  }
  /**
   * gestioneaza pasul build summary din fluxul componentei
   *
   * @param messages lista de mesaje folosita pentru calcul
   * @return valoarea calculata de metoda pentru pasul urmator din interfata
   */
  private buildSummary(messages: ChatMessage[]): UnreadSummary {
    const byRole: Record<string, number> = {};
    const bySender: Record<number, { count: number; role: string }> = {};

    for (const msg of messages) {
      const role = (msg.senderRole || '').toUpperCase();
      byRole[role] = (byRole[role] || 0) + 1;

      const senderId = msg.senderId;
      const existing = bySender[senderId];
      if (!existing) {
        bySender[senderId] = {
          count: 1,
          role
        };
      } else {
        existing.count += 1;
      }
    }

    return {
      totalCount: messages.length,
      byRole,
      bySender
    };
  }
  /** elibereaza abonarile si resursele folosite de componenta */
  ngOnDestroy(): void {
    this.stop();
  }
}
