import { HttpErrorResponse, HttpEvent, HttpHandlerFn, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { Observable, from, throwError } from 'rxjs';
import { catchError, switchMap } from 'rxjs/operators';
import { environment } from '../../environments/environment';

/**
 * Interceptor JWT : ajoute l'en-tete Bearer et, sur 401, retente apres un
 * rafraichissement SINGLE-FLIGHT (un seul appel /auth/rafraichir en vol,
 * les appels concurrents partagent la meme promesse, puis rejouent leur requete).
 */
let rafraichissementEnCours: Promise<string | null> | null = null;

export const authInterceptor: HttpInterceptorFn = (requete, suivant) => {
  const jeton = localStorage.getItem('access_token');
  const requeteAuth = requete.clone({
    setHeaders: jeton ? { Authorization: `Bearer ${jeton}` } : {},
  });
  return suivant(requeteAuth).pipe(
    catchError((erreur: unknown) => {
      if (erreur instanceof HttpErrorResponse && erreur.status === 401
        && !requete.url.includes('/auth/connexion')
        && !requete.url.includes('/auth/rafraichir')
        && !requete.url.includes('/auth/deconnexion')
        && localStorage.getItem('refresh_token')) {
        return rafraichirPuisRejouer(requete, suivant);
      }
      return throwError(() => erreur);
    }),
  );
};

function rafraichirPuisRejouer(requete: HttpRequest<unknown>, suivant: HttpHandlerFn): Observable<HttpEvent<unknown>> {
  return from(rafraichissementUnique()).pipe(
    switchMap(nouveau => {
      if (!nouveau) {
        return throwError(() => new HttpErrorResponse({ status: 401, statusText: 'Session expiree' }));
      }
      return suivant(requete.clone({ setHeaders: { Authorization: `Bearer ${nouveau}` } }));
    }),
  );
}

/** Un seul rafraichissement simultane ; les autres appels attendent le meme resultat. */
function rafraichissementUnique(): Promise<string | null> {
  if (rafraichissementEnCours) {
    return rafraichissementEnCours;
  }
  rafraichissementEnCours = new Promise<string | null>(resoudre => {
    const ancien = localStorage.getItem('refresh_token');
    fetch(`${environment.apiUrl}/auth/rafraichir`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: ancien }),
    })
      .then(reponse => (reponse.ok ? reponse.json() : Promise.reject(new Error('refus'))))
      .then(session => {
        localStorage.setItem('access_token', session.accessToken);
        localStorage.setItem('refresh_token', session.refreshToken);
        resoudre(session.accessToken);
      })
      .catch(() => {
        localStorage.removeItem('access_token');
        localStorage.removeItem('refresh_token');
        localStorage.removeItem('utilisateur');
        resoudre(null);
      })
      .finally(() => { rafraichissementEnCours = null; });
  });
  return rafraichissementEnCours;
}
