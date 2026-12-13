import '@angular/compiler';
import { describe, expect, it, afterEach } from 'vitest';
import { HttpErrorResponse, HttpRequest, HttpResponse } from '@angular/common/http';
import { throwError, of } from 'rxjs';
import { authInterceptor } from './auth.interceptor';

afterEach(() => {
  localStorage.clear();
});

describe('authInterceptor', () => {
  it('ajoute l en-tete Authorization quand un jeton existe', () => {
    localStorage.setItem('access_token', 'jeton-test');
    let entete: string | undefined;
    const suivant = (req: HttpRequest<any>) => {
      entete = req.headers.get('Authorization');
      return of(new HttpResponse({ status: 200 }));
    };
    authInterceptor(new HttpRequest('GET', '/api/profil'), suivant).subscribe();
    expect(entete).toBe('Bearer jeton-test');
  });

  it('n ajoute rien sans jeton', () => {
    let entete: string | null;
    const suivant = (req: HttpRequest<any>) => {
      entete = req.headers.get('Authorization');
      return of(new HttpResponse({ status: 200 }));
    };
    authInterceptor(new HttpRequest('GET', '/api/auth/connexion'), suivant).subscribe();
    expect(entete).toBeNull();
  });

  it('sur 401, rafraichit puis rejoue la requete avec le nouveau jeton', async () => {
    localStorage.setItem('access_token', 'vieux');
    localStorage.setItem('refresh_token', 'ancien-refresh');
    let appels = 0;
    let secondEnTete: string | undefined;
    const suivant = (req: HttpRequest<any>) => {
      appels++;
      if (appels === 1) {
        return throwError(() => new HttpErrorResponse({ status: 401 }));
      }
      secondEnTete = req.headers.get('Authorization');
      return of(new HttpResponse({ status: 200 }));
    };
    const fetchSimule = async () => ({
      ok: true,
      json: async () => ({ accessToken: 'nouveau', refreshToken: 'nouveau-refresh', expiresIn: 900, utilisateur: {} }),
    });
    (global as any).fetch = fetchSimule;
    let reponse: HttpResponse<any> | undefined;
    authInterceptor(new HttpRequest('GET', '/api/eleves'), suivant).subscribe(r => (reponse = r as HttpResponse<any>));
    await new Promise(r => setTimeout(r, 20));
    expect(appels).toBe(2);
    expect(secondEnTete).toBe('Bearer nouveau');
    expect(reponse?.status).toBe(200);
    expect(localStorage.getItem('access_token')).toBe('nouveau');
  });

  it('ne rejoue pas la connexion echouee (pas de boucle infinie)', async () => {
    let appels = 0;
    const suivant = () => {
      appels++;
      return throwError(() => new HttpErrorResponse({ status: 401 }));
    };
    let statutErreur = 0;
    authInterceptor(new HttpRequest('POST', '/api/auth/connexion'), suivant)
      .subscribe({ error: (e: HttpErrorResponse) => (statutErreur = e.status) });
    await new Promise(r => setTimeout(r, 20));
    expect(appels).toBe(1);
    expect(statutErreur).toBe(401);
  });
});
