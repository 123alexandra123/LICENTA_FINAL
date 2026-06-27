/** logica frontend din contact.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie datele trimise prin formularul de contact */
export interface ContactPayload {
  name: string;
  email: string;
  subject: string;
  message: string;
}

/** trimite formularul de contact catre backend */
@Injectable({
  providedIn: 'root'
})
export class ContactService {
  private apiUrl = `${API_BASE_URL}/contact`;

  /**
   * pregateste serviciul care trimite formularul de contact catre backend
   *
   * @param http clientul Angular folosit pentru cererile HTTP
   */
  constructor(private http: HttpClient) {}

  /**
   * trimite mesajul completat in formularul de contact
   *
   * @param payload numele, e-mailul, subiectul si mesajul completate de utilizator
   * @return un observable cu mesajul de confirmare primit de la backend
   */
  sendContactForm(payload: ContactPayload): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(this.apiUrl, payload);
  }
}
