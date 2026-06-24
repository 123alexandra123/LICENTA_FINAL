/** logica frontend din chat.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, Subject } from 'rxjs';
import { Client, IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { API_BASE_URL, WS_BASE_URL } from '../config/api.config';
/** descrie un mesaj de chat folosit în conversații */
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
/** descrie un utilizator afișat în lista conversațiilor */
export interface ConversationPartner {
  userId: number;
  userName: string;
  userRole: string;
  chatType: string;
  lastMessage: string;
  lastMessageTime: Date;
  unreadCount: number;
}
/** descrie evenimentele realtime primite pentru mesaje */
export interface ChatMessageEvent {
  type: 'UPDATED' | 'DELETED';
  message?: ChatMessage;
  messageId?: number;
  senderId?: number;
  receiverId?: number;
}

/** gestionează comunicarea rest și websocket pentru chat */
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
  /** gestionează pasul connect din fluxul componentei */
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
  /** gestionează pasul disconnect din fluxul componentei */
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
  /** gestionează pasul send message via web socket din fluxul componentei */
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
  /** actualizează datele pentru update message via web socket */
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
  /** șterge înregistrarea pentru delete message via web socket */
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
  /** trimite mesajul către conversația activă */
  sendMessage(message: ChatMessage): Observable<ChatMessage> {
    return this.http.post<ChatMessage>(`${this.apiUrl}/send`, message);
  }
  /** întoarce valoarea calculată pentru get conversation */
  getConversation(user1: number, user2: number): Observable<ChatMessage[]> {
    const params = new HttpParams()
      .set('user1', user1.toString())
      .set('user2', user2.toString());
    return this.http.get<ChatMessage[]>(`${this.apiUrl}/conversation`, { params });
  }
  /** întoarce valoarea calculată pentru get all messages for user */
  getAllMessagesForUser(userId: number): Observable<ChatMessage[]> {
    return this.http.get<ChatMessage[]>(`${this.apiUrl}/user/${userId}`);
  }
  /** întoarce valoarea calculată pentru get unread messages */
  getUnreadMessages(userId: number): Observable<ChatMessage[]> {
    return this.http.get<ChatMessage[]>(`${this.apiUrl}/unread/${userId}`);
  }
  /** întoarce valoarea calculată pentru get messages by type */
  getMessagesByType(userId: number, chatType: 'ADOPTION_INFO' | 'MEDICAL_INFO'): Observable<ChatMessage[]> {
    const params = new HttpParams()
      .set('userId', userId.toString())
      .set('chatType', chatType);
    return this.http.get<ChatMessage[]>(`${this.apiUrl}/type`, { params });
  }
  /** marchează starea pentru mark as read */
  markAsRead(messageId: number): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${messageId}/read`, {});
  }
  /** actualizează datele pentru update message */
  updateMessage(messageId: number, requesterId: number, message: string): Observable<ChatMessage> {
    const params = new HttpParams().set('requesterId', requesterId.toString());
    return this.http.patch<ChatMessage>(`${this.apiUrl}/${messageId}`, { message }, { params });
  }
  /** șterge înregistrarea pentru delete message */
  deleteMessage(messageId: number, requesterId: number): Observable<void> {
    const params = new HttpParams().set('requesterId', requesterId.toString());
    return this.http.delete<void>(`${this.apiUrl}/${messageId}`, { params });
  }
  /** marchează starea pentru mark all as read */
  markAllAsRead(senderId: number, receiverId: number): Observable<void> {
    const params = new HttpParams()
      .set('senderId', senderId.toString())
      .set('receiverId', receiverId.toString());
    return this.http.patch<void>(`${this.apiUrl}/read-all`, {}, { params });
  }
  /** întoarce valoarea calculată pentru get conversation partners */
  getConversationPartners(userId: number): Observable<ConversationPartner[]> {
    return this.http.get<ConversationPartner[]>(`${this.apiUrl}/partners/${userId}`);
  }
  /** verifică starea pentru is connected */
  isConnected(): boolean {
    return this.stompClient ? this.stompClient.connected : false;
  }
  /** întoarce valoarea calculată pentru get connect headers */
  private getConnectHeaders(): Record<string, string> {
    const token = sessionStorage.getItem('jwtToken');
    return token ? { Authorization: `Bearer ${token}` } : {};
  }
}
