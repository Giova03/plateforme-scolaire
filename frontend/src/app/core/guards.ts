import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Redirige vers /connexion si l'utilisateur n'est pas connecte. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.estConnecte() ? true : router.createUrlTree(['/connexion']);
};

/** Restreint une route aux roles listes dans data['roles']. */
export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const roles: string[] = route.data?.['roles'] ?? [];
  if (roles.length === 0) {
    return true;
  }
  return roles.includes(auth.role())
    ? true
    : router.createUrlTree(['/acces-refuse']);
};
