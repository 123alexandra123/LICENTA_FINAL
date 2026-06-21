import { CommonModule } from '@angular/common';
import { Component, HostListener, effect } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { UiDialogService } from '../../services/ui-dialog.service';

@Component({
  selector: 'app-ui-dialog',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './ui-dialog.component.html',
  styleUrl: './ui-dialog.component.scss'
})
export class UiDialogComponent {
  promptValue = '';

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

  onCancel(): void {
    this.dialogService.close(null);
  }

  @HostListener('document:keydown.escape')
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
