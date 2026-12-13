import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ToastService } from '../core/toast.service';
import { AuthService } from '../core/auth.service';
import { environment } from '../../environments/environment';
import { LIBELLES_ROLES, motDePasseValide } from '../core/format';

/** Profil : informations du compte et changement de mot de passe. */
@Component({
  selector: 'app-profil',
  standalone: true,
  template: `
    <h1 class="text-2xl mb-1">Mon profil</h1>
    <p class="text-nuit-400 mb-6">Informations du compte et sécurité.</p>

    @if (profil(); as p) {
      <div class="carte p-6 mb-6 max-w-xl">
        <div class="flex items-center gap-4 mb-4">
          <div class="grid h-12 w-12 place-items-center rounded-carte bg-primaire text-lg font-semibold text-white">
            {{ p.prenom?.[0] }}{{ p.nom?.[0] }}
          </div>
          <div>
            <p class="font-semibold text-lg">{{ p.prenom }} {{ p.nom }}</p>
            <p class="text-nuit-400">{{ p.email }}</p>
          </div>
          <span class="etiquette bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent ml-auto">{{ libelleRole(p.role) }}</span>
        </div>
      </div>
    }

    <div class="carte p-6 max-w-xl">
      <h2 class="text-lg mb-4">Changer de mot de passe</h2>
      <form (submit)="changerMotDePasse($event)">
        <label class="block mb-3"><span class="mb-1 block text-nuit-400 text-sm">Mot de passe actuel</span>
          <input class="champ" name="ancien" type="password" required /></label>
        <label class="block mb-3"><span class="mb-1 block text-nuit-400 text-sm">Nouveau mot de passe</span>
          <input class="champ" name="nouveau" type="password" required
                 placeholder="10 caracteres min., une lettre et un chiffre" /></label>
        <label class="block mb-5"><span class="mb-1 block text-nuit-400 text-sm">Confirmation</span>
          <input class="champ" name="confirmation" type="password" required /></label>
        <button class="bouton-primaire" type="submit">Mettre à jour</button>
      </form>
    </div>
  `,
})
export class ProfilPage {
  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);
  private readonly auth = inject(AuthService);

  readonly profil = signal<any>(null);

  constructor() {
    this.http.get<any>(`${environment.apiUrl}/profil`).subscribe(p => this.profil.set(p));
  }

  changerMotDePasse(evenement: Event): void {
    evenement.preventDefault();
    const f = (evenement.target as HTMLFormElement).elements as any;
    const nouveau = f['nouveau'].value as string;
    if (!motDePasseValide(nouveau)) {
      this.toasts.erreur('Le nouveau mot de passe doit contenir au moins 10 caracteres, dont une lettre et un chiffre.');
      return;
    }
    if (nouveau !== f['confirmation'].value) {
      this.toasts.erreur('La confirmation ne correspond pas au nouveau mot de passe.');
      return;
    }
    this.http.put(`${environment.apiUrl}/profil/mot-de-passe`, {
      ancienMotDePasse: f['ancien'].value, nouveauMotDePasse: nouveau,
    }).subscribe({
      next: () => {
        this.toasts.succes('Mot de passe mis à jour. Reconnectez-vous.');
        this.auth.deconnexion();
      },
      error: err => this.toasts.erreur(err?.error?.detail ?? 'Modification impossible.'),
    });
  }

  protected readonly libelleRole = (r: string) => LIBELLES_ROLES[r] ?? r;
}
