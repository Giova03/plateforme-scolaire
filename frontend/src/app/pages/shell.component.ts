import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { IconeComponent, NomIcone } from '../core/icones';
import { LIBELLES_ROLES } from '../core/format';
import { RechercheRapideComponent } from './recherche-rapide.component';

/** Shell authentifié : barre latérale par rôle, topbar, mode sombre. */
@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, IconeComponent, RechercheRapideComponent],
  template: `
    <div class="min-h-screen flex">
      <!-- Barre laterale -->
      <aside class="fixed inset-y-0 left-0 z-40 w-64 -translate-x-full lg:translate-x-0 transition-transform duration-rapide bg-white border-r border-nuit-100 dark:bg-nuit-900 dark:border-nuit-800 flex flex-col"
             [class.translate-x-0]="menuOuvert()">
        <div class="flex items-center gap-3 px-5 h-16 border-b border-nuit-100 dark:border-nuit-800">
          <div class="grid h-9 w-9 place-items-center rounded-carte bg-gradient-to-br from-primaire to-primaire-hover font-bold text-white shadow-carte">S</div>
          <span class="font-semibold tracking-tight text-nuit-800 dark:text-nuit-100">Scolaria</span>
        </div>
        <nav class="flex-1 p-3 space-y-1 overflow-y-auto">
          @for (item of items(); track item.lien) {
            <a [routerLink]="item.lien" routerLinkActive="actif"
               class="nav-item flex items-center gap-3 px-3 py-2 rounded-champ text-nuit-600 dark:text-nuit-300 hover:bg-nuit-50 dark:hover:bg-nuit-800 transition duration-rapide"
               [class.text-nuit-800]="true">
              <app-icone [nom]="item.icone" taille="h-[18px] w-[18px]" />
              {{ item.libelle }}
            </a>
          }
        </nav>
        <div class="p-3 text-xs text-nuit-400 border-t border-nuit-100 dark:border-nuit-800">
          Scolaria v1.2.0 — Etablissement scolaire
        </div>
      </aside>
      @if (menuOuvert()) {
        <div class="fixed inset-0 z-30 bg-nuit-950/50 lg:hidden" (click)="menuOuvert.set(false)"></div>
      }

      <!-- Contenu -->
      <div class="flex-1 lg:ml-64 flex flex-col min-h-screen">
        <header class="sticky top-0 z-20 h-16 bg-white/90 dark:bg-nuit-900/90 backdrop-blur border-b border-nuit-100 dark:border-nuit-800 flex items-center gap-4 px-4 sm:px-6">
          <button class="bouton-secondaire !px-2.5 lg:hidden" (click)="menuOuvert.set(true)" aria-label="Ouvrir le menu">
            <span class="block h-0.5 w-5 bg-current shadow-[0_6px_0_currentColor,0_-6px_0_currentColor]"></span>
          </button>
          <div class="flex-1"></div>
          <button class="bouton-secondaire !px-2.5" (click)="palette.ouvrir()" aria-label="Recherche globale (Ctrl+K)"
                  title="Recherche globale (Ctrl+K)">
            <app-icone nom="recherche" taille="h-4 w-4" />
            <span class="hidden md:inline text-xs text-nuit-400">Ctrl+K</span>
          </button>
          <button class="bouton-secondaire !px-2.5" (click)="basculerSombre()" aria-label="Basculer le mode sombre">
            <app-icone [nom]="sombre() ? 'clair' : 'sombre'" taille="h-4 w-4" />
            {{ sombre() ? 'Clair' : 'Sombre' }}
          </button>
          <div class="hidden sm:flex items-center gap-2">
            <span class="text-nuit-700 dark:text-nuit-100">{{ auth.utilisateur()?.prenom }} {{ auth.utilisateur()?.nom }}</span>
            <span class="etiquette bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent">
              {{ libelleRole() }}
            </span>
          </div>
          <button class="bouton-secondaire" (click)="auth.deconnexion()">Déconnexion</button>
        </header>
        <main class="flex-1 px-4 sm:px-6 py-6 max-w-7xl w-full mx-auto">
          <router-outlet />
        </main>
      </div>
    </div>
    <app-recherche-rapide #palette />
  `,
  styles: [`
    .nav-item.actif { background-color: var(--indigo-doux, #EEF2FF); color: #4338CA; font-weight: 500; box-shadow: inset 3px 0 0 #4F46E5; }
    :host-context(.dark) .nav-item.actif { background-color: rgba(79, 70, 229, 0.18); color: #A5B4FC; box-shadow: inset 3px 0 0 #818CF8; }
  `],
})
export class ShellComponent {
  readonly auth = inject(AuthService);
  readonly menuOuvert = signal(false);
  readonly sombre = signal(false);

  constructor() {
    this.sombre.set(localStorage.getItem('theme') === 'sombre');
    this.appliquerTheme();
  }

  items(): { lien: string; libelle: string; icone: NomIcone }[] {
    const r = this.auth.role();
    const base = [{ lien: '/tableau-de-bord', libelle: 'Tableau de bord', icone: 'tableau' as NomIcone }];
    const suite = [
      { lien: '/eleves', libelle: 'Élèves', icone: 'eleves' as NomIcone },
      { lien: '/classes', libelle: 'Classes', icone: 'classes' as NomIcone },
    ];
    const fin = [
      { lien: '/bulletin', libelle: 'Bulletin', icone: 'bulletin' as NomIcone },
      { lien: '/emploi-du-temps', libelle: 'Emploi du temps', icone: 'emploi' as NomIcone },
      { lien: '/profil', libelle: 'Profil', icone: 'profil' as NomIcone },
    ];
    if (r === 'ADMIN') {
      return [...base, ...suite, { lien: '/notes', libelle: 'Notes', icone: 'notes' as NomIcone }, { lien: '/messagerie', libelle: 'Messagerie', icone: 'messagerie' as NomIcone },
        { lien: '/utilisateurs', libelle: 'Utilisateurs', icone: 'utilisateurs' as NomIcone }, ...fin];
    }
    if (r === 'PROFESSEUR') {
      return [...base, ...suite, { lien: '/notes', libelle: 'Notes', icone: 'notes' as NomIcone }, { lien: '/messagerie', libelle: 'Messagerie', icone: 'messagerie' as NomIcone }, ...fin];
    }
    if (r === 'PARENT') {
      return [...base, ...suite, { lien: '/messagerie', libelle: 'Messagerie', icone: 'messagerie' as NomIcone }, ...fin];
    }
    return [...base, ...suite, ...fin];
  }

  libelleRole(): string {
    return LIBELLES_ROLES[this.auth.role()] ?? this.auth.role();
  }

  basculerSombre(): void {
    this.sombre.update(v => !v);
    localStorage.setItem('theme', this.sombre() ? 'sombre' : 'clair');
    this.appliquerTheme();
  }

  private appliquerTheme(): void {
    document.documentElement.classList.toggle('dark', this.sombre());
  }
}
