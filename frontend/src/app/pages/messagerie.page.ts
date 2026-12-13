import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { dateCourteFr, heureFr } from '../core/format';
import { IllustrationComponent } from '../core/illustrations';

interface PersonneRole { id: number; nom: string; prenom: string; role: string; }
interface Message {
  id: number; filUuid: string; objet: string; contenu: string;
  expediteur: PersonneRole; destinataire: PersonneRole;
  lu: boolean; creeLe: string; reponseAId: number | null;
}
interface Destinataire { id: number; nom: string; prenom: string; role: string; }
interface Fil { filUuid: string; sujet: string | null; messages: Message[]; }

/** Messagerie interne : boites, fils, composition avec destinataires autorises par l'API. */
@Component({
  selector: 'app-messagerie',
  standalone: true,
  imports: [IllustrationComponent],
  template: `
    <h1 class="text-2xl mb-1">Messagerie</h1>
    <p class="text-nuit-400 mb-5">Communication entre la direction, les professeurs et les familles.</p>

    <div class="grid lg:grid-cols-[1fr_1.4fr] gap-4">
      <!-- Boite -->
      <div class="carte flex flex-col max-h-[70vh]">
        <div class="flex border-b border-nuit-100 dark:border-nuit-800">
          <button class="flex-1 px-4 py-3 text-sm font-medium" [class.text-primaire]="boite() === 'recus'"
                  (click)="changerBoite('recus')">Reçus</button>
          <button class="flex-1 px-4 py-3 text-sm font-medium" [class.text-primaire]="boite() === 'envoyes'"
                  (click)="changerBoite('envoyes')">Envoyés</button>
        </div>
        <div class="flex-1 overflow-y-auto divide-y divide-nuit-100 dark:divide-nuit-800">
          @for (m of liste(); track m.id) {
            <button class="w-full text-left px-4 py-3 hover:bg-nuit-50 dark:hover:bg-nuit-800/60 transition duration-rapide"
                    (click)="ouvrir(m)">
              <div class="flex items-center justify-between gap-2">
                <p class="font-medium truncate">{{ m.objet }}</p>
                @if (!m.lu && boite() === 'recus') { <span class="h-2 w-2 rounded-full bg-primaire shrink-0"></span> }
              </div>
              <p class="text-nuit-400 text-sm truncate">
                {{ boite() === 'recus' ? m.expediteur.prenom + ' ' + m.expediteur.nom : m.destinataire.prenom + ' ' + m.destinataire.nom }}
              </p>
            </button>
          }
          @if (liste().length === 0) {
            <div class="px-4 py-8 text-center">
              <app-illustration nom="aucun-message" class="mx-auto w-36" />
              <p class="mt-2 text-nuit-400 text-sm">Boîte vide.</p>
              <p class="mt-1 text-nuit-300 dark:text-nuit-500 text-xs">Les nouveaux messages apparaîtront ici.</p>
            </div>
          }
        </div>
      </div>

      <!-- Lecture / composition -->
      <div class="carte p-5 max-h-[70vh] overflow-y-auto">
        @if (fil(); as f) {
          <h2 class="text-lg mb-4">{{ f.sujet }}</h2>
          <div class="space-y-4 mb-6">
            @for (m of f.messages; track m.id) {
              <div class="rounded-carte border border-nuit-100 dark:border-nuit-800 p-4" [class.bg-nuit-50]="m.destinataire.id === moi()" [class.dark:bg-nuit-800]="m.destinataire.id === moi()">
                <p class="text-sm text-nuit-400 mb-1">
                  {{ m.expediteur.prenom }} {{ m.expediteur.nom }} — {{ dateCourteFr(m.creeLe) }} {{ heureFr(m.creeLe) }}
                </p>
                <p class="whitespace-pre-line">{{ m.contenu }}</p>
                @if (moi() !== m.expediteur.id) {
                  <button class="bouton-secondaire !px-3 !py-1.5 mt-3" (click)="preparerReponse(m)">Répondre</button>
                }
              </div>
            }
          </div>
        } @else {
          <p class="text-nuit-400 mb-4">Sélectionnez un message ou rédigez un nouveau courriel.</p>
        }

        <form (submit)="envoyer($event)">
          <h3 class="font-medium mb-3">{{ fil() ? 'Répondre' : 'Nouveau message' }}</h3>
          <label class="block mb-3">
            <span class="mb-1 block text-nuit-400 text-sm">Destinataire</span>
            <select class="champ" name="destinataireId" required>
              <option value="">Choisir…</option>
              @for (d of destinataires(); track d.id) {
                <option [value]="d.id">{{ d.prenom }} {{ d.nom }} ({{ libelle(d.role) }})</option>
              }
            </select>
          </label>
          <label class="block mb-3">
            <span class="mb-1 block text-nuit-400 text-sm">Objet</span>
            <input class="champ" name="objet" required [value]="objet()" (input)="objet.set($any($event.target).value)" maxlength="150" />
          </label>
          <label class="block mb-4">
            <span class="mb-1 block text-nuit-400 text-sm">Message</span>
            <textarea class="champ" name="contenu" rows="4" required></textarea>
          </label>
          <button type="submit" class="bouton-primaire w-full">Envoyer</button>
        </form>
      </div>
    </div>
  `,
})
export class MessageriePage {
  private readonly http = inject(HttpClient);

  readonly boite = signal<'recus' | 'envoyes'>('recus');
  readonly liste = signal<Message[]>([]);
  readonly destinataires = signal<Destinataire[]>([]);
  readonly fil = signal<Fil | null>(null);
  readonly objet = signal('');
  readonly reponseAId = signal<number | null>(null);

  moi(): number {
    const brut = localStorage.getItem('utilisateur');
    return brut ? JSON.parse(brut).id : 0;
  }

  constructor() {
    this.chargerBoite();
    this.http.get<Destinataire[]>(`${environment.apiUrl}/messages/destinataires`).subscribe(d => this.destinataires.set(d));
  }

  changerBoite(b: 'recus' | 'envoyes'): void {
    this.boite.set(b);
    this.chargerBoite();
  }

  chargerBoite(): void {
    this.http.get<{ contenu: Message[] }>(`${environment.apiUrl}/messages`, { params: { boite: this.boite() } })
      .subscribe(p => this.liste.set(p.contenu));
  }

  ouvrir(m: Message): void {
    this.http.get<Fil>(`${environment.apiUrl}/messages/fil/${m.filUuid}`).subscribe(f => {
      this.fil.set(f);
      this.objet.set(f.sujet?.startsWith('RE :') ? f.sujet : `RE : ${f.sujet ?? ''}`);
      // Marquer lu si destinataire
      if (!m.lu && this.moi() === m.destinataire.id) {
        this.http.post(`${environment.apiUrl}/messages/${m.id}/lecture`, {}).subscribe(() => this.chargerBoite());
      }
    });
  }

  preparerReponse(m: Message): void {
    this.reponseAId.set(m.id);
    this.objet.set(m.objet.startsWith('RE :') ? m.objet : `RE : ${m.objet}`);
  }

  envoyer(evenement: Event): void {
    evenement.preventDefault();
    const f = (evenement.target as HTMLFormElement).elements as any;
    const corps: any = {
      destinataireId: Number(f['destinataireId'].value),
      objet: this.objet().trim(),
      contenu: (f['contenu'].value as string).trim(),
    };
    if (this.reponseAId()) { corps.reponseAId = this.reponseAId(); }
    if (!corps.destinataireId || !corps.objet || !corps.contenu) {
      return;
    }
    this.http.post<Message>(`${environment.apiUrl}/messages`, corps).subscribe({
      next: () => {
        this.reponseAId.set(null);
        this.objet.set('');
        (evenement.target as HTMLFormElement).reset();
        this.chargerBoite();
      },
      error: err => console.error(err),
    });
  }

  protected readonly libelle = (r: string) => ({ ADMIN: 'Administration', PROFESSEUR: 'Professeur', PARENT: 'Parent' })[r] ?? r;
  protected readonly dateCourteFr = dateCourteFr;
  protected readonly heureFr = heureFr;
}
