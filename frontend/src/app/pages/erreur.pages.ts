import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IllustrationComponent } from '../core/illustrations';

@Component({
  selector: 'app-acces-refuse',
  standalone: true,
  imports: [RouterLink, IllustrationComponent],
  template: `
    <div class="min-h-screen grid place-items-center px-6">
      <div class="max-w-md text-center">
        <app-illustration nom="acces-refuse" class="mx-auto w-72" />
        <span class="etiquette mt-4 bg-rose-100 text-rose-700 dark:bg-rose-500/15 dark:text-rose-300">Erreur 403</span>
        <h1 class="mt-3 text-xl">Accès refusé</h1>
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
  imports: [RouterLink, IllustrationComponent],
  template: `
    <div class="min-h-screen grid place-items-center px-6">
      <div class="max-w-md text-center">
        <app-illustration nom="introuvable" class="mx-auto w-72" />
        <span class="etiquette mt-4 bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent">Erreur 404</span>
        <h1 class="mt-3 text-xl">Page introuvable</h1>
        <p class="mt-2 text-nuit-400">Cette adresse ne correspond à aucune page de la plateforme.</p>
        <a routerLink="/tableau-de-bord" class="bouton-secondaire mt-6 inline-flex">Retour au tableau de bord</a>
      </div>
    </div>
  `,
})
export class IntrouvablePage { }
