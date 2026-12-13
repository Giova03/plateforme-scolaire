import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { AuthService } from '../core/auth.service';
import { environment } from '../../environments/environment';

/** Page de connexion : email + mot de passe, erreurs en francais. */
@Component({
  selector: 'app-connexion',
  standalone: true,
  template: `
    <div class="min-h-screen grid lg:grid-cols-2">
      <div class="hidden lg:flex flex-col justify-center bg-gradient-to-br from-nuit-900 to-nuit-950 px-16 text-nuit-100">
        <div class="max-w-md">
          <div class="mb-8 inline-flex items-center gap-3">
            <div class="grid h-11 w-11 place-items-center rounded-carte bg-primaire text-lg font-bold text-white">S</div>
            <span class="text-xl font-semibold tracking-tight">Scolaria</span>
          </div>
          <h1 class="text-3xl leading-snug">La plateforme de votre établissement, en toute sécurité.</h1>
          <p class="mt-4 text-nuit-300">
            Notes, bulletins, emplois du temps et messagerie famille — au même endroit,
            avec des accès contrôlés pour chaque rôle.
          </p>
        </div>
      </div>
      <div class="flex items-center justify-center px-6">
        <form class="w-full max-w-sm" (submit)="seConnecter($event)">
          <div class="mb-10 lg:hidden inline-flex items-center gap-3">
            <div class="grid h-10 w-10 place-items-center rounded-carte bg-primaire font-bold text-white">S</div>
            <span class="text-lg font-semibold">Scolaria</span>
          </div>
          <h2 class="text-xl mb-1">Connexion</h2>
          <p class="text-nuit-400 mb-8">Accédez à votre espace personnel.</p>
          <label class="block mb-4">
            <span class="mb-1.5 block text-nuit-600 dark:text-nuit-300">Adresse e-mail</span>
            <input class="champ" type="email" [value]="email()" (input)="email.set($any($event.target).value)"
                   placeholder="prenom.nom@scolaria.fr" autocomplete="username" required />
          </label>
          <label class="block mb-6">
            <span class="mb-1.5 block text-nuit-600 dark:text-nuit-300">Mot de passe</span>
            <input class="champ" type="password" [value]="motDePasse()" (input)="motDePasse.set($any($event.target).value)"
                   placeholder="Votre mot de passe" autocomplete="current-password" required />
          </label>
          @if (erreur()) {
            <div class="mb-4 rounded-champ border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700 dark:border-rose-900 dark:bg-rose-950/40 dark:text-rose-300">
              {{ erreur() }}
            </div>
          }
          <button class="bouton-primaire w-full" type="submit" [disabled]="enCours()">
            @if (enCours()) { Connexion en cours… } @else { Se connecter }
          </button>
        </form>
      </div>
    </div>
  `,
})
export class ConnexionPage {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);

  readonly email = signal('');
  readonly motDePasse = signal('');
  readonly erreur = signal('');
  readonly enCours = signal(false);

  async seConnecter( evenement: Event): Promise<void> {
    evenement.preventDefault();
    this.erreur.set('');
    this.enCours.set(true);
    try {
      const utilisateur = await this.auth.connexion(this.email().trim(), this.motDePasse());
      this.router.navigate(['/tableau-de-bord']);
    } catch (err: any) {
      const statut = err?.status;
      if (statut === 429) {
        this.erreur.set('Trop de tentatives de connexion. Réessayez plus tard.');
      } else if (statut === 0) {
        this.erreur.set('Serveur injoignable. Vérifiez que le backend est démarré.');
      } else {
        this.erreur.set('Identifiants invalides.');
      }
    } finally {
      this.enCours.set(false);
    }
  }
}
