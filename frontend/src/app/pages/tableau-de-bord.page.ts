import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AuthService } from '../core/auth.service';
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
  template: `
    <h1 class="text-2xl mb-1">Bonjour {{ auth.utilisateur()?.prenom }}</h1>
    <p class="text-nuit-400 mb-6">Voici votre synthèse du jour.</p>

    @if (chargement()) {
      <div class="grid gap-4 sm:grid-cols-3 mb-6">
        <div class="squelette h-28"></div><div class="squelette h-28"></div><div class="squelette h-28"></div>
      </div>
    }

    @if (profil(); as p) {
      @switch (p.role) {
        @case ('ADMIN') {
          <div class="grid gap-4 sm:grid-cols-3 mb-6">
            <div class="carte p-5"><p class="text-nuit-400 text-sm">Élèves inscrits</p><p class="text-3xl font-semibold mt-2">222</p></div>
            <div class="carte p-5"><p class="text-nuit-400 text-sm">Classes</p><p class="text-3xl font-semibold mt-2">9</p></div>
            <div class="carte p-5"><p class="text-nuit-400 text-sm">Messages non lus</p><p class="text-3xl font-semibold mt-2">{{ nonLus() }}</p></div>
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
            <div class="carte p-5"><p class="text-nuit-400 text-sm">Ma classe</p><p class="text-3xl font-semibold mt-2">{{ p.classe?.libelle }}</p></div>
            <div class="carte p-5"><p class="text-nuit-400 text-sm">Messages non lus</p><p class="text-3xl font-semibold mt-2">—</p></div>
          </div>
        }
      }
    }

    @if (notes(); as liste) {
      <div class="carte p-5">
        <h2 class="mb-4">Dernières notes saisies (2e trimestre)</h2>
        @if (liste.length === 0) {
          <p class="text-nuit-400">Aucune note pour le moment.</p>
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
