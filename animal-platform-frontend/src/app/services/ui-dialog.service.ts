/** logica frontend din ui-dialog.service.ts */

import { Injectable, signal } from '@angular/core';
/** limitează tipurile de dialoguri acceptate de serviciul comun */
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

/** oferă o interfață comună pentru dialoguri în toată aplicația */
@Injectable({
  providedIn: 'root'
})
export class UiDialogService {
  private readonly dialogState = signal<UiDialogState | null>(null);
  readonly dialog = this.dialogState.asReadonly();
  /** gestionează pasul alert din fluxul componentei */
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
  /** închide secțiunea asociată cu close */
  close(result: boolean | string | null): void {
    const currentDialog = this.dialogState();
    if (!currentDialog) {
      return;
    }

    this.dialogState.set(null);
    currentDialog.resolve(result);
  }
}
