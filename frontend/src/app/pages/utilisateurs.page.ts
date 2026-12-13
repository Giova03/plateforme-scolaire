import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ToastService } from '../core/toast.service';
import { environment } from '../../environments/environment';
import { LIBELLES_ROLES, motDePasseValide } from '../core/format';

interface Utilisateur {
  id: number; email: string; nom: string; prenom: string; role: string; actif: boolean;
  creeLe: string; dernierAcces: string | null;
}
interface Page<T> { contenu: T[]; page: number; taille: number; total: number; totalPages: number; }

/** Gestion des comptes (ADMIN) : liste, creation, activation, suppression. */
@Component({
  selector: 'app-utilisateurs',
  standalone: true,
  template: `
    <div class="flex flex-wrap items-center gap-3 mb-5">
      <h1 class="text-2xl flex-1">Utilisateurs</h1>
      <input class="champ !w-64" placeholder="Rechercher…" [value]="q()" (input)="q.set($any($event.target).value); recharger()" />
      <select class="champ !w-52" [value]="role()" (change)="role.set($any($event.target).value); recharger()">
        <option value="">Tous les rôles</option>
        <option value="ADMIN">Administration</option>
        <option value="PROFESSEUR">Professeur</option>
        <option value="PARENT">Parent</option>
        <option value="ELEVE">Élève</option>
      </select>
      <button class="bouton-primaire" (click)="formulaire.set(true)">Nouveau compte</button>
    </div>

    @if (formulaire(); as f) {
      <div class="fixed inset-0 z-40 grid place-items-center bg-nuit-950/60 px-4" (click)="formulaire.set(null)">
        <form class="carte p-6 w-full max-w-md" (click)="$event.stopPropagation()" (submit)="creer($event)">
          <h2 class="text-lg mb-4">Nouveau compte utilisateur</h2>
          <label class="block mb-3"><span class="mb-1 block text-nuit-400">Prénom</span>
            <input class="champ" name="prenom" required /></label>
          <label class="block mb-3"><span class="mb-1 block text-nuit-400">Nom</span>
            <input class="champ" name="nom" required /></label>
          <label class="block mb-3"><span class="mb-1 block text-nuit-400">E-mail</span>
            <input class="champ" name="email" type="email" required /></label>
          <label class="block mb-3"><span class="mb-1 block text-nuit-400">Rôle</span>
            <select class="champ" name="role">
              <option value="ADMIN">Administration</option>
              <option value="PROFESSEUR">Professeur</option>
              <option value="PARENT">Parent</option>
              <option value="ELEVE">Élève</option>
            </select></label>
          <label class="block mb-5"><span class="mb-1 block text-nuit-400">Mot de passe initial</span>
            <input class="champ" name="motDePasse" type="password" required
                   placeholder="10 caracteres min., une lettre et un chiffre" /></label>
          <div class="flex justify-end gap-2">
            <button type="button" class="bouton-secondaire" (click)="formulaire.set(null)">Annuler</button>
            <button type="submit" class="bouton-primaire">Créer le compte</button>
          </div>
        </form>
      </div>
    }

    <div class="carte overflow-x-auto">
      <table class="w-full text-sm min-w-[720px]">
        <thead class="text-left text-nuit-400 border-b border-nuit-100 dark:border-nuit-800">
          <tr><th class="px-4 py-3">Utilisateur</th><th class="px-4 py-3">Rôle</th><th class="px-4 py-3">Statut</th><th class="px-4 py-3">Actions</th></tr>
        </thead>
        <tbody class="divide-y divide-nuit-100 dark:divide-nuit-800">
          @for (u of liste(); track u.id) {
            <tr>
              <td class="px-4 py-3">
                <p class="font-medium">{{ u.prenom }} {{ u.nom }}</p>
                <p class="text-nuit-400">{{ u.email }}</p>
              </td>
              <td class="px-4 py-3">{{ libelleRole(u.role) }}</td>
              <td class="px-4 py-3">
                <span class="etiquette" [class.bg-emerald-100]="u.actif" [class.text-emerald-700]="u.actif"
                      [class.bg-nuit-100]="!u.actif" [class.text-nuit-500]="!u.actif">
                  {{ u.actif ? 'Actif' : 'Désactivé' }}
                </span>
              </td>
              <td class="px-4 py-3">
                <button class="bouton-secondaire !px-2.5 !py-1 mr-2" (click)="basculer(u)">{{ u.actif ? 'Désactiver' : 'Activer' }}</button>
                <button class="bouton-secondaire !px-2.5 !py-1 !text-rose-600" (click)="supprimer(u)">Supprimer</button>
              </td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `,
})
export class UtilisateursPage {
  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);

  readonly liste = signal<Utilisateur[]>([]);
  readonly q = signal('');
  readonly role = signal('');
  readonly formulaire = signal<boolean | null>(false);

  constructor() { this.recharger(); }

  recharger(): void {
    const params: Record<string, string> = { q: this.q(), taille: '20' };
    if (this.role()) { params['role'] = this.role(); }
    this.http.get<Page<Utilisateur>>(`${environment.apiUrl}/utilisateurs`, { params })
      .subscribe(p => this.liste.set(p.contenu));
  }

  creer(evenement: Event): void {
    evenement.preventDefault();
    const f = (evenement.target as HTMLFormElement).elements as any;
    const motDePasse = f['motDePasse'].value as string;
    if (!motDePasseValide(motDePasse)) {
      this.toasts.erreur('Le mot de passe doit contenir au moins 10 caracteres, dont une lettre et un chiffre.');
      return;
    }
    this.http.post<Utilisateur>(`${environment.apiUrl}/utilisateurs`, {
      email: f['email'].value, motDePasse, nom: f['nom'].value,
      prenom: f['prenom'].value, role: f['role'].value,
    }).subscribe({
      next: () => { this.formulaire.set(false); this.toasts.succes('Compte créé.'); this.recharger(); },
      error: err => this.toasts.erreur(err?.error?.detail ?? 'Creation impossible.'),
    });
  }

  basculer(u: Utilisateur): void {
    this.http.put<Utilisateur>(`${environment.apiUrl}/utilisateurs/${u.id}`, {
      email: u.email, nom: u.nom, prenom: u.prenom, role: u.role, actif: !u.actif,
    }).subscribe({
      next: () => this.recharger(),
      error: () => this.toasts.erreur('Modification impossible.'),
    });
  }

  supprimer(u: Utilisateur): void {
    this.http.delete(`${environment.apiUrl}/utilisateurs/${u.id}`).subscribe({
      next: () => { this.toasts.succes('Compte supprimé.'); this.recharger(); },
      error: err => this.toasts.erreur(err?.error?.detail ?? 'Suppression impossible.'),
    });
  }

  protected readonly libelleRole = (r: string) => LIBELLES_ROLES[r] ?? r;
}
