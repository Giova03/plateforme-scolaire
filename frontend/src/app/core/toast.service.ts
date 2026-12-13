import { Injectable, signal } from '@angular/core';

/** Notifications utilisateur en francais (succes, erreur, information). */
@Injectable({ providedIn: 'root' })
export class ToastService {
  readonly toasts = signal<Toast[]>([]);

  succes(message: string): void {
    this.pousser(message, 'succes');
  }

  erreur(message: string): void {
    this.pousser(message, 'erreur');
  }

  info(message: string): void {
    this.pousser(message, 'info');
  }

  fermer(id: number): void {
    this.toasts.update(liste => liste.filter(t => t.id !== id));
  }

  private pousser(message: string, type: 'succes' | 'erreur' | 'info'): void {
    const id = Date.now() + Math.floor(Math.random() * 1000);
    this.toasts.update(liste => [...liste, { id, message, type }]);
    setTimeout(() => this.fermer(id), 4500);
  }
}

export interface Toast {
  id: number;
  message: string;
  type: 'succes' | 'erreur' | 'info';
}
