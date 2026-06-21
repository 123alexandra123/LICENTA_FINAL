import { Injectable, OnDestroy } from '@angular/core';
import { BehaviorSubject, Subscription, interval } from 'rxjs';
import { ChatMessage, ChatService } from './chat.service';

export interface UnreadSummary {
  totalCount: number;
  byRole: Record<string, number>;
  bySender: Record<number, { count: number; role: string }>;
}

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

  constructor(private chatService: ChatService) {}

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

  stop(): void {
    this.pollingSub?.unsubscribe();
    this.pollingSub = null;

    this.wsSub?.unsubscribe();
    this.wsSub = null;

    this.currentUserId = null;
    this.summarySubject.next({ totalCount: 0, byRole: {}, bySender: {} });
  }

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

  markConversationAsRead(senderId: number, receiverId: number): void {
    this.chatService.markAllAsRead(senderId, receiverId).subscribe({
      next: () => this.refreshNow(),
      error: () => this.refreshNow()
    });
  }

  hasAnyUnread(): boolean {
    return this.summarySubject.value.totalCount > 0;
  }

  unreadForRole(role: string): number {
    const normalizedRole = role.toUpperCase();
    return this.summarySubject.value.byRole[normalizedRole] || 0;
  }

  unreadForSender(senderId: number): number {
    return this.summarySubject.value.bySender[senderId]?.count || 0;
  }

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

  ngOnDestroy(): void {
    this.stop();
  }
}
