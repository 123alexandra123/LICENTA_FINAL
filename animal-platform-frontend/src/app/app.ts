import { Component, HostListener, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { UiDialogComponent } from './components/ui-dialog/ui-dialog.component';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, UiDialogComponent],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {
  protected readonly title = signal('animal-platform-frontend');

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const spark = document.createElement('span');
    spark.className = 'click-spark';
    spark.style.left = event.clientX + 'px';
    spark.style.top = event.clientY + 'px';
    document.body.appendChild(spark);
    setTimeout(() => spark.remove(), 700);
  }
}
