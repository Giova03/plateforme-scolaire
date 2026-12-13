import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { IllustrationComponent } from '../core/illustrations';

interface ClasseVue {
  id: number; libelle: string; niveau: string; anneeScolaire: string;
  professeurPrincipal: { id: number; nom: string; prenom: string } | null;
  effectif: number;
}

interface ClasseDetail extends ClasseVue {
  eleves: { id: number; nom: string; prenom: string }[];
}

/** Classes : grille de cartes et detail a la selection. */
@Component({
  selector: 'app-classes',
  standalone: true,
  imports: [IllustrationComponent],
  template: `
    <h1 class="text-2xl mb-1">Classes</h1>
    <p class="text-nuit-400 mb-6">Année scolaire 2025-2026.</p>
    <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 mb-8">
      @for (c of classes(); track c.id) {
        <button class="carte p-5 text-left hover:shadow-surélévation transition duration-rapide"
                (click)="ouvrir(c.id)" [class.ring-2]="selection() === c.id" [class.ring-primaire]="selection() === c.id">
          <div class="flex items-center justify-between mb-3">
            <h2 class="text-lg">{{ c.libelle }}</h2>
            <span class="etiquette bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent">{{ c.effectif }} élèves</span>
          </div>
          <p class="text-nuit-400 text-sm">Professeur principal : {{ c.professeurPrincipal?.prenom ?? '—' }} {{ c.professeurPrincipal?.nom ?? '' }}</p>
        </button>
      }
    </div>
    @if (detail(); as d) {
      <div class="carte p-5">
        <h2 class="text-lg mb-4">Élèves de {{ d.libelle }}</h2>
        <div class="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
          @for (e of d.eleves; track e.id) {
            <div class="rounded-champ border border-nuit-100 dark:border-nuit-800 px-3 py-2 text-sm">
              {{ e.prenom }} {{ e.nom }}
            </div>
          }
        </div>
        @if (d.eleves.length === 0) {
          <div class="py-6 text-center">
            <app-illustration nom="aucune-donnee" class="mx-auto w-40" />
            <p class="mt-2 text-nuit-400">Aucun élève visible dans cette classe pour votre périmètre.</p>
          </div>
        }
      </div>
    }
  `,
})
export class ClassesPage {
  private readonly http = inject(HttpClient);

  readonly classes = signal<ClasseVue[]>([]);
  readonly detail = signal<ClasseDetail | null>(null);
  readonly selection = signal<number | null>(null);

  constructor() {
    this.recharger();
  }

  recharger(): void {
    this.http.get<ClasseVue[]>(`${environment.apiUrl}/classes`).subscribe(c => this.classes.set(c));
  }

  ouvrir(id: number): void {
    this.selection.set(id);
    this.http.get<ClasseDetail>(`${environment.apiUrl}/classes/${id}`).subscribe({
      next: d => this.detail.set(d),
      error: () => this.detail.set(null),
    });
  }
}
