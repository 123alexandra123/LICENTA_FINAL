import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, Subject } from 'rxjs';
import { Client, IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { API_BASE_URL, WS_BASE_URL } from '../config/api.config';

export interface ChatMessage {
  id?: number;
  senderId: number;
  receiverId: number;
  senderName: string;
  receiverName: string;
  senderRole: string;
  receiverRole: string;
  message: string;
  sentAt?: Date;
  isRead?: boolean;
  chatType: 'ADOPTION_INFO' | 'MEDICAL_INFO';
}

export interface ConversationPartner {
  userId: number;
  userName: string;
  userRole: string;
  chatType: string;
  lastMessage: string;
  lastMessageTime: Date;
  unreadCount: number;
}

export interface ChatMessageEvent {
  type: 'UPDATED' | 'DELETED';
  message?: ChatMessage;
  messageId?: number;
  senderId?: number;
  receiverId?: number;
}

@Injectable({
  providedIn: 'root'
})
export class ChatService {
  private apiUrl = `${API_BASE_URL}/chat`;
  private wsUrl = WS_BASE_URL;

  private stompClient: Client | null = null;
  private currentUserId: number | null = null;
  private messageSubject = new Subject<ChatMessage>();
  private messageEventSubject = new Subject<ChatMessageEvent>();
  private connectedSubject = new Subject<boolean>();

  public messages$ = this.messageSubject.asObservable();
  public messageEvents$ = this.messageEventSubject.asObservable();
  public connected$ = this.connectedSubject.asObservable();

  constructor(private http: HttpClient) {}




  connect(userId: number): void {
    if (this.stompClient?.connected && this.currentUserId === userId) {
      console.info('[WebSocket] Already connected for current user.');
      return;
    }

    if (this.stompClient) {
      console.info('[WebSocket] Closing stale connection before reconnecting.');
      const staleClient = this.stompClient;
      this.stompClient = null;
      staleClient.deactivate();
    }

    this.currentUserId = userId;
    console.info('[WebSocket] Connecting...');

    const client = new Client({
      webSocketFactory: () => {
        return new SockJS(this.wsUrl);
      },
      connectHeaders: this.getConnectHeaders(),
      debug: () => {},
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
    });

    this.stompClient = client;

    client.onConnect = (frame) => {
      if (this.stompClient !== client || this.currentUserId !== userId) {
        console.info('[WebSocket] Ignoring stale connection.');
        client.deactivate();
        return;
      }

      console.info('[WebSocket] Connected.');
      this.connectedSubject.next(true);


      const messageDestination = `/queue/messages/${userId}`;

      client.subscribe(messageDestination, (message: IMessage) => {
        const payload = JSON.parse(message.body);

        if (payload?.type === 'UPDATED' || payload?.type === 'DELETED') {
          console.info(`[WebSocket] Message event received: ${payload.type}.`);
          this.messageEventSubject.next(payload as ChatMessageEvent);
          return;
        }

        console.info('[WebSocket] Chat message received.');
        this.messageSubject.next(payload as ChatMessage);
      });
      console.info('[WebSocket] Subscribed to message queue.');


      client.subscribe(`/queue/notifications/${userId}`, (message: IMessage) => {
        JSON.parse(message.body);
      });
      console.info('[WebSocket] Subscribed to notification queue.');
    };

    client.onStompError = (frame) => {
      console.error('[WebSocket] STOMP error:', frame.headers['message']);
      this.connectedSubject.next(false);
    };

    client.onWebSocketError = (event) => {
      console.error('[WebSocket] Connection error:', event);
    };

    client.onWebSocketClose = () => {
      if (this.stompClient === client) {
        console.info('[WebSocket] Connection closed.');
        this.connectedSubject.next(false);
      }
    };

    client.activate();
  }




  disconnect(): void {
    const client = this.stompClient;
    this.stompClient = null;
    this.currentUserId = null;
    this.connectedSubject.next(false);

    if (client) {
      console.info('[WebSocket] Disconnecting.');
      client.deactivate();
    }
  }




  sendMessageViaWebSocket(message: ChatMessage): void {
    if (this.stompClient && this.stompClient.connected) {
      console.info('[WebSocket] Sending chat message.');
      this.stompClient.publish({
        destination: '/app/chat.send',
        body: JSON.stringify(message)
      });
    } else {
      console.error('[WebSocket] Cannot send message because the connection is not active.');
    }
  }

  updateMessageViaWebSocket(messageId: number, requesterId: number, message: string): void {
    if (this.stompClient && this.stompClient.connected) {
      console.info('[WebSocket] Sending edit event.');
      this.stompClient.publish({
        destination: '/app/chat.edit',
        body: JSON.stringify({ messageId, requesterId, message })
      });
    } else {
      console.error('[WebSocket] Cannot edit message because the connection is not active.');
    }
  }

  deleteMessageViaWebSocket(messageId: number, requesterId: number): void {
    if (this.stompClient && this.stompClient.connected) {
      console.info('[WebSocket] Sending delete event.');
      this.stompClient.publish({
        destination: '/app/chat.delete',
        body: JSON.stringify({ messageId, requesterId })
      });
    } else {
      console.error('[WebSocket] Cannot delete message because the connection is not active.');
    }
  }



  sendMessage(message: ChatMessage): Observable<ChatMessage> {
    return this.http.post<ChatMessage>(`${this.apiUrl}/send`, message);
  }

  getConversation(user1: number, user2: number): Observable<ChatMessage[]> {
    const params = new HttpParams()
      .set('user1', user1.toString())
      .set('user2', user2.toString());
    return this.http.get<ChatMessage[]>(`${this.apiUrl}/conversation`, { params });
  }

  getAllMessagesForUser(userId: number): Observable<ChatMessage[]> {
    return this.http.get<ChatMessage[]>(`${this.apiUrl}/user/${userId}`);
  }

  getUnreadMessages(userId: number): Observable<ChatMessage[]> {
    return this.http.get<ChatMessage[]>(`${this.apiUrl}/unread/${userId}`);
  }

  getMessagesByType(userId: number, chatType: 'ADOPTION_INFO' | 'MEDICAL_INFO'): Observable<ChatMessage[]> {
    const params = new HttpParams()
      .set('userId', userId.toString())
      .set('chatType', chatType);
    return this.http.get<ChatMessage[]>(`${this.apiUrl}/type`, { params });
  }

  markAsRead(messageId: number): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${messageId}/read`, {});
  }

  updateMessage(messageId: number, requesterId: number, message: string): Observable<ChatMessage> {
    const params = new HttpParams().set('requesterId', requesterId.toString());
    return this.http.patch<ChatMessage>(`${this.apiUrl}/${messageId}`, { message }, { params });
  }

  deleteMessage(messageId: number, requesterId: number): Observable<void> {
    const params = new HttpParams().set('requesterId', requesterId.toString());
    return this.http.delete<void>(`${this.apiUrl}/${messageId}`, { params });
  }

  markAllAsRead(senderId: number, receiverId: number): Observable<void> {
    const params = new HttpParams()
      .set('senderId', senderId.toString())
      .set('receiverId', receiverId.toString());
    return this.http.patch<void>(`${this.apiUrl}/read-all`, {}, { params });
  }

  getConversationPartners(userId: number): Observable<ConversationPartner[]> {
    return this.http.get<ConversationPartner[]>(`${this.apiUrl}/partners/${userId}`);
  }

  isConnected(): boolean {
    return this.stompClient ? this.stompClient.connected : false;
  }

  private getConnectHeaders(): Record<string, string> {
    const token = sessionStorage.getItem('jwtToken');
    return token ? { Authorization: `Bearer ${token}` } : {};
  }
}
