# Scolaria — application frontend

Application Angular 19.2 (TypeScript strict, composants standalone, signals) avec le
design system « Indigo nuit » (Tailwind 3.4, police Inter, mode sombre complet,
version mobile avec barre laterale repliée).

## Demarrage (developpement)

```bash
npm install
npm start    # port 3000, proxy /api et /actuator vers http://localhost:8080
```

Le proxy est defini dans `proxy.conf.json`. Aucun secret n'est embarque :
`src/environments/environment.ts` contient uniquement `apiUrl: '/api'`.

## Tests

```bash
npm test     # vitest : formatters FR, guards, interceptor JWT avec rafraichissement single-flight, toasts
```

## Bundle de production

```bash
npx ng build --configuration production    # sortie dist/scolaria-frontend
```

## Structure

- `src/app/core/` : services (auth, toasts), interceptor, guards, formateurs fr-FR.
- `src/app/pages/` : connexion, shell (sidebar par role), tableau de bord par role,
  eleves, classes, notes (saisie prof), bulletin, emploi du temps, messagerie,
  utilisateurs (ADMIN), profil, 403, 404.
- Les routes sensibles sont protegees par `authGuard` + `roleGuard`
  (messagerie et utilisateurs interdits aux eleves, cote client comme cote serveur).

## Mode sombre

Bascule persistee (localStorage, cle `theme`), classe `dark` sur `<html>`,
palette Tailwind `nuit` surchargee dans `tailwind.config.js`.
