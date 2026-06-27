/** logica frontend din ui-dialog.service.ts */

import { Injectable, signal } from '@angular/core';
/** limiteaza tipurile de dialoguri acceptate de serviciul comun */
export type UiDialogType = 'alert' | 'confirm' | 'prompt';

interface UiDialogState {
  type: UiDialogType;
  title: string;
  message: string;
  confirmText: string;
  cancelText?: string;
  inputValue?: string;
  inputPlaceholder?: string;
  resolve: (value: boolean | string | null) => void;
}

/** ofera o interfata comuna pentru dialoguri in toata aplicatia */
@Injectable({
  providedIn: 'root'
})
export class UiDialogService {
  private readonly dialogState = signal<UiDialogState | null>(null);
  readonly dialog = this.dialogState.asReadonly();
  /**
   * afiseaza un dialog simplu de informare
   *
   * @param message mesajul afisat in dialog
   * @param title titlul dialogului
   * @param confirmText textul butonului de confirmare
   * @return promisiunea care se finalizeaza dupa inchiderea dialogului
   */
  alert(message: string, title = 'Notification', confirmText = 'OK'): Promise<void> {
    return new Promise<void>((resolve) => {
      this.dialogState.set({
        type: 'alert',
        title,
        message,
        confirmText,
        resolve: () => resolve()
      });
    });
  }

  /**
   * afiseaza un dialog de confirmare cu doua optiuni
   *
   * @param message mesajul afisat in dialog
   * @param title titlul dialogului
   * @param confirmText textul butonului de confirmare
   * @param cancelText textul butonului de anulare
   * @return promisiunea care intoarce true pentru confirmare si false pentru anulare
   */
  confirm(
    message: string,
    title = 'Please confirm',
    confirmText = 'OK',
    cancelText = 'Cancel'
  ): Promise<boolean> {
    return new Promise<boolean>((resolve) => {
      this.dialogState.set({
        type: 'confirm',
        title,
        message,
        confirmText,
        cancelText,
        resolve: (value) => resolve(Boolean(value))
      });
    });
  }

  /**
   * afiseaza un dialog in care utilizatorul poate introduce un text
   *
   * @param message mesajul afisat in dialog
   * @param title titlul dialogului
   * @param inputValue valoarea initiala din campul de text
   * @param inputPlaceholder textul afisat ca sugestie in campul de text
   * @param confirmText textul butonului de confirmare
   * @param cancelText textul butonului de anulare
   * @return promisiunea care intoarce textul introdus sau null daca dialogul este anulat
   */
  prompt(
    message: string,
    title = 'Input required',
    inputValue = '',
    inputPlaceholder = 'Type here...',
    confirmText = 'OK',
    cancelText = 'Cancel'
  ): Promise<string | null> {
    return new Promise<string | null>((resolve) => {
      this.dialogState.set({
        type: 'prompt',
        title,
        message,
        inputValue,
        inputPlaceholder,
        confirmText,
        cancelText,
        resolve: (value) => {
          if (typeof value === 'string') {
            resolve(value);
            return;
          }
          resolve(null);
        }
      });
    });
  }
  /**
   * inchide dialogul curent si trimite rezultatul catre promisiunea care l-a deschis
   *
   * @param result valoarea intoarsa de dialog catre apelant
   */
  close(result: boolean | string | null): void {
    const currentDialog = this.dialogState();
    if (!currentDialog) {
      return;
    }

    this.dialogState.set(null);
    currentDialog.resolve(result);
  }
}
