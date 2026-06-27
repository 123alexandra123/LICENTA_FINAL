/** logica frontend din adoption-message.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie un mesaj trimis in cadrul unei adoptii */
export interface AdoptionMessage {
  id?: number;
  adoptionId: number;
  senderId: number;
  senderName: string;
  senderRole: string;
  message: string;
  sentAt?: string;
  isRead?: boolean;
}

/** apeleaza endpoint-urile pentru mesajele legate de adoptii */
@Injectable({
  providedIn: 'root'
})
export class AdoptionMessageService {
  private apiUrl = `${API_BASE_URL}/adoption-messages`;

  /**
   * pregateste serviciul care comunica cu endpoint-urile pentru mesajele adoptiilor
   *
   * @param http clientul Angular folosit pentru cererile catre backend
   */
  constructor(private http: HttpClient) {}

  /**
   * trimite mesajul catre conversatia unei cereri de adoptie
   *
   * @param message mesajul completat de utilizator
   * @return un observable cu mesajul salvat
   */
  sendMessage(message: AdoptionMessage): Observable<AdoptionMessage> {
    return this.http.post<AdoptionMessage>(this.apiUrl, message);
  }

  /**
   * cere mesajele asociate unei cereri de adoptie
   *
   * @param adoptionId identificatorul cererii de adoptie
   * @return un observable cu mesajele conversatiei
   */
  getMessagesByAdoption(adoptionId: number): Observable<AdoptionMessage[]> {
    return this.http.get<AdoptionMessage[]>(`${this.apiUrl}/adoption/${adoptionId}`);
  }

  /**
   * cere mesajele trimise de un anumit utilizator
   *
   * @param senderId identificatorul utilizatorului care a trimis mesajele
   * @return un observable cu lista mesajelor trimise
   */
  getMessagesBySender(senderId: number): Observable<AdoptionMessage[]> {
    return this.http.get<AdoptionMessage[]>(`${this.apiUrl}/sender/${senderId}`);
  }

  /**
   * marcheaza un mesaj ca fiind citit
   *
   * @param messageId identificatorul mesajului care trebuie marcat ca citit
   * @return un observable fara continut, folosit pentru confirmarea actualizarii
   */
  markAsRead(messageId: number): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${messageId}/read`, {});
  }

  /**
   * marcheaza ca citite toate mesajele unei conversatii de adoptie
   *
   * @param adoptionId identificatorul cererii de adoptie
   * @return un observable fara continut, folosit pentru confirmarea actualizarii
   */
  markAllAsRead(adoptionId: number): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/adoption/${adoptionId}/read-all`, {});
  }
}
