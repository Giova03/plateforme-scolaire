import { ChangeDetectionStrategy, Component, HostListener, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { environment } from '../../environments/environment';
import { IconeComponent } from '../core/icones';
import { grouperResultats, navigationPour, requeteCherchable } from '../core/recherche';
import type { ResultatGroupe, ResultatRecherche } from '../core/recherche';

/**
 * Recherche globale CTRL+K : palette flottante style Linear, resultats scelles au perimetre
 * retourne par /api/recherche, navigation clavier (fleches, Entree, Echap).
 */
@Component({
  selector: 'app-recherche-rapide',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [IconeComponent],
  template: `
    @if (ouverte()) {
      <div class="fixed inset-0 z-50 flex items-start justify-center px-4 pt-[12vh] bg-nuit-950/50 backdrop-blur-sm"
           (click)="fermer()">
        <div class="w-full max-w-xl" (click)="$event.stopPropagation()">
          <div class="carte !p-0 overflow-hidden shadow-surélévation">
            <div class="flex items-center gap-3 px-4 h-13 border-b border-nuit-100 dark:border-nuit-800">
              <app-icone nom="recherche" taille="h-4 w-4" class="text-nuit-300" />
              <input #champ class="flex-1 bg-transparent outline-none py-3 text-sm text-nuit-800 dark:text-nuit-100"
                     placeholder="Rechercher un élève, une classe, une note, un paiement…"
                     [value]="q()" (input)="saisir($any($event.target).value)" [attr.aria-label]="'Recherche globale'" />
              <kbd class="text-[10px] px-1.5 py-0.5 rounded border border-nuit-200 dark:border-nuit-700 text-nuit-400">Échap</kbd>
            </div>
            <div class="max-h-80 overflow-y-auto">
              @if (chargement()) {
                @for (i of [1, 2, 3]; track i) {
                  <div class="px-4 py-3 animate-pulse">
                    <div class="h-3 rounded-full bg-nuit-100 dark:bg-nuit-800 w-1/3 mb-2"></div>
                    <div class="h-3 rounded-full bg-nuit-50 dark:bg-nuit-800/60 w-2/3"></div>
                  </div>
                }
              }
              @if (!chargement() && groupes().length === 0 && requeteCherchable(q())) {
                <p class="px-4 py-8 text-center text-sm text-nuit-400">Aucun résultat dans votre périmètre.</p>
              }
              @if (!chargement() && !requeteCherchable(q())) {
                <p class="px-4 py-8 text-center text-xs text-nuit-300 dark:text-nuit-500">
                  Saisissez au moins 2 caractères. Résultats limités à votre rôle.
                </p>
              }
              @for (g of groupes(); track g.type) {
                <div class="border-t border-nuit-100 dark:border-nuit-800/60">
                  <p class="px-4 pt-3 pb-1 text-[11px] font-semibold uppercase tracking-wide text-nuit-400">{{ g.libelle }}</p>
                  @for (r of g.resultats; track r.type + '-' + r.id) {
                    <button class="w-full text-left px-4 py-2.5 flex items-center gap-3 text-sm transition duration-rapide"
                            [class.actif-resultat]="estActif(r)"
                            (click)="allerVers(r)" (mouseenter)="activer(r)">
                      <span class="etiquette bg-nuit-100 dark:bg-nuit-800 text-nuit-500 dark:text-nuit-300">{{ g.libelle.slice(0, -1) }}</span>
                      <span class="flex-1 min-w-0">
                        <span class="block truncate text-nuit-800 dark:text-nuit-100 font-medium">{{ r.titre }}</span>
                        @if (r.sousTitre) { <span class="block truncate text-xs text-nuit-400">{{ r.sousTitre }}</span> }
                      </span>
                    </button>
                  }
                </div>
              }
            </div>
            <div class="border-t border-nuit-100 dark:border-nuit-800 px-4 py-2 flex items-center gap-4 text-[11px] text-nuit-400">
              <span><kbd class="kbd">↑↓</kbd> naviguer</span>
              <span><kbd class="kbd">Entrée</kbd> ouvrir</span>
              <span class="flex-1"></span>
              <span>Scolaria</span>
            </div>
          </div>
        </div>
      </div>
    }
  `,
  styles: [`
    .h-13 { height: 3.25rem; }
    .kbd { border: 1px solid rgb(203 213 225 / 0.6); border-radius: 4px; padding: 0 4px; font-family: inherit; }
    :host-context(.dark) .kbd { border-color: rgb(71 85 105 / 0.7); }
    .actif-resultat { background-color: #EEF2FF; }
    :host-context(.dark) .actif-resultat { background-color: rgba(79, 70, 229, 0.25); }
  `],
})
export class RechercheRapideComponent {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  readonly ouverte = signal(false);
  readonly q = signal('');
  readonly chargement = signal(false);
  readonly groupes = signal<ResultatGroupe[]>([]);
  readonly actif = signal<ResultatRecherche | null>(null);

  private timer: ReturnType<typeof setTimeout> | null = null;
  private derniers: ResultatRecherche[] = [];

  /** Raccourci global CTRL+K (ou CMD+K) et Echap, actifs sur toute l'application. */
  @HostListener('document:keydown', ['$event'])
  surTouche(event: KeyboardEvent): void {
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
      event.preventDefault();
      this.ouvrir();
    } else if (event.key === 'Escape' && this.ouverte()) {
      this.fermer();
    } else if (this.ouverte() && (event.key === 'ArrowDown' || event.key === 'ArrowUp')) {
      event.preventDefault();
      this.deplacer(event.key === 'ArrowDown' ? 1 : -1);
    } else if (this.ouverte() && event.key === 'Enter' && this.actif()) {
      event.preventDefault();
      this.allerVers(this.actif() as ResultatRecherche);
    }
  }

  ouvrir(): void {
    this.ouverte.set(true);
    this.q.set('');
    this.groupes.set([]);
    this.actif.set(null);
    setTimeout(() => document.querySelector<HTMLInputElement>('[aria-label="Recherche globale"]')?.focus(), 30);
  }

  fermer(): void {
    this.ouverte.set(false);
    if (this.timer) { clearTimeout(this.timer); this.timer = null; }
  }

  saisir(valeur: string): void {
    this.q.set(valeur);
    if (this.timer) { clearTimeout(this.timer); this.timer = null; }
    if (!requeteCherchable(valeur)) {
      this.groupes.set([]);
      this.actif.set(null);
      return;
    }
    this.chargement.set(true);
    this.timer = setTimeout(() => this.chercher(valeur.trim()), 250);
  }

  protected requeteCherchable = requeteCherchable;

  estActif(r: ResultatRecherche): boolean {
    const a = this.actif();
    return a != null && a.type === r.type && a.id === r.id;
  }

  activer(r: ResultatRecherche): void {
    this.actif.set(r);
  }

  private deplacer(delta: number): void {
    const plat = this.derniers;
    if (plat.length === 0) { return; }
    let index = plat.findIndex(r => this.estActif(r));
    index = index === -1 ? 0 : Math.min(plat.length - 1, Math.max(0, index + delta));
    this.actif.set(plat[index]);
  }

  allerVers(r: ResultatRecherche): void {
    this.fermer();
    void this.router.navigate([navigationPour(r)]);
  }

  private chercher(q: string): void {
    this.http.get<ResultatRecherche[]>(`${environment.apiUrl}/recherche`, { params: { q } }).subscribe({
      next: resultats => {
        if (q !== this.q().trim()) { return; }
        this.derniers = resultats;
        this.groupes.set(grouperResultats(resultats));
        this.actif.set(resultats[0] ?? null);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }
}
