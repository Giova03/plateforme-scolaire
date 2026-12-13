import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-acces-refuse',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="min-h-screen grid place-items-center px-6">
      <div class="text-center">
        <p class="text-7xl font-bold text-primaire">403</p>
        <h1 class="mt-4 text-xl">Accès refusé</h1>
        <p class="mt-2 text-nuit-400">Votre rôle ne permet pas d'accéder à cette page.</p>
        <a routerLink="/tableau-de-bord" class="bouton-secondaire mt-6 inline-flex">Retour au tableau de bord</a>
      </div>
    </div>
  `,
})
export class AccesRefusePage { }

@Component({
  selector: 'app-introuvable',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="min-h-screen grid place-items-center px-6">
      <div class="text-center">
        <p class="text-7xl font-bold text-primaire">404</p>
        <h1 class="mt-4 text-xl">Page introuvable</h1>
        <p class="mt-2 text-nuit-400">Cette adresse ne correspond à aucune page de la plateforme.</p>
        <a routerLink="/tableau-de-bord" class="bouton-secondaire mt-6 inline-flex">Retour au tableau de bord</a>
      </div>
    </div>
  `,
})
export class IntrouvablePage { }
