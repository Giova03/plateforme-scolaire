import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AuthService } from '../core/auth.service';
import { environment } from '../../environments/environment';
import { JOURS, couleurMatiere } from '../core/format';
import { IllustrationComponent } from '../core/illustrations';

interface Creneau {
  id: number; jour: number; heureDebut: string; heureFin: string;
  matiere: { id: number; libelle: string }; professeur: { nom: string; prenom: string } | null;
  salle: string | null; classe: { libelle: string };
}

interface Classe { id: number; libelle: string; }

/** Emploi du temps hebdomadaire : portee automatique selon le role. */
@Component({
  selector: 'app-emploi-du-temps',
  standalone: true,
  imports: [IllustrationComponent],
  template: `
    <div class="flex flex-wrap items-center gap-3 mb-5">
      <h1 class="text-2xl flex-1">Emploi du temps</h1>
      @if (auth.role() === 'ADMIN') {
        <select class="champ !w-52" (change)="charger($any($event.target).value)">
          <option value="">Choisir une classe…</option>
          @for (c of classes(); track c.id) { <option [value]="c.id">{{ c.libelle }}</option> }
        </select>
      }
    </div>

    @if (erreur(); as e) {
      <div class="carte p-8 text-center">
        <app-illustration nom="aucun-cours" class="mx-auto w-48" />
        <p class="mt-3 text-nuit-400">{{ e }}</p>
        @if (auth.role() === 'ADMIN' && !classeChoisie()) {
          <p class="mt-1 text-xs text-nuit-300 dark:text-nuit-500">Sélectionnez une classe dans la liste ci-dessus.</p>
        }
      </div>
    } @else {
      <div class="carte overflow-x-auto p-4">
        <table class="w-full min-w-[760px] text-sm border-separate" [style.border-spacing]="'6px'">
          <thead>
            <tr>
              <th class="w-20"></th>
              @for (jour of jours; track jour) { <th class="text-nuit-400 font-medium pb-2">{{ jour }}</th> }
            </tr>
          </thead>
          <tbody>
            @for (creneau of creneaux(); track creneau.id) {
              @if (creneau.jour === 1) {
                <!-- rien : structure par tranches -->
              }
            }
            @for (rangee of rangees(); track rangee.heure) {
              <tr>
                <td class="text-nuit-400 font-medium align-top pt-3">{{ rangee.heure }}</td>
                @for (cellule of rangee.cellules; track $index) {
                  <td>
                    @if (cellule) {
                      <div class="rounded-champ px-3 py-2.5 border border-transparent transition duration-rapide hover:shadow-carte" [class]="couleurMatiere(cellule.matiere.id)">
                        <p class="font-semibold">{{ cellule.matiere.libelle }}</p>
                        <p class="text-xs opacity-80">{{ cellule.professeur?.prenom }} {{ cellule.professeur?.nom }} {{ cellule.salle ? '— ' + cellule.salle : '' }}</p>
                      </div>
                    } @else {
                      <div class="h-14 rounded-champ bg-nuit-50 dark:bg-nuit-900/60"></div>
                    }
                  </td>
                }
              </tr>
            }
          </tbody>
        </table>
      </div>
    }
  `,
})
export class EmploiDuTempsPage {
  private readonly http = inject(HttpClient);
  readonly auth = inject(AuthService);

  readonly creneaux = signal<Creneau[]>([]);
  readonly classes = signal<Classe[]>([]);
  readonly erreur = signal<string | null>(null);
  readonly classeChoisie = signal(false);
  protected readonly jours = JOURS;
  protected readonly couleurMatiere = couleurMatiere;

  constructor() {
    if (this.auth.role() === 'ADMIN') {
      this.http.get<Classe[]>(`${environment.apiUrl}/classes`).subscribe(c => this.classes.set(c));
      this.erreur.set('Choisissez une classe pour afficher son emploi du temps.');
    } else {
      this.charger();
    }
  }

  charger(classeId?: string): void {
    this.classeChoisie.set(Boolean(classeId));
    const params: Record<string, string> = {};
    if (classeId) { params['classeId'] = classeId; }
    this.http.get<Creneau[]>(`${environment.apiUrl}/emploi-du-temps`, { params }).subscribe({
      next: c => { this.creneaux.set(c); this.erreur.set(null); },
      error: err => {
        this.creneaux.set([]);
        this.erreur.set(err?.error?.detail ?? 'Emploi du temps indisponible pour votre périmètre.');
      },
    });
  }

  /** Construit les rangees horaires (08:00 a 17:30) x jours. */
  rangees(): { heure: string; cellules: (Creneau | null)[] }[] {
    const tranches = ['08:00', '09:00', '10:30', '11:30', '14:00', '15:00', '16:30'];
    const fins = ['09:00', '10:00', '11:30', '12:30', '15:00', '16:00', '17:30'];
    return tranches.map((heure, index) => ({
      heure: `${heure} - ${fins[index]}`,
      cellules: [1, 2, 3, 4, 5].map(jour =>
        this.creneaux().find(c => c.jour === jour && c.heureDebut.startsWith(heure)) ?? null),
    }));
  }
}
