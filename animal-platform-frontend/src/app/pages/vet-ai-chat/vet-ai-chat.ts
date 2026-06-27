/** logica frontend din vet-ai-chat.ts */

import { Component, OnInit, OnChanges, Input, ViewChild, ElementRef, AfterViewChecked } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import {
  VetChatService,
  ChatMessage,
  FormattedDiagnosis,
} from '../../services/vet-chat.service';
import { AuthService } from '../../services/auth.service';
import { AnimalService } from '../../services/animal.service';

interface DisplayMessage {
  role: string;
  content: string;
}

interface PersistedVetChatState {
  version: number;
  animalSpecies: string;
  animalName: string;
  chatStarted: boolean;
  language: 'ro' | 'en';
  conversationHistory: ChatMessage[];
  displayMessages: DisplayMessage[];
  userInput: string;
  diagnosisDone: boolean;
  mlResult: FormattedDiagnosis | null;
}

interface PdfLogoImage {
  width: number;
  height: number;
  drawWidth: number;
  drawHeight: number;
  hexData: string;
}

/** coordoneaza conversatia cu asistentul veterinar si raportul de diagnostic */
@Component({
  selector: 'app-vet-ai-chat',
  standalone: true,
  imports: [CommonModule, FormsModule, NavbarComponent],
  templateUrl: './vet-ai-chat.html',
  styleUrls: ['./vet-ai-chat.scss'],
})
export class VetAiChatComponent implements OnInit, OnChanges, AfterViewChecked {
  @ViewChild('messagesContainer') private messagesContainer!: ElementRef;
  @ViewChild('chatTextarea') private chatTextarea!: ElementRef<HTMLTextAreaElement>;


  @Input() embedded = false;

  @Input() prefilledSpecies?: string;

  @Input() prefilledAnimalName?: string;


  animalSpecies = 'Dog';
  animalName = '';
  chatStarted = false;
  language: 'ro' | 'en' = 'ro';



  conversationHistory: ChatMessage[] = [];

  displayMessages: DisplayMessage[] = [];

  userInput = '';
  loading = false;
  diagnosisDone = false;
  apiOnline: boolean | null = null;


  mlResult: FormattedDiagnosis | null = null;


  currentUsername = '';

  private shouldScroll = false;
  private shouldFocus = false;
  private readonly storageVersion = 1;
  private readonly finalDiagnosisDelayMs = 3000;

  speciesOptions = [
    { value: 'Dog',     label: 'Câine (Dog)' },
    { value: 'Cat',     label: 'Pisică (Cat)' },
    { value: 'Horse',   label: 'Cal (Horse)' },
    { value: 'Bird',    label: 'Pasăre (Bird)' },
    { value: 'Rabbit',  label: 'Iepure (Rabbit)' },
    { value: 'Hamster', label: 'Hamster' },
    { value: 'Bovine',  label: 'Bovine' },
    { value: 'Ovine',   label: 'Ovine' },
    { value: 'Porcine', label: 'Porcine' },
  ];

  constructor(
    private vetChatService: VetChatService,
    private authService: AuthService,
    private animalService: AnimalService
  ) {}
  /** initializeaza datele si abonarile necesare componentei */
  ngOnInit(): void {
    if (!this.embedded) window.scrollTo(0, 0);
    const user = this.authService.getCurrentUser();
    this.currentUsername =
      user?.firstName || user?.username || 'Veterinar';


    this._applyPrefilled();
    this.restoreChatState();
    this.loadSpeciesOptions();

    this.vetChatService.checkHealth().subscribe({
      next: () => (this.apiOnline = true),
      error: () => (this.apiOnline = false),
    });
  }
  /** sincronizeaza componenta atunci cand intrarile primite se schimba */
  ngOnChanges(): void {
    this._applyPrefilled();
    this.loadSpeciesOptions();
  }
  /** gestioneaza pasul _apply prefilled din fluxul componentei */
  private _applyPrefilled(): void {
    if (this.prefilledSpecies) {
      this.animalSpecies = this.prefilledSpecies;
    }
    if (this.prefilledAnimalName) {
      this.animalName = this.prefilledAnimalName;
    }
  }
  /** incarca datele pentru load species options */
  private loadSpeciesOptions(): void {
    this.animalService.getDistinctSpecies().subscribe({
      next: (species) => {
        const values = species.length > 0
          ? species
          : ['Dog', 'Cat', 'Horse', 'Bird', 'Rabbit', 'Hamster', 'Bovine', 'Ovine', 'Porcine'];
        this.speciesOptions = this.buildSpeciesOptions(values);
      },
      error: (error) => {
        this.speciesOptions = this.buildSpeciesOptions([
          'Dog', 'Cat', 'Horse', 'Bird', 'Rabbit', 'Hamster', 'Bovine', 'Ovine', 'Porcine'
        ]);
      }
    });
  }
  /**
   * gestioneaza pasul build species options din fluxul componentei
   *
   * @param species lista sau valoarea speciilor folosita in formular
   * @return lista construita pentru afisare sau procesare
   */
  private buildSpeciesOptions(species: string[]): Array<{ value: string; label: string }> {
    const options = [...species];
    const currentSpecies = (this.prefilledSpecies || this.animalSpecies || '').trim();

    if (currentSpecies && !options.includes(currentSpecies)) {
      options.push(currentSpecies);
    }

    return options
      .filter((value, index, array) => value && array.indexOf(value) === index)
      .sort((a, b) => a.localeCompare(b))
      .map((value) => ({
        value,
        label: this.formatSpeciesLabel(value),
      }));
  }
  /**
   * gestioneaza pasul format species label din fluxul componentei
   *
   * @param species lista sau valoarea speciilor folosita in formular
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private formatSpeciesLabel(species: string): string {
    const labels: Record<string, string> = {
      Dog: 'Câine (Dog)',
      Cat: 'Pisică (Cat)',
      Horse: 'Cal (Horse)',
      Bird: 'Pasăre (Bird)',
      Rabbit: 'Iepure (Rabbit)',
      Hamster: 'Hamster',
      Bovine: 'Bovine',
      Ovine: 'Ovine',
      Porcine: 'Porcine',
    };

    return labels[species] ?? species;
  }
  /**
   * intoarce valoarea calculata pentru get storage key
   *
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private getStorageKey(): string {
    if (!this.embedded) {
      return 'vet-ai-chat:standalone';
    }

    const species = (this.prefilledSpecies || this.animalSpecies || 'unknown')
      .trim()
      .toLowerCase();
    const name = (this.prefilledAnimalName || this.animalName || 'unnamed')
      .trim()
      .toLowerCase();

    return `vet-ai-chat:embedded:${species}:${name}`;
  }
  /** gestioneaza pasul save chat state din fluxul componentei */
  private saveChatState(): void {
    try {
      const state: PersistedVetChatState = {
        version: this.storageVersion,
        animalSpecies: this.animalSpecies,
        animalName: this.animalName,
        chatStarted: this.chatStarted,
        language: this.language,
        conversationHistory: this.conversationHistory,
        displayMessages: this.displayMessages,
        userInput: this.userInput,
        diagnosisDone: this.diagnosisDone,
        mlResult: this.mlResult,
      };
      sessionStorage.setItem(this.getStorageKey(), JSON.stringify(state));
    } catch {}
  }
  /** gestioneaza pasul restore chat state din fluxul componentei */
  private restoreChatState(): void {
    try {
      const raw = sessionStorage.getItem(this.getStorageKey());
      if (!raw) return;

      const state = JSON.parse(raw) as Partial<PersistedVetChatState>;
      if (state.version !== this.storageVersion) return;

      this.animalSpecies = typeof state.animalSpecies === 'string'
        ? state.animalSpecies
        : this.animalSpecies;
      this.animalName = typeof state.animalName === 'string'
        ? state.animalName
        : this.animalName;
      this.chatStarted = Boolean(state.chatStarted);
      this.language = state.language === 'en' ? 'en' : 'ro';
      this.conversationHistory = Array.isArray(state.conversationHistory)
        ? state.conversationHistory
        : [];
      this.displayMessages = Array.isArray(state.displayMessages)
        ? state.displayMessages
        : [];
      this.userInput = typeof state.userInput === 'string'
        ? state.userInput
        : '';
      this.diagnosisDone = Boolean(state.diagnosisDone);
      this.mlResult = state.mlResult ?? null;
      this.loading = false;

      if (this.chatStarted || this.displayMessages.length > 0 || this.mlResult) {
        this.shouldScroll = true;
        this.shouldFocus = !this.diagnosisDone;
      }
    } catch {}
  }
  /** gestioneaza pasul clear chat state din fluxul componentei */
  private clearChatState(): void {
    try {
      sessionStorage.removeItem(this.getStorageKey());
    } catch {}
  }
  /**
   * intoarce valoarea calculata pentru get ai communication error message
   *
   * @param error eroarea primita de la apelul catre serviciul AI
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private getAiCommunicationErrorMessage(error: any): string {
    if (error?.name === 'TimeoutError') {
      return 'Raspunsul AI dureaza prea mult. Modelul local inca proceseaza; incercati din nou peste cateva momente.';
    }

    if (error?.status === 403) {
      return 'Acces refuzat. Modulul AI este disponibil doar pentru conturi VET sau ADMIN.';
    }

    if (error?.status === 0) {
      return 'Backend-ul nu raspunde. Verificati ca Spring Boot ruleaza pe portul 8080.';
    }

    if (error?.status === 503) {
      return 'Serviciul AI nu este disponibil. Verificati ca rulati: python AI_MODEL/vet_chat.py --api';
    }

    return 'Eroare de comunicare cu serverul AI. Incercati din nou.';
  }
  /** aplica ajustarile care trebuie facute dupa actualizarea interfetei */
  ngAfterViewChecked(): void {
    if (this.shouldScroll) {
      this.scrollToBottom();
      this.shouldScroll = false;
    }
    if (this.shouldFocus) {
      this.chatTextarea?.nativeElement?.focus();
      this.shouldFocus = false;
    }
  }
  /** duce conversatia la ultimul mesaj afisat */
  private scrollToBottom(): void {
    setTimeout(() => {
      try {
        const el = this.messagesContainer?.nativeElement;
        if (el) el.scrollTop = el.scrollHeight;
      } catch {}
    }, 50);
  }
  /** porneste conversatia cu asistentul veterinar */
  startChat(): void {
    if (!this.animalSpecies.trim()) return;
    this.chatStarted = true;
    this.loading = true;
    this.mlResult = null;
    this.diagnosisDone = false;
    this.displayMessages = [];
    this.conversationHistory = [];

    const displayName = this.animalName.trim();
    const startMsg = displayName
      ? `start consultatie clinica, pacient: ${displayName}, specie: ${this.animalSpecies}`
      : `start consultatie clinica, specie: ${this.animalSpecies}`;
    const history: ChatMessage[] = [{ role: 'user', content: startMsg }];
    this.conversationHistory = [...history];
    this.saveChatState();

    const startTime = Date.now();
    const MIN_TYPING_MS = 2000;

    this.vetChatService.chat({
      messages: history,
      animalName: this.animalSpecies,
      animalDisplayName: this.animalName.trim(),
      language: this.language,
    }).subscribe({
      next: (resp) => {
        const elapsed = Date.now() - startTime;
        const delay = Math.max(0, MIN_TYPING_MS - elapsed);
        setTimeout(() => {
          const replyText = (resp.reply ?? '').trim();
          this.conversationHistory = replyText
            ? [...history, { role: 'assistant', content: replyText }]
            : [...history];
          this.displayMessages = replyText
            ? [{ role: 'assistant', content: replyText }]
            : [];
          this.loading = false;
          this.shouldScroll = true;
          this.saveChatState();
        }, delay);
      },
      error: (error) => {
        const elapsed = Date.now() - startTime;
        const delay = Math.max(0, MIN_TYPING_MS - elapsed);
        setTimeout(() => {
          this.displayMessages = [{
            role: 'assistant',
            content: this.getAiCommunicationErrorMessage(error),
          }];
          this.loading = false;
          this.saveChatState();
        }, delay);
      },
    });
  }
  /** curata conversatia si rezultatele asociate */
  resetChat(): void {
    this.chatStarted = false;
    this.conversationHistory = [];
    this.displayMessages = [];
    this.mlResult = null;
    this.diagnosisDone = false;
    this.userInput = '';
    this.loading = false;
    this.clearChatState();
  }
  /** trimite mesajul catre conversatia activa */
  sendMessage(): void {
    const text = this.userInput.trim();
    if (!text || this.loading || this.diagnosisDone) return;

    this.userInput = '';
    this.displayMessages.push({ role: 'user', content: text });
    this.conversationHistory.push({ role: 'user', content: text });
    this.loading = true;
    this.shouldScroll = true;
    this.saveChatState();

    this.vetChatService
      .chat({
        messages: this.conversationHistory,
        animalName: this.animalSpecies,
        animalDisplayName: this.animalName.trim(),
        language: this.language,
      })
      .subscribe({
        next: (resp) => {
          /** aplica raspunsul primit de la serviciul veterinar in istoricul conversatiei */
          const finalizeResponse = () => {
            const replyText = (resp.reply ?? '').trim();
            if (replyText) {
              this.conversationHistory.push({
                role: 'assistant',
                content: replyText,
              });
              this.displayMessages.push({ role: 'assistant', content: replyText });
            }
            this.loading = false;
            this.shouldScroll = true;
            this.shouldFocus = true;

            if (resp.formattedDiagnosis) {
              this.mlResult = resp.formattedDiagnosis;
              this.diagnosisDone = true;
              this.shouldScroll = true;
            }
            this.saveChatState();
          };

          if (resp.formattedDiagnosis) {
            setTimeout(finalizeResponse, this.finalDiagnosisDelayMs);
            return;
          }

          finalizeResponse();
        },
        error: (error) => {
          this.displayMessages.push({
            role: 'assistant',
            content: this.getAiCommunicationErrorMessage(error),
          });
          this.loading = false;
          this.shouldFocus = true;
          this.saveChatState();
        },
      });
  }
  /**
   * trateaza evenimentul on enter
   *
   * @param event evenimentul declansat din interfata
   */
  onEnter(event: Event): void {
    const ke = event as KeyboardEvent;
    if (!ke.shiftKey) {
      event.preventDefault();
      this.sendMessage();
    }
  }
  /**
   * intoarce valoarea calculata pentru get species icon
   *
   * @param species lista sau valoarea speciilor folosita in formular
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  getSpeciesIcon(species: string): string {
    const map: Record<string, string> = {
      Dog: '🐕', Cat: '🐈', Horse: '🐎', Bird: '🐦',
      Rabbit: '🐇', Hamster: '🐹', Bovine: '🐄', Ovine: '🐑', Porcine: '🐖',
    };
    return map[species] ?? '🐾';
  }
  /**
   * gestioneaza pasul urgency class din fluxul componentei
   *
   * @param u nivelul de urgenta pentru care se alege clasa CSS
   * @return clasa CSS folosita pentru afisare
   */
  urgencyClass(u: string): string {
    if (!u) return 'badge-neutral';
    const l = u.toLowerCase();
    if (l.includes('critical') || l.includes('critic')) return 'badge-critical';
    if (l.includes('high') || l.includes('urgent') || l.includes('inalt')) return 'badge-high';
    if (l.includes('medium') || l.includes('moderat')) return 'badge-medium';
    return 'badge-low';
  }
  /**
   * gestioneaza pasul differential heading din fluxul componentei
   *
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  differentialHeading(): string {
    const count = this.mlResult?.differentialDiagnoses?.length ?? 0;
    const base = this.language === 'en'
      ? 'Differential diagnosis'
      : 'Diagnostic diferențial';

    return count > 0 ? `${base} (top ${count})` : base;
  }

  /**
   * construieste si descarca raportul PDF pentru diagnosticul AI afisat in conversatie
   */
  async downloadDiagnosisReportPdf(): Promise<void> {
    if (!this.mlResult) return;

    const lines = this.buildDiagnosisReportLines();
    const logo = await this.loadPdfLogo();
    const pdfBytes = this.createSimplePdf(lines, logo);
    const pdfBuffer = pdfBytes.buffer.slice(
      pdfBytes.byteOffset,
      pdfBytes.byteOffset + pdfBytes.byteLength
    ) as ArrayBuffer;
    const blob = new Blob([pdfBuffer], { type: 'application/pdf' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    const patient = this.safeFilePart(this.animalName || 'animal');
    const date = new Date().toISOString().slice(0, 10);

    link.href = url;
    link.download = `diagnostic-ai-${patient}-${date}.pdf`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
    console.info('[AI Report] PDF downloaded.');
  }
  /**
   * gestioneaza pasul build diagnosis report lines din fluxul componentei
   *
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private buildDiagnosisReportLines(): string[] {
    if (!this.mlResult) return [];

    const isEnglish = this.language === 'en';
    const result = this.mlResult;
    const patientName = this.animalName.trim() || (isEnglish ? 'Not specified' : 'Nespecificat');
    const generatedAt = new Date().toLocaleString(isEnglish ? 'en-US' : 'ro-RO');

    return [
      `${isEnglish ? 'Patient' : 'Pacient'}: ${patientName}`,
      `${isEnglish ? 'Species' : 'Specie'}: ${this.animalSpecies}`,
      `${isEnglish ? 'Generated at' : 'Generat la'}: ${generatedAt}`,
      '',
      `${isEnglish ? 'Primary diagnosis' : 'Diagnostic principal'}: ${result.primaryDiagnosis}`,
      `${isEnglish ? 'Model confidence' : 'Confidenta model'}: ${result.confidence}%`,
      `${isEnglish ? 'Urgency' : 'Urgenta'}: ${result.urgencyLevel}`,
      `${isEnglish ? 'Severity' : 'Severitate'}: ${result.severityLevel}`,
      `${isEnglish ? 'Disease probability' : 'Probabilitate boala'}: ${result.probabilityLevel}`,
      ...(result.lowConfidence
        ? [
            '',
            isEnglish
              ? 'Low model confidence: interpret the differential list cautiously.'
              : 'Incredere scazuta: lista diferentiala trebuie interpretata cu prudenta.',
          ]
        : []),
      '',
      `${this.differentialHeading()}:`,
      ...result.differentialDiagnoses.map((item, index) => `${index + 1}. ${item}`),
      '',
      `${isEnglish ? 'Recommended diagnostic investigations' : 'Investigatii paraclinice recomandate'}:`,
      ...result.recommendedInvestigations.map((item) => `- ${item}`),
      '',
      `${isEnglish ? 'Initial management' : 'Conduita initiala'}:`,
      ...result.initialManagement.map((item) => `- ${item}`),
      '',
      isEnglish
        ? 'This AI report is advisory and does not replace the veterinarian clinical decision.'
        : 'Acest raport AI are rol orientativ si nu inlocuieste decizia medicului veterinar.',
    ];
  }

  /**
   * incarca logo-ul aplicatiei si il pregateste pentru includerea in PDF
   *
   * @return datele imaginii pentru PDF sau null daca logo-ul nu poate fi incarcat
   */
  private async loadPdfLogo(): Promise<PdfLogoImage | null> {
    try {
      const response = await fetch('/animalcare-logo-dark.svg', { cache: 'force-cache' });
      if (!response.ok) return null;

      const svgText = await response.text();
      const svgBlob = new Blob([svgText], { type: 'image/svg+xml' });
      const svgUrl = URL.createObjectURL(svgBlob);

      try {
        const image = await this.loadImage(svgUrl);
        const width = image.naturalWidth || 560;
        const height = image.naturalHeight || 160;
        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;

        const context = canvas.getContext('2d');
        if (!context) return null;

        context.fillStyle = '#ffffff';
        context.fillRect(0, 0, width, height);
        context.drawImage(image, 0, 0, width, height);

        const jpegDataUrl = canvas.toDataURL('image/jpeg', 0.94);
        const base64 = jpegDataUrl.split(',')[1] ?? '';
        const bytes = this.base64ToBytes(base64);
        const drawWidth = 185;
        const drawHeight = Math.round(drawWidth * height / width);

        return {
          width,
          height,
          drawWidth,
          drawHeight,
          hexData: this.bytesToHex(bytes),
        };
      } finally {
        URL.revokeObjectURL(svgUrl);
      }
    } catch {
      return null;
    }
  }
  /**
   * incarca datele pentru load image
   *
   * @param src adresa imaginii care trebuie incarcata
   * @return imaginea incarcata si pregatita pentru folosire
   */
  private loadImage(src: string): Promise<HTMLImageElement> {
    return new Promise((resolve, reject) => {
      const image = new Image();
      image.onload = () => resolve(image);
      image.onerror = () => reject(new Error('Logo image could not be loaded'));
      image.src = src;
    });
  }
  /**
   * gestioneaza pasul base64to bytes din fluxul componentei
   *
   * @param base64 textul base64 care trebuie transformat in bytes
   * @return datele binare construite de metoda
   */
  private base64ToBytes(base64: string): Uint8Array {
    const binary = atob(base64);
    const bytes = new Uint8Array(binary.length);

    for (let i = 0; i < binary.length; i++) {
      bytes[i] = binary.charCodeAt(i);
    }

    return bytes;
  }
  /**
   * gestioneaza pasul bytes to hex din fluxul componentei
   *
   * @param bytes datele binare care trebuie convertite
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private bytesToHex(bytes: Uint8Array): string {
    return Array.from(bytes)
      .map((byte) => byte.toString(16).padStart(2, '0'))
      .join('');
  }
  /**
   * creeaza inregistrarea pentru create simple pdf
   *
   * @param lines liniile de text care trebuie puse in PDF
   * @param logo imaginea logo-ului folosita in PDF, daca exista
   * @return datele binare construite de metoda
   */
  private createSimplePdf(lines: string[], logo: PdfLogoImage | null): Uint8Array {
    const encoder = new TextEncoder();
    const pageWidth = 595;
    const pageHeight = 842;
    const marginX = 50;
    const startY = 758;
    const lineHeight = 15;
    const maxLinesPerPage = 43;
    const wrappedLines = lines.flatMap((line) => this.wrapPdfLine(line, 88));
    const pages: string[][] = [];

    for (let i = 0; i < wrappedLines.length; i += maxLinesPerPage) {
      pages.push(wrappedLines.slice(i, i + maxLinesPerPage));
    }

    if (pages.length === 0) {
      pages.push(['']);
    }

    const objects: string[] = [''];
    const pageObjectIds: number[] = [];
    const contentObjectIds: number[] = [];
    let nextObjectId = 3;

    for (let i = 0; i < pages.length; i++) {
      pageObjectIds.push(nextObjectId++);
      contentObjectIds.push(nextObjectId++);
    }

    const fontObjectId = nextObjectId++;
    const logoFontObjectId = nextObjectId++;
    const imageObjectId = logo ? nextObjectId++ : null;
    objects[1] = '<< /Type /Catalog /Pages 2 0 R >>';
    objects[2] = `<< /Type /Pages /Kids [${pageObjectIds.map((id) => `${id} 0 R`).join(' ')}] /Count ${pages.length} >>`;
    objects[fontObjectId] = '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>';
    objects[logoFontObjectId] = '<< /Type /Font /Subtype /Type1 /BaseFont /Times-Italic >>';

    if (logo && imageObjectId) {
      objects[imageObjectId] =
        `<< /Type /XObject /Subtype /Image /Width ${logo.width} /Height ${logo.height} ` +
        `/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter [/ASCIIHexDecode /DCTDecode] ` +
        `/Length ${logo.hexData.length + 1} >>\nstream\n${logo.hexData}>\nendstream`;
    }

    pages.forEach((pageLines, index) => {
      const content = this.buildPdfPageContent(pageLines, marginX, startY, lineHeight, index + 1, pages.length, logo);
      const pageObjectId = pageObjectIds[index];
      const contentObjectId = contentObjectIds[index];
      const xObjectResource = imageObjectId ? `/XObject << /Logo ${imageObjectId} 0 R >> ` : '';

      objects[pageObjectId] =
        `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${pageWidth} ${pageHeight}] ` +
        `/Resources << /Font << /F1 ${fontObjectId} 0 R /F2 ${logoFontObjectId} 0 R >> ${xObjectResource}>> /Contents ${contentObjectId} 0 R >>`;
      objects[contentObjectId] =
        `<< /Length ${encoder.encode(content).length} >>\nstream\n${content}\nendstream`;
    });

    let pdf = '%PDF-1.4\n';
    const offsets = [0];

    for (let i = 1; i < objects.length; i++) {
      offsets[i] = encoder.encode(pdf).length;
      pdf += `${i} 0 obj\n${objects[i]}\nendobj\n`;
    }

    const xrefOffset = encoder.encode(pdf).length;
    pdf += `xref\n0 ${objects.length}\n`;
    pdf += '0000000000 65535 f \n';

    for (let i = 1; i < objects.length; i++) {
      pdf += `${String(offsets[i]).padStart(10, '0')} 00000 n \n`;
    }

    pdf += `trailer\n<< /Size ${objects.length} /Root 1 0 R >>\n`;
    pdf += `startxref\n${xrefOffset}\n%%EOF`;

    return encoder.encode(pdf);
  }

  private buildPdfPageContent(
    lines: string[],
    x: number,
    y: number,
    lineHeight: number,
    pageNumber: number,
    pageCount: number,
    logo: PdfLogoImage | null
  ): string {
    const reportTitle = this.language === 'en'
      ? 'Differential Diagnosis Report'
      : 'Raport Diagnostic Diferential';
    const content = [
      this.buildPdfHeader(reportTitle, logo),
      'BT',
      '/F1 11 Tf',
      `${x} ${y} Td`,
    ];

    lines.forEach((line, index) => {
      if (index > 0) {
        content.push(`0 -${lineHeight} Td`);
      }
      content.push(`(${this.escapePdfText(line)}) Tj`);
    });

    content.push('ET');
    content.push(
      'BT',
      '/F1 9 Tf',
      '0.42 0.49 0.58 rg',
      `500 35 Td`,
      `(Page ${pageNumber}/${pageCount}) Tj`,
      'ET'
    );
    return content.join('\n');
  }
  /**
   * gestioneaza pasul build pdf header din fluxul componentei
   *
   * @param reportTitle titlul raportului care apare in antetul PDF
   * @param logo imaginea logo-ului folosita in PDF, daca exista
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private buildPdfHeader(reportTitle: string, logo: PdfLogoImage | null): string {
    if (logo) {
      return [
        'BT',
        '/F1 19 Tf',
        '0.10 0.23 0.36 rg',
        '50 804 Td',
        `(${this.escapePdfText(reportTitle)}) Tj`,
        'ET',
        'q',
        `${logo.drawWidth} 0 0 ${logo.drawHeight} 360 790 cm`,
        '/Logo Do',
        'Q',
        'q',
        '0.86 0.89 0.94 RG',
        '1 w',
        '50 778 m',
        '545 778 l',
        'S',
        'Q',
      ].join('\n');
    }

    return [
      'q',
      '0.39 0.46 0.96 rg',
      this.pdfEllipse(78, 790, 28, 28),
      'f',
      'Q',
      'q',
      '0.28 0.34 0.86 rg',
      this.pdfEllipse(86, 782, 18, 16),
      'f',
      'Q',
      'q',
      '1 1 1 rg',
      this.pdfEllipse(64, 800, 5, 6),
      this.pdfEllipse(77, 805, 6, 7),
      this.pdfEllipse(91, 800, 5, 6),
      this.pdfEllipse(78, 786, 17, 12),
      'Q',
      'q',
      '0.98 0.82 0.25 RG',
      '2 w',
      '91 814 m',
      '98 824 110 814 98 804 c',
      '86 814 91 824 98 814 c',
      'S',
      'Q',
      'BT',
      '/F2 29 Tf',
      '0.10 0.23 0.36 rg',
      '122 798 Td',
      '(AnimalCare) Tj',
      'ET',
      'q',
      '0.25 0.38 0.78 RG',
      '2.4 w',
      '150 782 m',
      '228 770 330 773 428 783 c',
      'S',
      'Q',
      'BT',
      '/F1 13 Tf',
      '0.22 0.38 0.64 rg',
      '122 758 Td',
      `(${this.escapePdfText(reportTitle)}) Tj`,
      'ET',
      'q',
      '0.86 0.89 0.94 RG',
      '1 w',
      '50 738 m',
      '545 738 l',
      'S',
      'Q',
    ].join('\n');
  }
  /**
   * gestioneaza pasul pdf ellipse din fluxul componentei
   *
   * @param cx coordonata x a centrului elipsei
   * @param cy coordonata y a centrului elipsei
   * @param rx raza orizontala a elipsei
   * @param ry raza verticala a elipsei
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private pdfEllipse(cx: number, cy: number, rx: number, ry: number): string {
    const c = 0.5522847498;
    const x0 = cx - rx;
    const x1 = cx - rx * c;
    const x2 = cx + rx * c;
    const x3 = cx + rx;
    const y0 = cy - ry;
    const y1 = cy - ry * c;
    const y2 = cy + ry * c;
    const y3 = cy + ry;

    return [
      `${cx} ${y3} m`,
      `${x2} ${y3} ${x3} ${y2} ${x3} ${cy} c`,
      `${x3} ${y1} ${x2} ${y0} ${cx} ${y0} c`,
      `${x1} ${y0} ${x0} ${y1} ${x0} ${cy} c`,
      `${x0} ${y2} ${x1} ${y3} ${cx} ${y3} c`,
      'f',
    ].join('\n');
  }
  /**
   * gestioneaza pasul wrap pdf line din fluxul componentei
   *
   * @param line linia de text care trebuie impartita
   * @param maxChars numarul maxim de caractere permis pe o linie
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private wrapPdfLine(line: string, maxChars: number): string[] {
    const normalized = this.normalizePdfText(line);

    if (normalized.length <= maxChars) {
      return [normalized];
    }

    const words = normalized.split(/\s+/);
    const result: string[] = [];
    let current = '';

    words.forEach((word) => {
      const next = current ? `${current} ${word}` : word;

      if (next.length > maxChars && current) {
        result.push(current);
        current = word;
      } else {
        current = next;
      }
    });

    if (current) {
      result.push(current);
    }

    return result;
  }
  /**
   * gestioneaza pasul normalize pdf text din fluxul componentei
   *
   * @param value valoarea care trebuie curatata sau formatata
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private normalizePdfText(value: string): string {
    const replacements: Record<string, string> = {
      ă: 'a', â: 'a', î: 'i', ș: 's', ş: 's', ț: 't', ţ: 't',
      Ă: 'A', Â: 'A', Î: 'I', Ș: 'S', Ş: 'S', Ț: 'T', Ţ: 'T',
      '–': '-', '—': '-', '“': '"', '”': '"', '’': "'",
    };

    return value
      .replace(/[ăâîșşțţĂÂÎȘŞȚŢ–—“”’]/g, (char) => replacements[char] ?? char)
      .replace(/[^\x20-\x7E]/g, '');
  }
  /**
   * gestioneaza pasul escape pdf text din fluxul componentei
   *
   * @param value valoarea care trebuie curatata sau formatata
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private escapePdfText(value: string): string {
    return this.normalizePdfText(value)
      .replace(/\\/g, '\\\\')
      .replace(/\(/g, '\\(')
      .replace(/\)/g, '\\)');
  }
  /**
   * gestioneaza pasul safe file part din fluxul componentei
   *
   * @param value valoarea care trebuie curatata sau formatata
   * @return textul pregatit pentru afisare sau folosire mai departe
   */
  private safeFilePart(value: string): string {
    const normalized = this.normalizePdfText(value)
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '');

    return normalized || 'animal';
  }
  /** trateaza evenimentul on setup change */
  onSetupChange(): void {
    this.saveChatState();
  }
  /** trateaza evenimentul on draft change */
  onDraftChange(): void {
    this.saveChatState();
  }
  /**
   * schimba limba raspunsurilor asistentului
   *
   * @param language limba selectata pentru interfata chatului
   */
  setLanguage(language: 'ro' | 'en'): void {
    this.language = language;
    this.saveChatState();
  }
}
