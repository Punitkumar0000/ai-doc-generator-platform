import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ChangeDetectorRef, Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable, timeout } from 'rxjs';

type InputMode = 'code' | 'file' | 'github' | 'repo';

interface DocRequest {
  code: string;
  language: string;
}

@Component({
  selector: 'app-root',
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  protected readonly modes: Array<{ id: InputMode; label: string }> = [
    { id: 'code', label: 'Code' },
    { id: 'file', label: 'File' },
    { id: 'github', label: 'GitHub file' },
    { id: 'repo', label: 'Repository' },
  ];

  protected mode: InputMode = 'code';
  protected language = 'java';
  protected code = '';
  protected githubUrl = '';
  protected repoUrl = '';
  protected selectedFile: File | null = null;
  protected result = 'Generated documentation will appear here.';
  protected status = 'Ready';
  protected isError = false;
  protected isWorking = false;

  constructor(
    private readonly http: HttpClient,
    private readonly changeDetector: ChangeDetectorRef
  ) {}

  protected setMode(mode: InputMode): void {
    this.mode = mode;
    this.setStatus('Ready');
  }

  protected onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.selectedFile = input.files?.[0] ?? null;
  }

  protected generateDocs(): void {
    const validationError = this.validateInput();

    if (validationError) {
      this.result = validationError;
      this.setStatus('Needs input', true);
      return;
    }

    this.isWorking = true;
    this.result = 'Generating documentation...';
    this.setStatus('Working');

    const request$ = this.createRequest().pipe(timeout(45000));

    request$.subscribe({
      next: (response) => {
        this.result = response;
        this.setStatus('Done');
        this.isWorking = false;
        this.changeDetector.detectChanges();
      },
      error: (error) => {
        this.result = this.errorMessage(error);
        this.setStatus('Failed', true);
        this.isWorking = false;
        this.changeDetector.detectChanges();
      },
    });
  }

  protected async copyResult(): Promise<void> {
    await navigator.clipboard.writeText(this.result);
    this.setStatus('Copied');
  }

  private createRequest(): Observable<string> {
    if (this.mode === 'code') {
      const payload: DocRequest = {
        code: this.code,
        language: this.language.trim(),
      };

      return this.http.post('/api/docs', payload, { responseType: 'text' });
    }

    if (this.mode === 'file') {
      const body = new FormData();
      body.append('file', this.selectedFile as File);
      body.append('language', this.language.trim());

      return this.http.post('/api/docs/upload', body, { responseType: 'text' });
    }

    if (this.mode === 'github') {
      const body = new URLSearchParams({
        url: this.githubUrl.trim(),
        language: this.language.trim(),
      });

      return this.http.post('/api/docs/github', body.toString(), {
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        responseType: 'text',
      });
    }

    const body = new URLSearchParams({
      repoUrl: this.repoUrl.trim(),
      language: this.language.trim(),
    });

    return this.http.post('/api/docs/github-repo', body.toString(), {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      responseType: 'text',
    });
  }

  private validateInput(): string {
    if (!this.language.trim()) {
      return 'Enter a language.';
    }

    if (this.mode === 'code' && !this.code.trim()) {
      return 'Paste code to document.';
    }

    if (this.mode === 'file' && !this.selectedFile) {
      return 'Choose a source file.';
    }

    if (this.mode === 'github' && !this.githubUrl.trim()) {
      return 'Enter a GitHub file URL.';
    }

    if (this.mode === 'repo' && !this.repoUrl.trim()) {
      return 'Enter a repository URL.';
    }

    return '';
  }

  private setStatus(message: string, isError = false): void {
    this.status = message;
    this.isError = isError;
  }

  private errorMessage(error: unknown): string {
    if (error && typeof error === 'object' && 'name' in error && error.name === 'TimeoutError') {
      return 'The request took too long. Check that the GitHub URL is reachable and the AI service is running.';
    }

    if (error && typeof error === 'object' && 'message' in error && typeof error.message === 'string') {
      return error.message;
    }

    return 'Request failed.';
  }
}
