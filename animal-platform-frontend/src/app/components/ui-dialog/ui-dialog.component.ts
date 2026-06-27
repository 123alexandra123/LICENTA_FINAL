/** logica frontend din ui-dialog.component.ts */

import { CommonModule } from '@angular/common';
import { Component, HostListener, effect } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { UiDialogService } from '../../services/ui-dialog.service';

/** afiseaza dialogurile comune pentru alerta, confirmare si prompt */
@Component({
  selector: 'app-ui-dialog',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './ui-dialog.component.html',
  styleUrl: './ui-dialog.component.scss'
})
export class UiDialogComponent {
  promptValue = '';
  /**
   * primeste serviciile de care componenta are nevoie
   *
   * @param dialogService serviciul folosit pentru afisarea dialogului in interfata
   */
  constructor(public dialogService: UiDialogService) {
    effect(() => {
      const currentDialog = this.dialogService.dialog();
      if (currentDialog?.type === 'prompt') {
        this.promptValue = currentDialog.inputValue || '';
      }
    });
  }

  get dialog() {
    return this.dialogService.dialog();
  }
  /** trateaza evenimentul on backdrop click */
  onBackdropClick(): void {
    const currentDialog = this.dialog;
    if (!currentDialog) {
      return;
    }

    if (currentDialog.type === 'alert') {
      this.dialogService.close(true);
      return;
    }

    this.dialogService.close(null);
  }
  /** trateaza evenimentul on confirm */
  onConfirm(): void {
    const currentDialog = this.dialog;
    if (!currentDialog) {
      return;
    }

    if (currentDialog.type === 'prompt') {
      this.dialogService.close(this.promptValue);
      return;
    }

    this.dialogService.close(true);
  }
  /** trateaza evenimentul on cancel */
  onCancel(): void {
    this.dialogService.close(null);
  }

  @HostListener('document:keydown.escape')
  /** trateaza evenimentul on escape pressed */
  onEscapePressed(): void {
    const currentDialog = this.dialog;
    if (!currentDialog) {
      return;
    }

    if (currentDialog.type === 'alert') {
      this.dialogService.close(true);
      return;
    }

    this.dialogService.close(null);
  }
}
