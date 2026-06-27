/** logica frontend din dashboard.component.ts */

import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService, User } from '../../services/auth.service';
import { ChatService, ChatMessage, ChatMessageEvent, ConversationPartner } from '../../services/chat.service';
import { Subscription } from 'rxjs';
import { UiDialogService } from '../../services/ui-dialog.service';

@Component({
  selector: 'app-dashboard',
  imports: [CommonModule, RouterLink, FormsModule],
  template: `
    <div class="dashboard-container">
      <header class="dashboard-header">
        <h1>🐾 Animal Care Dashboard</h1>
        <div class="user-info">
          <span class="welcome">Welcome, {{ user?.username }}!</span>
          <span class="role-badge" [class]="user?.role?.toLowerCase()">{{ user?.role }}</span>
          <button (click)="logout()" class="logout-btn">Logout</button>
        </div>
      </header>

      <main class="dashboard-content">
        <div class="dashboard-card">
          <h2>✅ Login Successful!</h2>
          <p>You have successfully logged in to the Animal Care platform.</p>

          <div class="user-details">
            <h3>Your Account Details:</h3>
            <ul>
              <li><strong>ID:</strong> {{ user?.id }}</li>
              <li><strong>Username:</strong> {{ user?.username }}</li>
              <li><strong>Email:</strong> {{ user?.email }}</li>
              <li><strong>Role:</strong> {{ user?.role }}</li>
              <li><strong>Joined:</strong> {{ user?.createdAt | date:'medium' }}</li>
            </ul>
          </div>

          <div class="role-specific-content">
            <div *ngIf="user?.role === 'ADMIN' || user?.role === 'VET'" class="chat-section">
              <h3>💬 Chat Messages</h3>
              <p>Manage your conversations with users</p>

              <div class="conversations-list" *ngIf="conversationPartners.length > 0">
                <div *ngFor="let partner of conversationPartners"
                     class="conversation-item"
                     (click)="openChatWithUser(partner)">
                  <div class="conversation-header">
                    <span class="partner-name">{{ partner.userName }}</span>
                    <span class="partner-role" [class]="partner.userRole.toLowerCase()">
                      {{ partner.userRole }}
                    </span>
                    <span class="chat-type-badge" [class]="partner.chatType.toLowerCase()">
                      {{ partner.chatType === 'ADOPTION_INFO' ? '🏠 Adoption' : '🩺 Medical' }}
                    </span>
                  </div>
                  <div class="last-message">{{ partner.lastMessage }}</div>
                  <div class="conversation-footer">
                    <span class="last-time">{{ partner.lastMessageTime | date:'short' }}</span>
                    <span class="unread-badge" *ngIf="partner.unreadCount > 0">
                      {{ partner.unreadCount }}
                    </span>
                  </div>
                </div>
              </div>

              <div *ngIf="conversationPartners.length === 0" class="no-conversations">
                <p>No conversations yet. Users will appear here when they start a chat.</p>
              </div>
            </div>

            <div *ngIf="user?.role === 'ADMIN'" class="admin-section">
              <h3>🛠️ Manager Features</h3>
              <p>As a platform manager, you have access to:</p>
              <ul>
                <li>User management</li>
                <li>Veterinarian coordination</li>
                <li>All animal records</li>
                <li>Adoption request management</li>
              </ul>
            </div>

            <div *ngIf="user?.role === 'VET'" class="vet-section">
              <h3>🩺 Veterinarian Features</h3>
              <p>As a veterinarian, you can:</p>
              <ul>
                <li>Manage medical records</li>
                <li>Schedule treatments</li>
                <li>Update health status</li>
                <li>Generate medical reports</li>
              </ul>
            </div>

            <div *ngIf="user?.role === 'USER'" class="user-section">
              <h3>❤️ Pet Adopter Features</h3>
              <p>As a pet adopter, you can:</p>
              <ul>
                <li>Browse available animals</li>
                <li>Submit adoption applications</li>
                <li>Track application status</li>
                <li>Connect with shelters</li>
              </ul>
            </div>
          </div>

          <div class="next-steps">
            <h3>🚀 Next Steps</h3>
            <p>This is a demo dashboard. In a real application, you would see:</p>
            <ul>
              <li>Navigation to specific features</li>
              <li>Real-time data and statistics</li>
              <li>Interactive forms and tools</li>
              <li>Personalized content</li>
            </ul>
          </div>

          <div class="actions">
            <button routerLink="/" class="action-btn primary">🏠 Go to Home</button>
          </div>
        </div>
      </main>
    </div>

    <div class="modal-overlay" *ngIf="showChatModal" (click)="closeChat()">
      <div class="modal chat-modal" (click)="$event.stopPropagation()">
        <div class="modal-header">
          <h3>
            💬 Chat with {{ currentPartnerName }}
            <span class="partner-role-badge" [class]="currentPartnerRole.toLowerCase()">
              {{ currentPartnerRole }}
            </span>
          </h3>
          <button class="close-btn" (click)="closeChat()">×</button>
        </div>

        <div class="chat-container" (click)="closeMessageContextMenu()">
          <div class="chat-messages">
            <div *ngIf="loadingMessages" class="loading-messages">
              <div class="spinner"></div>
              <p>Loading messages...</p>
            </div>

            <div *ngIf="!loadingMessages && chatMessages.length === 0" class="no-messages">
              <p>No messages yet. Start the conversation!</p>
            </div>

            <div *ngFor="let message of chatMessages; trackBy: trackMessageById"
                 class="chat-message"
                 [class.own-message]="isSentByCurrentUser(message)"
                 [class.other-message]="!isSentByCurrentUser(message)"
                 (contextmenu)="openMessageContextMenu($event, message)">
              <button type="button"
                      class="message-actions-trigger"
                      (click)="openMessageContextMenu($event, message)"
                      aria-label="Message actions">
                &#8942;
              </button>
              <div class="message-header">
                <span class="sender-name">{{ message.senderName }}</span>
                <span class="sender-role" [class]="message.senderRole.toLowerCase()">
                  {{ message.senderRole }}
                </span>
              </div>
              <div class="message-body" *ngIf="!isEditingMessage(message)">{{ message.message }}</div>
              <div class="message-edit-box" *ngIf="isEditingMessage(message)">
                <textarea [(ngModel)]="editingMessageText" (keydown)="onEditKeydown($event, message)" rows="3"></textarea>
                <div class="message-edit-actions">
                  <button type="button" class="save-edit" (click)="saveEditedMessage(message)">Save</button>
                  <button type="button" class="cancel-edit" (click)="cancelEditMessage()">Cancel</button>
                </div>
              </div>
              <div class="message-time">{{ message.sentAt | date:'short' }}</div>
            </div>
          </div>

          <div class="message-context-menu"
               *ngIf="messageContextMenu.visible"
               [style.left.px]="messageContextMenu.x"
               [style.top.px]="messageContextMenu.y"
               (click)="$event.stopPropagation()">
            <button type="button" (click)="copyMessageFromMenu()">Copy message</button>
            <button type="button" *ngIf="canModifyMessage(messageContextMenu.message)" (click)="startEditMessageFromMenu()">Edit message</button>
            <button type="button" *ngIf="canModifyMessage(messageContextMenu.message)" (click)="deleteMessageFromMenu()">Delete message</button>
          </div>

          <div class="chat-input">
            <textarea
              [(ngModel)]="newMessage"
              (keydown)="onKeyPress($event)"
              placeholder="Type your message..."
              rows="3"></textarea>
            <button class="btn-send"
                    (click)="sendChatMessage()"
                    [disabled]="!newMessage.trim()">
              Send
            </button>
          </div>

          <div class="chat-hint">
            Press Ctrl+Enter to send
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .dashboard-container {
      min-height: 100vh;
      background: #2c3e50;
      font-family: 'Poppins', sans-serif;
    }

    .dashboard-header {
      background: rgba(255, 255, 255, 0.1);
      backdrop-filter: blur(10px);
      padding: 20px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      border-bottom: 1px solid rgba(255, 255, 255, 0.2);

      h1 {
        color: white;
        margin: 0;
        font-size: 1.8rem;
      }

      .user-info {
        display: flex;
        align-items: center;
        gap: 15px;

        .welcome {
          color: white;
          font-weight: 500;
        }

        .role-badge {
          padding: 4px 12px;
          border-radius: 15px;
          color: white;
          font-size: 0.8rem;
          font-weight: 600;

          &.admin { background: #ff6b6b; }
          &.vet { background: #4ecdc4; }
          &.user { background: #f093fb; }
        }

        .logout-btn {
          background: rgba(255, 255, 255, 0.2);
          border: 1px solid rgba(255, 255, 255, 0.3);
          color: white;
          padding: 8px 16px;
          border-radius: 20px;
          cursor: pointer;
          transition: all 0.3s ease;

          &:hover {
            background: rgba(255, 255, 255, 0.3);
          }
        }
      }
    }

    .dashboard-content {
      padding: 40px 20px;
    }

    .dashboard-card {
      max-width: 800px;
      margin: 0 auto;
      background: rgba(255, 255, 255, 0.95);
      border-radius: 20px;
      padding: 40px;
      box-shadow: 0 20px 40px rgba(0, 0, 0, 0.1);

      h2 {
        color: #333;
        text-align: center;
        margin-bottom: 20px;
      }

      .user-details {
        background: #f8f9fa;
        padding: 20px;
        border-radius: 10px;
        margin: 20px 0;

        ul {
          list-style: none;
          padding: 0;

          li {
            padding: 5px 0;
            color: #666;
          }
        }
      }

      .role-specific-content {
        margin: 30px 0;

        h3 {
          color: #444;
          margin-bottom: 10px;
        }

        ul {
          color: #666;
        }
      }

      .next-steps {
        background: #e3f2fd;
        padding: 20px;
        border-radius: 10px;
        margin: 20px 0;
      }

      .actions {
        display: flex;
        gap: 15px;
        justify-content: center;
        margin-top: 30px;

        .action-btn {
          padding: 12px 24px;
          border: none;
          border-radius: 25px;
          font-weight: 600;
          cursor: pointer;
          transition: all 0.3s ease;

          &.primary {
            background: linear-gradient(135deg, #667eea, #764ba2);
            color: white;

            &:hover {
              transform: translateY(-2px);
              box-shadow: 0 8px 20px rgba(102, 126, 234, 0.4);
            }
          }

          &.secondary {
            background: #f8f9fa;
            color: #666;
            border: 1px solid #ddd;

            &:hover {
              background: #e9ecef;
            }
          }
        }
      }
    }

    .chat-section {
      margin: 30px 0;

      h3 {
        color: #444;
        margin-bottom: 15px;
      }

      .conversations-list {
        display: flex;
        flex-direction: column;
        gap: 10px;
        max-height: 400px;
        overflow-y: auto;
      }

      .conversation-item {
        background: #f8f9fa;
        border: 2px solid #e9ecef;
        border-radius: 10px;
        padding: 15px;
        cursor: pointer;
        transition: all 0.3s ease;

        &:hover {
          background: white;
          border-color: #667eea;
          transform: translateX(5px);
        }

        .conversation-header {
          display: flex;
          align-items: center;
          gap: 10px;
          margin-bottom: 8px;

          .partner-name {
            font-weight: 600;
            color: #333;
            font-size: 1.05rem;
          }

          .partner-role {
            padding: 2px 8px;
            border-radius: 10px;
            font-size: 0.75rem;
            font-weight: 600;
            color: white;

            &.admin { background: #f44336; }
            &.vet { background: #4caf50; }
            &.user { background: #2196f3; }
          }

          .chat-type-badge {
            padding: 4px 10px;
            border-radius: 12px;
            font-size: 0.8rem;
            font-weight: 600;
            margin-left: auto;

            &.adoption_info {
              background: #e3f2fd;
              color: #1976d2;
            }

            &.medical_info {
              background: #e8f5e9;
              color: #388e3c;
            }
          }
        }

        .last-message {
          color: #666;
          font-size: 0.9rem;
          margin-bottom: 8px;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .conversation-footer {
          display: flex;
          justify-content: space-between;
          align-items: center;

          .last-time {
            color: #999;
            font-size: 0.8rem;
          }

          .unread-badge {
            background: #f44336;
            color: white;
            padding: 2px 8px;
            border-radius: 10px;
            font-size: 0.75rem;
            font-weight: 600;
          }
        }
      }

      .no-conversations {
        text-align: center;
        padding: 40px 20px;
        color: #999;
        background: #f8f9fa;
        border-radius: 10px;

        p {
          margin: 0;
        }
      }
    }

    .modal-overlay {
      position: fixed;
      top: 0;
      left: 0;
      right: 0;
      bottom: 0;
      background: rgba(0, 0, 0, 0.7);
      display: flex;
      align-items: center;
      justify-content: center;
      z-index: 10000;
      padding: 20px;
    }

    .modal {
      background: white;
      border-radius: 15px;
      max-width: 600px;
      width: 100%;
      max-height: 90vh;
      display: flex;
      flex-direction: column;
      box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
    }

    .chat-modal {
      max-width: 700px !important;
    }

    .modal-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 20px 25px;
      border-bottom: 1px solid #e0e0e0;

      h3 {
        margin: 0;
        font-size: 1.3rem;
        color: #2c3e50;
        display: flex;
        align-items: center;
        gap: 10px;

        .partner-role-badge {
          padding: 4px 10px;
          border-radius: 12px;
          font-size: 0.8rem;
          font-weight: 600;
          color: white;

          &.admin { background: #f44336; }
          &.vet { background: #4caf50; }
          &.user { background: #2196f3; }
        }
      }

      .close-btn {
        background: none;
        border: none;
        font-size: 2rem;
        color: #999;
        cursor: pointer;
        line-height: 1;
        padding: 0;
        width: 35px;
        height: 35px;
        display: flex;
        align-items: center;
        justify-content: center;
        border-radius: 50%;
        transition: all 0.3s ease;

        &:hover {
          background: #f0f0f0;
          color: #333;
        }
      }
    }

    .chat-container {
      display: flex;
      flex-direction: column;
      height: 500px;
      max-height: 60vh;
      position: relative;
    }

    .chat-messages {
      flex: 1;
      overflow-y: auto;
      padding: 20px;
      background: #f5f5f5;

      .loading-messages,
      .no-messages {
        text-align: center;
        padding: 40px;
        color: #999;
      }

      .spinner {
        width: 40px;
        height: 40px;
        margin: 0 auto 15px;
        border: 4px solid #f3f3f3;
        border-top: 4px solid #667eea;
        border-radius: 50%;
        animation: spin 1s linear infinite;
      }

      .chat-message {
        position: relative;
        margin-bottom: 15px;
        padding: 12px 42px 12px 15px;
        border-radius: 12px;
        max-width: 75%;
        word-wrap: break-word;
        cursor: context-menu;

        .message-actions-trigger {
          position: absolute;
          top: 8px;
          right: 9px;
          width: 26px;
          height: 26px;
          border: none;
          border-radius: 50%;
          background: rgba(44, 62, 80, 0.08);
          color: inherit;
          font-size: 1.05rem;
          line-height: 1;
          cursor: pointer;
          opacity: 0.72;
          transition: all 0.2s ease;

          &:hover,
          &:focus-visible {
            opacity: 1;
            background: rgba(102, 126, 234, 0.16);
          }
        }

        &.own-message {
          margin-left: auto;
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          color: white;
          border-bottom-right-radius: 4px;

          .message-header {
            .sender-name {
              color: rgba(255, 255, 255, 0.9);
            }

            .sender-role {
              background: rgba(255, 255, 255, 0.2);
              color: white;
            }
          }

          .message-time {
            color: rgba(255, 255, 255, 0.7);
          }

          .message-actions-trigger {
            background: rgba(255, 255, 255, 0.16);

            &:hover,
            &:focus-visible {
              background: rgba(255, 255, 255, 0.28);
            }
          }
        }

        &.other-message {
          margin-right: auto;
          background: white;
          color: #333;
          border: 1px solid #e0e0e0;
          border-bottom-left-radius: 4px;

          .message-header {
            .sender-name {
              color: #667eea;
            }
          }

          .message-time {
            color: #999;
          }
        }

        .message-header {
          display: flex;
          align-items: center;
          gap: 8px;
          margin-bottom: 6px;
          font-size: 0.85rem;

          .sender-name {
            font-weight: 600;
          }

          .sender-role {
            padding: 2px 8px;
            border-radius: 10px;
            font-size: 0.75rem;
            font-weight: 600;

            &.admin {
              background: #f44336;
              color: white;
            }

            &.user {
              background: #2196f3;
              color: white;
            }

            &.vet {
              background: #4caf50;
              color: white;
            }
          }
        }

        .message-body {
          line-height: 1.5;
          margin-bottom: 4px;
          white-space: pre-wrap;
        }

        .message-time {
          font-size: 0.75rem;
          text-align: right;
        }

        .message-edit-box {
          margin-bottom: 10px;

          textarea {
            width: 100%;
            min-height: 72px;
            padding: 9px 10px;
            border: 1px solid rgba(102, 126, 234, 0.45);
            border-radius: 10px;
            resize: vertical;
            font-family: 'Poppins', sans-serif;
            font-size: 0.9rem;
            color: #2c3e50;
            background: #ffffff;

            &:focus {
              outline: none;
              box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.16);
            }
          }

          .message-edit-actions {
            display: flex;
            justify-content: flex-end;
            gap: 8px;
            margin-top: 10px;

            button {
              border: none;
              border-radius: 999px;
              padding: 6px 13px;
              font-family: 'Poppins', sans-serif;
              font-size: 0.78rem;
              font-weight: 600;
              cursor: pointer;
            }

            .save-edit {
              background: #667eea;
              color: white;
            }

            .cancel-edit {
              background: #edf0ff;
              color: #667eea;
            }
          }
        }
      }
    }

    .message-context-menu {
      position: fixed;
      z-index: 10020;
      min-width: 170px;
      padding: 6px;
      background: #ffffff;
      border: 1px solid #e5e7eb;
      border-radius: 10px;
      box-shadow: 0 16px 38px rgba(15, 23, 42, 0.22);
      display: flex;
      flex-direction: column;
      gap: 4px;

      button {
        width: 100%;
        border: 0;
        background: transparent;
        color: #2c3e50;
        text-align: left;
        padding: 9px 11px;
        border-radius: 8px;
        font-family: 'Poppins', sans-serif;
        font-size: 0.88rem;
        cursor: pointer;

        &:hover {
          background: #f3f4ff;
          color: #667eea;
        }
      }
    }

    .chat-input {
      display: flex;
      gap: 10px;
      padding: 15px;
      background: white;
      border-top: 1px solid #e0e0e0;

      textarea {
        flex: 1;
        padding: 10px;
        border: 2px solid #e0e0e0;
        border-radius: 8px;
        font-family: 'Poppins', sans-serif;
        font-size: 0.95rem;
        resize: none;

        &:focus {
          outline: none;
          border-color: #667eea;
        }
      }

      .btn-send {
        padding: 10px 20px;
        background: #667eea;
        color: white;
        border: none;
        border-radius: 8px;
        font-weight: 600;
        cursor: pointer;
        transition: all 0.3s ease;

        &:hover:not(:disabled) {
          background: #5568d3;
          transform: translateY(-2px);
        }

        &:disabled {
          background: #ccc;
          cursor: not-allowed;
        }
      }
    }

    .chat-hint {
      padding: 8px 15px;
      background: white;
      text-align: center;
      color: #999;
      font-size: 0.8rem;
      border-top: 1px solid #f0f0f0;
    }

    @keyframes spin {
      to {
        transform: rotate(360deg);
      }
    }

/** coordoneaza conversatiile si actiunile din panoul utilizatorilor autentificati */
    @media (max-width: 768px) {
      .dashboard-header {
        flex-direction: column;
        gap: 15px;
        text-align: center;

        .user-info {
          justify-content: center;
        }
      }

      .dashboard-card {
        margin: 20px;
        padding: 30px 20px;
      }
    }
  `]
})
export class DashboardComponent implements OnInit, OnDestroy {
  user: User | null = null;


  conversationPartners: ConversationPartner[] = [];
  showChatModal = false;
  chatMessages: ChatMessage[] = [];
  newMessage = '';
  loadingMessages = false;
  currentPartnerName = '';
  currentPartnerRole = '';
  currentPartnerId: number | null = null;
  currentChatType: 'ADOPTION_INFO' | 'MEDICAL_INFO' | null = null;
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
  private pollingSubscription?: Subscription;
  private chatEventSubscription?: Subscription;
  private conversationPollIntervalId?: ReturnType<typeof setInterval>;

  constructor(
    private authService: AuthService,
    private chatService: ChatService,
    private uiDialog: UiDialogService
  ) {}
  /** initializeaza datele si abonarile necesare componentei */
  ngOnInit() {
    this.user = this.authService.getCurrentUser();


    if (this.user && (this.user.role === 'ADMIN' || this.user.role === 'VET')) {
      this.loadConversationPartners();

      this.conversationPollIntervalId = setInterval(() => this.loadConversationPartners(), 10000);


      this.chatService.connect(this.user.id!);


      this.pollingSubscription = this.chatService.messages$.subscribe({
        next: (message: ChatMessage) => {

          if (this.showChatModal &&
              ((message.senderId === this.currentPartnerId && message.receiverId === this.user!.id) ||
               (message.senderId === this.user!.id && message.receiverId === this.currentPartnerId))) {

            const exists = this.chatMessages.some(m => m.id === message.id);
            if (!exists) {
              this.chatMessages.push(message);
              this.scrollToBottom();


              if (message.senderId === this.currentPartnerId) {
                this.chatService.markAllAsRead(this.currentPartnerId!, this.user!.id!).subscribe();
              }
            }
          }


          this.loadConversationPartners();
        },
        error: (err: any) => console.error('Error receiving WebSocket message:', err)
      });

      this.chatEventSubscription = this.chatService.messageEvents$.subscribe({
        next: (event: ChatMessageEvent) => this.handleChatMessageEvent(event),
        error: (err: any) => console.error('Error receiving WebSocket message event:', err)
      });
    }
  }
  /** elibereaza abonarile si resursele folosite de componenta */
  ngOnDestroy(): void {
    if (this.pollingSubscription) {
      this.pollingSubscription.unsubscribe();
    }
    if (this.chatEventSubscription) {
      this.chatEventSubscription.unsubscribe();
    }
    clearInterval(this.conversationPollIntervalId);


    this.chatService.disconnect();
  }
  /** incarca datele pentru load conversation partners */
  loadConversationPartners(): void {
    if (!this.user?.id) return;

    this.chatService.getConversationPartners(this.user.id).subscribe({
      next: (partners) => {
        this.conversationPartners = partners;
      },
      error: (err) => console.error('Error loading conversations:', err)
    });
  }
  /**
   * deschide sectiunea asociata cu open chat with user
   *
   * @param partner utilizatorul cu care se deschide conversatia
   */
  openChatWithUser(partner: ConversationPartner): void {
    this.currentPartnerId = partner.userId;
    this.currentPartnerName = partner.userName;
    this.currentPartnerRole = partner.userRole;
    this.currentChatType = partner.chatType as 'ADOPTION_INFO' | 'MEDICAL_INFO';
    this.showChatModal = true;
    this.loadChatMessages();
  }
  /** inchide fereastra conversatiei curente */
  closeChat(): void {
    this.showChatModal = false;
    this.newMessage = '';
    this.chatMessages = [];
    this.cancelEditMessage();
    this.closeMessageContextMenu();


    this.loadConversationPartners();
  }
  /** incarca istoricul conversatiei selectate */
  loadChatMessages(): void {
    if (!this.currentPartnerId || !this.user?.id) return;

    this.loadingMessages = true;

    this.chatService.getConversation(this.user.id, this.currentPartnerId).subscribe({
      next: (messages: ChatMessage[]) => {
        this.chatMessages = messages;
        this.loadingMessages = false;
        this.scrollToBottom();


        this.chatService.markAllAsRead(this.currentPartnerId!, this.user!.id!).subscribe();
      },
      error: (err: any) => {
        console.error('Error loading messages:', err);
        this.loadingMessages = false;
      }
    });
  }
  /** trimite mesajul curent in conversatie */
  sendChatMessage(): void {
    if (!this.newMessage.trim() || !this.currentPartnerId || !this.currentChatType || !this.user?.id) {
      return;
    }

    const message: ChatMessage = {
      senderId: this.user.id,
      receiverId: this.currentPartnerId,
      senderName: (this.user.firstName || '') + ' ' + (this.user.lastName || ''),
      receiverName: this.currentPartnerName,
      senderRole: this.user.role || '',
      receiverRole: this.currentPartnerRole,
      message: this.newMessage,
      chatType: this.currentChatType
    };


    if (this.chatService.isConnected()) {
      this.chatService.sendMessageViaWebSocket(message);
      this.newMessage = '';
      this.scrollToBottom();
    } else {

      this.chatService.sendMessage(message).subscribe({
        next: (savedMessage: ChatMessage) => {
          this.chatMessages.push(savedMessage);
          this.newMessage = '';
          this.scrollToBottom();
        },
        error: (err: any) => {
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
    return message.senderId === this.user?.id;
  }
  /**
   * gestioneaza pasul handle chat message event din fluxul componentei
   *
   * @param event evenimentul declansat din interfata
   */
  private handleChatMessageEvent(event: ChatMessageEvent): void {
    if (this.showChatModal && this.isChatEventForActiveConversation(event)) {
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
    }

    this.loadConversationPartners();
  }
  /**
   * verifica starea pentru is chat event for active conversation
   *
   * @param event evenimentul declansat din interfata
   * @return true daca verificarea este indeplinita, altfel false
   */
  private isChatEventForActiveConversation(event: ChatMessageEvent): boolean {
    if (!this.currentPartnerId || !this.user?.id) {
      return false;
    }

    return (
      (event.senderId === this.currentPartnerId && event.receiverId === this.user.id) ||
      (event.senderId === this.user.id && event.receiverId === this.currentPartnerId)
    );
  }
  /**
   * verifica daca mesajul poate fi editat sau sters de utilizator
   *
   * @param message mesajul de chat verificat sau modificat
   * @return true daca verificarea este indeplinita, altfel false
   */
  canModifyMessage(message: ChatMessage | null): boolean {
    return !!message?.id && message.senderId === this.user?.id;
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
    if (!message.id || !text || !this.user?.id || !this.canModifyMessage(message)) {
      return;
    }

    if (this.chatService.isConnected()) {
      this.chatService.updateMessageViaWebSocket(message.id, this.user.id, text);
      this.cancelEditMessage();
      return;
    }

    this.chatService.updateMessage(message.id, this.user.id, text).subscribe({
      next: (updatedMessage: ChatMessage) => {
        this.chatMessages = this.chatMessages.map(m => m.id === updatedMessage.id ? updatedMessage : m);
        this.cancelEditMessage();
        this.loadConversationPartners();
      },
      error: (err: any) => {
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
    if (!this.canModifyMessage(message) || !this.user?.id) {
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
      this.chatService.deleteMessageViaWebSocket(messageId, this.user.id);
      this.closeMessageContextMenu();
      return;
    }

    this.chatService.deleteMessage(messageId, this.user.id).subscribe({
      next: () => {
        this.chatMessages = this.chatMessages.filter(m => m.id !== messageId);
        this.closeMessageContextMenu();
        this.loadConversationPartners();
      },
      error: (err: any) => {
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
   * trateaza evenimentul on key press
   *
   * @param event evenimentul declansat din interfata
   */
  onKeyPress(event: KeyboardEvent): void {
    if (event.key === 'Enter' && event.ctrlKey) {
      event.preventDefault();
      this.sendChatMessage();
    }
  }
  /** inchide sesiunea curenta si readuce utilizatorul la starea neautentificata */
  logout() {
    this.authService.logout();
    window.location.href = '/login';
  }
}
