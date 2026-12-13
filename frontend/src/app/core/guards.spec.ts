import '@angular/compiler';
import { describe, expect, it } from 'vitest';
import { Injector, runInInjectionContext } from '@angular/core';
import { Router } from '@angular/router';
import { authGuard, roleGuard } from './guards';
import { AuthService } from './auth.service';

function injecteurAvec(role: string, connecte: boolean): Injector {
  return Injector.create({
    providers: [
      { provide: AuthService, useValue: { role: () => role, estConnecte: () => connecte } },
      { provide: Router, useValue: { createUrlTree: (liens: string[]) => ({ url: liens.join('/') }) } },
    ],
  });
}

describe('authGuard', () => {
  it('laisse passer un utilisateur connecte', () => {
    const resultat = runInInjectionContext(injecteurAvec('ADMIN', true), () =>
      authGuard({} as any, {} as any));
    expect(resultat).toBe(true);
  });
  it('redirige un visiteur vers la connexion', () => {
    const resultat = runInInjectionContext(injecteurAvec('ADMIN', false), () =>
      authGuard({} as any, {} as any));
    expect((resultat as any).url).toBe('/connexion');
  });
});

describe('roleGuard', () => {
  const routeAvec = (roles: string[]) => ({ data: { roles } } as any);

  it('autorise le role attendu', () => {
    const resultat = runInInjectionContext(injecteurAvec('PROFESSEUR', true), () =>
      roleGuard(routeAvec(['PROFESSEUR', 'ADMIN']), {} as any));
    expect(resultat).toBe(true);
  });
  it('envoie vers acces-refuse un role interdit', () => {
    const resultat = runInInjectionContext(injecteurAvec('ELEVE', true), () =>
      roleGuard(routeAvec(['ADMIN']), {} as any));
    expect((resultat as any).url).toBe('/acces-refuse');
  });
  it('autorise tout le monde quand aucun role n est exige', () => {
    const resultat = runInInjectionContext(injecteurAvec('PARENT', true), () =>
      roleGuard({} as any, {} as any));
    expect(resultat).toBe(true);
  });
});
