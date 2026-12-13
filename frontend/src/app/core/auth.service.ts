import { HttpClient } from '@angular/common/http';
import { Injectable, signal, computed } from '@angular/core';
import { Router } from '@angular/router';
import { environment } from '../../environments/environment';

/** Session utilisateur : connexion, rafraichissement, deconnexion. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly utilisateur = signal<Utilisateur | null>(null);
  readonly estConnecte = computed(() => this.utilisateur() !== null);
  readonly role = computed(() => this.utilisateur()?.role ?? '');

  constructor(private http: HttpClient, private router: Router) {
    this.restaurer();
  }

  connexion(email: string, motDePasse: string): Promise<Utilisateur> {
    return new Promise((resoudre, rejeter) => {
      this.http.post<Session>(`${environment.apiUrl}/auth/connexion`, { email, motDePasse })
        .subscribe({
          next: reponse => {
            this.memoriser(reponse);
            resoudre(reponse.utilisateur);
          },
          error: err => rejeter(err),
        });
    });
  }

  deconnexion(): void {
    const jeton = localStorage.getItem('refresh_token');
    if (jeton) {
      this.http.post(`${environment.apiUrl}/auth/deconnexion`, { refreshToken: jeton })
        .subscribe({ next: () => { }, error: () => { } });
    }
    this.purger();
    this.router.navigate(['/connexion']);
  }

  memoriser(reponse: Session): void {
    localStorage.setItem('access_token', reponse.accessToken);
    localStorage.setItem('refresh_token', reponse.refreshToken);
    localStorage.setItem('utilisateur', JSON.stringify(reponse.utilisateur));
    this.utilisateur.set(reponse.utilisateur);
  }

  /** Recupere la session memorisee au demarrage. */
  private restaurer(): void {
    const brut = localStorage.getItem('utilisateur');
    const jeton = localStorage.getItem('access_token');
    if (brut && jeton) {
      try {
        this.utilisateur.set(JSON.parse(brut));
      } catch {
        this.purger();
      }
    }
  }

  private purger(): void {
    localStorage.removeItem('access_token');
    localStorage.removeItem('refresh_token');
    localStorage.removeItem('utilisateur');
    this.utilisateur.set(null);
  }
}

export interface Utilisateur {
  id: number;
  email: string;
  nom: string;
  prenom: string;
  role: 'ADMIN' | 'PROFESSEUR' | 'PARENT' | 'ELEVE';
}

interface Session {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  utilisateur: Utilisateur;
}
