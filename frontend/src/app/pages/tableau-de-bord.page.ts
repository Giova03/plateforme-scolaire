import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AuthService } from '../core/auth.service';
import { IconeComponent } from '../core/icones';
import { IllustrationComponent } from '../core/illustrations';
import { environment } from '../../environments/environment';
import { moyenneFr, dateCourteFr } from '../core/format';

interface Profil {
  id: number; nom: string; prenom: string; role: string;
  classe?: { id: number; libelle: string } | null;
  enfants?: { id: number; nom: string; prenom: string; classe: string }[] | null;
  enseignements?: { id: number; matiere: { libelle: string }; classe: { libelle: string }; effectif: number }[] | null;
}

interface NoteLigne {
  id: number; valeur: number; coefficient: number; intitule: string; dateNote: string; matiere: string;
}

/** Tableau de bord adapte au role connecte. */
@Component({
  selector: 'app-tableau-de-bord',
  standalone: true,
  imports: [IconeComponent, IllustrationComponent],
  template: `
    <div class="relative overflow-hidden rounded-carte bg-gradient-to-br from-primaire to-primaire-hover p-6 mb-6 text-white shadow-surélévation">
      <div class="pointer-events-none absolute -right-10 -top-16 h-56 w-56 rounded-full bg-white/10"></div>
      <div class="pointer-events-none absolute -right-24 top-8 h-40 w-40 rounded-full bg-white/10"></div>
      <p class="text-xs font-medium uppercase tracking-wider text-white/70">Tableau de bord</p>
      <h1 class="mt-1 text-2xl text-white">Bonjour {{ auth.utilisateur()?.prenom }}</h1>
      <p class="mt-1 text-sm text-white/80">Voici votre synthèse du jour — {{ dateDuJour() }}.</p>
    </div>

    @if (chargement()) {
      <div class="grid gap-4 sm:grid-cols-3 mb-6">
        <div class="squelette h-28"></div><div class="squelette h-28"></div><div class="squelette h-28"></div>
      </div>
    }

    @if (profil(); as p) {
      @switch (p.role) {
        @case ('ADMIN') {
          <div class="grid gap-4 sm:grid-cols-3 mb-6">
            <div class="carte flex items-center gap-4 p-5">
              <span class="grid h-11 w-11 place-items-center rounded-carte bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent"><app-icone nom="eleves" /></span>
              <div><p class="text-nuit-400 text-sm">Élèves inscrits</p><p class="text-3xl font-semibold mt-0.5">222</p></div>
            </div>
            <div class="carte flex items-center gap-4 p-5">
              <span class="grid h-11 w-11 place-items-center rounded-carte bg-indigo-100 text-indigo-600 dark:bg-indigo-500/20 dark:text-indigo-300"><app-icone nom="classes" /></span>
              <div><p class="text-nuit-400 text-sm">Classes</p><p class="text-3xl font-semibold mt-0.5">9</p></div>
            </div>
            <div class="carte flex items-center gap-4 p-5">
              <span class="grid h-11 w-11 place-items-center rounded-carte bg-amber-100 text-amber-600 dark:bg-amber-500/20 dark:text-amber-300"><app-icone nom="cloche" /></span>
              <div><p class="text-nuit-400 text-sm">Messages non lus</p><p class="text-3xl font-semibold mt-0.5">{{ nonLus() }}</p></div>
            </div>
          </div>
        }
        @case ('PROFESSEUR') {
          <div class="carte p-5 mb-6">
            <h2 class="mb-4">Mes enseignements</h2>
            <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              @for (ens of p.enseignements ?? []; track ens.id) {
                <div class="rounded-champ border border-nuit-100 dark:border-nuit-800 px-4 py-3">
                  <p class="font-medium">{{ ens.matiere.libelle }}</p>
                  <p class="text-nuit-400 text-sm">{{ ens.classe.libelle }} — {{ ens.effectif }} élèves</p>
                </div>
              }
            </div>
          </div>
        }
        @case ('PARENT') {
          <div class="carte p-5 mb-6">
            <h2 class="mb-4">Mes enfants</h2>
            <div class="grid gap-3 sm:grid-cols-2">
              @for (enfant of p.enfants ?? []; track enfant.id) {
                <div class="rounded-champ border border-nuit-100 dark:border-nuit-800 px-4 py-3">
                  <p class="font-medium">{{ enfant.prenom }} {{ enfant.nom }}</p>
                  <p class="text-nuit-400 text-sm">{{ enfant.classe }}</p>
                </div>
              }
            </div>
          </div>
        }
        @case ('ELEVE') {
          <div class="grid gap-4 sm:grid-cols-2 mb-6">
            <div class="carte flex items-center gap-4 p-5">
              <span class="grid h-11 w-11 place-items-center rounded-carte bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent"><app-icone nom="classes" /></span>
              <div><p class="text-nuit-400 text-sm">Ma classe</p><p class="text-3xl font-semibold mt-0.5">{{ p.classe?.libelle }}</p></div>
            </div>
            <div class="carte flex items-center gap-4 p-5">
              <span class="grid h-11 w-11 place-items-center rounded-carte bg-amber-100 text-amber-600 dark:bg-amber-500/20 dark:text-amber-300"><app-icone nom="cloche" /></span>
              <div><p class="text-nuit-400 text-sm">Messages non lus</p><p class="text-3xl font-semibold mt-0.5">—</p></div>
            </div>
          </div>
        }
      }
    }

    @if (notes(); as liste) {
      <div class="carte p-5">
        <h2 class="mb-4">Dernières notes saisies (2e trimestre)</h2>
        @if (liste.length === 0) {
          <div class="py-4 text-center">
            <app-illustration nom="aucune-note" class="mx-auto w-44" />
            <p class="mt-3 text-nuit-400">Aucune note pour le moment.</p>
            <p class="mt-1 text-xs text-nuit-300 dark:text-nuit-500">Les nouvelles évaluations apparaîtront ici dès leur saisie.</p>
          </div>
        } @else {
          <div class="divide-y divide-nuit-100 dark:divide-nuit-800">
            @for (n of liste; track n.id) {
              <div class="flex items-center gap-4 py-2.5">
                <span class="etiquette bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent">{{ n.valeur }}</span>
                <span class="flex-1">{{ n.intitule }}</span>
                <span class="text-nuit-400 text-sm hidden sm:block">{{ n.matiere }}</span>
                <span class="text-nuit-400 text-sm">{{ dateCourteFr(n.dateNote) }}</span>
              </div>
            }
          </div>
        }
      </div>
    }
  `,
})
export class TableauDeBordPage {
  private readonly http = inject(HttpClient);
  readonly auth = inject(AuthService);

  /** Date du jour, format longue francophone, calculee une seule fois. */
  dateDuJour(): string {
    return new Intl.DateTimeFormat('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date());
  }

  readonly profil = signal<Profil | null>(null);
  readonly notes = signal<NoteLigne[] | null>(null);
  readonly nonLus = signal<number>(0);
  readonly chargement = signal(true);

  constructor() {
    this.http.get<Profil>(`${environment.apiUrl}/profil`).subscribe(p => {
      this.profil.set(p);
      this.chargement.set(false);
    });
    // Dernieres notes : portee selon le role (API filtre le perimetre)
    this.http.get<NoteLigne[]>(`${environment.apiUrl}/notes`).subscribe({
      next: liste => this.notes.set(liste.slice(0, 8)),
      error: () => this.notes.set([]),
    });
    if (this.auth.role() !== 'ELEVE') {
      this.http.get<number>(`${environment.apiUrl}/messages/non-lus`).subscribe({
        next: n => this.nonLus.set(n),
        error: () => { },
      });
    }
  }

  protected readonly moyenneFr = moyenneFr;
  protected readonly dateCourteFr = dateCourteFr;
}
