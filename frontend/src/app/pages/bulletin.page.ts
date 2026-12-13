import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AuthService } from '../core/auth.service';
import { environment } from '../../environments/environment';
import { moyenneFr } from '../core/format';
import { IllustrationComponent } from '../core/illustrations';

interface Periode { id: number; libelle: string; ouverte: boolean; }
interface BulletinLigne {
  matiere: { libelle: string };
  professeur: { nom: string; prenom: string } | null;
  notes: { id: number; valeur: number; coefficient: number; intitule: string; dateNote: string; commentaire?: string }[];
  moyenneMatiere: number | null;
  sommeCoefficients: number | null;
}
interface Bulletin {
  eleve: { id: number; prenom: string; nom: string; classe: { libelle: string } };
  periode: { libelle: string; anneeScolaire: string };
  lignes: BulletinLigne[];
  moyenneGenerale: number | null;
}

/** Bulletin de l'eleve connecte ou de ses enfants (parent), par periode. */
@Component({
  selector: 'app-bulletin',
  standalone: true,
  imports: [IllustrationComponent],
  template: `
    <h1 class="text-2xl mb-1">Bulletin</h1>
    <p class="text-nuit-400 mb-5">Moyennes pondérées par les coefficients.</p>

    <div class="carte p-5 mb-6 grid gap-3 sm:grid-cols-3">
      @if (enfants().length > 0) {
        <label><span class="mb-1 block text-nuit-400 text-sm">Enfant</span>
          <select class="champ" (change)="choisirEleve($any($event.target).value)">
            @for (e of enfants(); track e.id) { <option [value]="e.id">{{ e.prenom }} {{ e.nom }}</option> }
          </select></label>
      }
      <label><span class="mb-1 block text-nuit-400 text-sm">Période</span>
        <select class="champ" (change)="charger($any($event.target).value)">
          @for (p of periodes(); track p.id) { <option [value]="p.id">{{ p.libelle }}</option> }
        </select></label>
    </div>

    @if (bulletin(); as b) {
      <div class="carte p-6 mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <p class="text-nuit-400 text-sm">Moyenne générale — {{ b.eleve.prenom }} {{ b.eleve.nom }} ({{ b.eleve.classe.libelle }})</p>
          <p class="text-4xl font-semibold mt-1">{{ moyenneFr(b.moyenneGenerale) }} <span class="text-lg text-nuit-400 font-normal">/ 20</span></p>
        </div>
        <span class="etiquette bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent">{{ b.periode.libelle }}</span>
      </div>

      @for (ligne of b.lignes; track ligne.matiere.libelle) {
        <div class="carte p-5 mb-4">
          <div class="flex items-center justify-between mb-3">
            <h2 class="text-lg">{{ ligne.matiere.libelle }}</h2>
            <div class="flex items-center gap-3">
              <span class="text-nuit-400 text-sm">{{ ligne.professeur?.prenom }} {{ ligne.professeur?.nom }}</span>
              <span class="etiquette bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent">
                {{ moyenneFr(ligne.moyenneMatiere) }}
              </span>
            </div>
          </div>
          <div class="divide-y divide-nuit-100 dark:divide-nuit-800">
            @for (n of ligne.notes; track n.id) {
              <div class="flex items-center gap-3 py-2 text-sm">
                <span class="etiquette bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent">{{ n.valeur }}</span>
                <span class="flex-1">{{ n.intitule }} <span class="text-nuit-400">(coef {{ n.coefficient }})</span></span>
                <span class="text-nuit-400">{{ n.commentaire }}</span>
              </div>
            }
          </div>
        </div>
      }
      @if (b.lignes.length === 0) {
        <div class="carte p-8 text-center text-nuit-400">
          <app-illustration nom="aucune-note" class="mx-auto w-44" />
          <p class="mt-3">Aucune note pour cette période.</p>
          <p class="mt-1 text-xs text-nuit-300 dark:text-nuit-500">Choisissez une autre période ou revenez plus tard.</p>
        </div>
      }
    }
  `,
})
export class BulletinPage {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  readonly periodes = signal<Periode[]>([]);
  readonly enfants = signal<{ id: number; nom: string; prenom: string }[]>([]);
  readonly bulletin = signal<Bulletin | null>(null);
  readonly eleveId = signal('');

  constructor() {
    this.http.get<Periode[]>(`${environment.apiUrl}/periodes`).subscribe(p => {
      this.periodes.set(p);
      this.charger(String(p[p.length - 1]?.id ?? ''));
    });
    this.http.get<any>(`${environment.apiUrl}/profil`).subscribe(p => {
      if (p.role === 'PARENT' && p.enfants?.length) {
        this.enfants.set(p.enfants);
        this.eleveId.set(String(p.enfants[0].id));
        this.rechargerBulletin();
      }
    });
  }

  choisirEleve(valeur: string): void {
    this.eleveId.set(valeur);
    this.rechargerBulletin();
  }

  charger(periodeId: string): void {
    this.periodeId.set(periodeId);
    this.rechargerBulletin();
  }

  private readonly periodeId = signal('');

  rechargerBulletin(): void {
    const periode = this.periodeId();
    if (!periode) { return; }
    let elevePart = '';
    if (this.eleveId()) { elevePart = `eleveId=${this.eleveId()}`; }
    if (this.auth.role() === 'ADMIN' && this.eleveId()) {
      // ADMIN : doit preciser l'eleve via la fiche ; sans selection, pas de bulletin
    }
    if (this.auth.role() === 'ADMIN' && !this.eleveId()) {
      this.bulletin.set(null);
      return;
    }
    const url = this.eleveId()
      ? `${environment.apiUrl}/eleves/${this.eleveId()}/bulletin?periodeId=${periode}`
      : `${environment.apiUrl}/eleves/0/bulletin?periodeId=${periode}`;
    this.http.get<Bulletin>(url).subscribe({
      next: b => this.bulletin.set(b),
      error: () => this.bulletin.set(null),
    });
  }

  protected readonly moyenneFr = moyenneFr;
}
