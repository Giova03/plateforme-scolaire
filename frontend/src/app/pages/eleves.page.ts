import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { AuthService } from '../core/auth.service';
import { dateCourteFr } from '../core/format';
import { IconeComponent } from '../core/icones';
import { IllustrationComponent } from '../core/illustrations';

interface Eleve {
  id: number; prenom: string; nom: string; dateNaissance: string | null; sexe: string | null;
  classe: { id: number; libelle: string } | null;
}

interface Page<T> { contenu: T[]; page: number; taille: number; total: number; totalPages: number; }

interface Classe { id: number; libelle: string; }

/** Liste paginee d'eleves avec recherche et filtre par classe (portee geree par l'API). */
@Component({
  selector: 'app-eleves',
  standalone: true,
  imports: [IconeComponent, IllustrationComponent],
  template: `
    <div class="flex flex-wrap items-center gap-3 mb-5">
      <h1 class="text-2xl flex-1">Élèves</h1>
      <div class="relative">
        <app-icone nom="recherche" taille="h-4 w-4" class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-nuit-300" />
        <input class="champ !w-64 pl-9" placeholder="Rechercher un élève…" [value]="q()"
               (input)="q.set($any($event.target).value); recharger()" />
      </div>
      <select class="champ !w-44" [value]="classeId()" (change)="classeId.set($any($event.target).value || ''); recharger()">
        <option value="">Toutes les classes</option>
        @for (c of classes(); track c.id) { <option [value]="c.id">{{ c.libelle }}</option> }
      </select>
    </div>
    <div class="carte overflow-hidden">
      <table class="w-full text-sm">
        <thead class="text-left text-nuit-400 border-b border-nuit-100 dark:border-nuit-800">
          <tr><th class="px-4 py-3">Élève</th><th class="px-4 py-3">Classe</th><th class="px-4 py-3">Naissance</th><th class="px-4 py-3">Sexe</th></tr>
        </thead>
        <tbody class="divide-y divide-nuit-100 dark:divide-nuit-800">
          @for (e of liste(); track e.id) {
            <tr class="hover:bg-nuit-50 dark:hover:bg-nuit-800/60 transition duration-rapide">
              <td class="px-4 py-3 font-medium">{{ e.prenom }} {{ e.nom }}</td>
              <td class="px-4 py-3">{{ e.classe?.libelle ?? '—' }}</td>
              <td class="px-4 py-3">{{ dateCourteFr(e.dateNaissance) }}</td>
              <td class="px-4 py-3">{{ e.sexe === 'F' ? 'Fille' : e.sexe === 'M' ? 'Garçon' : '—' }}</td>
            </tr>
          }
          @if (liste().length === 0 && !chargement()) {
            <tr><td colspan="4" class="px-4 py-10 text-center">
              <app-illustration nom="aucun-eleve" class="mx-auto w-40" />
              <p class="mt-2 text-nuit-400">Aucun élève ne correspond à votre périmètre.</p>
              <p class="mt-1 text-xs text-nuit-300 dark:text-nuit-500">Ajustez la recherche ou le filtre de classe.</p>
            </td></tr>
          }
        </tbody>
      </table>
    </div>
    <div class="flex items-center justify-between mt-4 text-sm text-nuit-400">
      <span>{{ total() }} élève(s)</span>
      <div class="flex gap-2">
        <button class="bouton-secondaire !px-3 !py-1" [disabled]="page() === 0" (click)="page.set(page() - 1); recharger()">Précédent</button>
        <button class="bouton-secondaire !px-3 !py-1" [disabled]="page() + 1 >= totalPages()" (click)="page.set(page() + 1); recharger()">Suivant</button>
      </div>
    </div>
  `,
})
export class ElevesPage {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  readonly liste = signal<Eleve[]>([]);
  readonly classes = signal<Classe[]>([]);
  readonly q = signal('');
  readonly classeId = signal('');
  readonly page = signal(0);
  readonly total = signal(0);
  readonly totalPages = signal(1);
  readonly chargement = signal(false);

  constructor() {
    this.http.get<Classe[]>(`${environment.apiUrl}/classes`).subscribe(c => this.classes.set(c));
    this.recharger();
  }

  recharger(): void {
    const params: Record<string, string> = {
      page: String(this.page()),
      taille: '15',
      q: this.q(),
    };
    if (this.classeId()) { params['classeId'] = this.classeId(); }
    this.chargement.set(true);
    this.http.get<Page<Eleve>>(`${environment.apiUrl}/eleves`, { params }).subscribe({
      next: p => {
        this.liste.set(p.contenu);
        this.total.set(p.total);
        this.totalPages.set(p.totalPages);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }

  protected readonly dateCourteFr = dateCourteFr;
}
