import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ToastService } from '../core/toast.service';
import { environment } from '../../environments/environment';
import { noteValide, coefficientValide } from '../core/format';

interface Periode { id: number; libelle: string; ouverte: boolean; }
interface Classe { id: number; libelle: string; }
interface Enseignement { id: number; matiere: { id: number; libelle: string }; classe: { id: number; libelle: string }; effectif: number; }
interface Eleve { id: number; prenom: string; nom: string; classe: { id: number; libelle: string } | null; }
interface Note { id: number; valeur: number; coefficient: number; intitule: string; dateNote: string; }

/** Saisie des notes par le professeur : classe, enseignement, periode, puis liste modifiable. */
@Component({
  selector: 'app-notes',
  standalone: true,
  template: `
    <h1 class="text-2xl mb-1">Saisie des notes</h1>
    <p class="text-nuit-400 mb-5">Échelle 0 à 20, pas de 0,25 — coefficient de 0,5 à 5.</p>

    <div class="carte p-5 mb-6 grid gap-3 sm:grid-cols-4">
      <label><span class="mb-1 block text-nuit-400 text-sm">Classe</span>
        <select class="champ" (change)="choisirClasse($any($event.target).value)">
          <option value="">Choisir…</option>
          @for (c of classesDisponibles(); track c.id) { <option [value]="c.id">{{ c.libelle }}</option> }
        </select></label>
      <label><span class="mb-1 block text-nuit-400 text-sm">Enseignement</span>
        <select class="champ" (change)="choisirEnseignement($any($event.target).value)">
          <option value="">Choisir…</option>
          @for (e of enseignementsFiltres(); track e.id) { <option [value]="e.id">{{ e.matiere.libelle }} — {{ e.classe.libelle }}</option> }
        </select></label>
      <label><span class="mb-1 block text-nuit-400 text-sm">Période</span>
        <select class="champ" (change)="periodeId.set($any($event.target).value || '')">
          <option value="">Choisir…</option>
          @for (p of periodes(); track p.id) { <option [value]="p.id">{{ p.libelle }} {{ p.ouverte ? '' : '(close)' }}</option> }
        </select></label>
      <div class="flex items-end">
        @if (periodeChoisie(); as p) {
          @if (p.ouverte) { <span class="etiquette bg-emerald-100 text-emerald-700 dark:bg-emerald-900/40 dark:text-emerald-300">Saisie ouverte</span> }
          @else { <span class="etiquette bg-nuit-100 text-nuit-500 dark:bg-nuit-800 dark:text-nuit-300">Période close</span> }
        }
      </div>
    </div>

    @if (saisieBloquee()) {
      <div class="carte p-6 text-nuit-400">Sélectionnez une classe, un enseignement et une période ouverte pour saisir des notes.</div>
    } @else {
      @if (periodeChoisie() && !periodeChoisie()!.ouverte) {
        <div class="carte p-6 text-amber-700 dark:text-amber-300 border-amber-200 dark:border-amber-900">
          Période close, saisie impossible. Consultation seule.
        </div>
      }
      <div class="carte overflow-x-auto">
        <table class="w-full text-sm min-w-[680px]">
          <thead class="text-left text-nuit-400 border-b border-nuit-100 dark:border-nuit-800">
            <tr><th class="px-4 py-3">Élève</th><th class="px-4 py-3">Valeur</th><th class="px-4 py-3">Coef.</th>
                <th class="px-4 py-3">Intitulé</th><th class="px-4 py-3">Date</th><th class="px-4 py-3"></th></tr>
          </thead>
          <tbody class="divide-y divide-nuit-100 dark:divide-nuit-800">
            @for (e of eleves(); track e.id) {
              <tr>
                <td class="px-4 py-2.5 font-medium">{{ e.prenom }} {{ e.nom }}</td>
                <td class="px-4 py-2.5"><input class="champ !w-24" type="number" step="0.25" min="0" max="20"
                    [value]="formulaires().get(e.id)?.valeur ?? ''"
                    (input)="majChamp(e.id, 'valeur', $any($event.target).value)" /></td>
                <td class="px-4 py-2.5"><input class="champ !w-20" type="number" step="0.25" min="0.5" max="5"
                    [value]="formulaires().get(e.id)?.coefficient ?? 1"
                    (input)="majChamp(e.id, 'coefficient', $any($event.target).value)" /></td>
                <td class="px-4 py-2.5"><input class="champ !w-44" type="text" placeholder="Devoir surveillé n°1"
                    [value]="formulaires().get(e.id)?.intitule ?? ''"
                    (input)="majChamp(e.id, 'intitule', $any($event.target).value)" /></td>
                <td class="px-4 py-2.5"><input class="champ !w-36" type="date"
                    [value]="formulaires().get(e.id)?.dateNote ?? ''"
                    (input)="majChamp(e.id, 'dateNote', $any($event.target).value)" /></td>
                <td class="px-4 py-2.5">
                  <button class="bouton-primaire !px-3 !py-1.5" (click)="enregistrer(e)">Enregistrer</button>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
      @if (notesExistantes().length > 0) {
        <div class="carte p-5 mt-6">
          <h2 class="mb-3">Notes existantes de cet enseignement</h2>
          <div class="divide-y divide-nuit-100 dark:divide-nuit-800">
            @for (n of notesExistantes(); track n.id) {
              <div class="flex items-center gap-3 py-2">
                <span class="etiquette bg-primaire-doux text-primaire dark:bg-primaire/20 dark:text-primaire-accent">{{ n.valeur }}</span>
                <span class="flex-1">{{ n.intitule }} (coef {{ n.coefficient }})</span>
                <button class="bouton-secondaire !px-2.5 !py-1 !text-rose-600" (click)="supprimer(n)">Supprimer</button>
              </div>
            }
          </div>
        </div>
      }
    }
  `,
})
export class NotesPage {
  private readonly http = inject(HttpClient);
  private readonly toasts = inject(ToastService);

  readonly periodes = signal<Periode[]>([]);
  readonly enseignements = signal<Enseignement[]>([]);
  readonly eleves = signal<Eleve[]>([]);
  readonly notesExistantes = signal<Note[]>([]);
  readonly classesDisponibles = signal<Classe[]>([]);

  readonly classeId = signal('');
  readonly enseignementId = signal('');
  readonly periodeId = signal('');
  readonly formulaires = signal<Map<number, any>>(new Map());

  constructor() {
    this.http.get<Periode[]>(`${environment.apiUrl}/periodes`).subscribe(p => this.periodes.set(p));
    this.http.get<Enseignement[]>(`${environment.apiUrl}/mes-enseignements`).subscribe(e => {
      this.enseignements.set(e);
      const map = new Map<number, Classe>();
      e.forEach(ens => map.set(ens.classe.id, ens.classe));
      this.classesDisponibles.set([...map.values()]);
    });
  }

  classesDisponiblesAs(): Classe[] { return this.classesDisponibles(); }

  choisirClasse(valeur: string): void {
    this.classeId.set(valeur);
    this.enseignementId.set('');
    this.chargerEleves();
  }

  choisirEnseignement(valeur: string): void {
    this.enseignementId.set(valeur);
    this.chargerNotes();
  }

  enseignementsFiltres(): Enseignement[] {
    if (!this.classeId()) { return this.enseignements(); }
    return this.enseignements().filter(e => String(e.classe.id) === this.classeId());
  }

  periodeChoisie(): Periode | null {
    return this.periodes().find(p => String(p.id) === this.periodeId()) ?? null;
  }

  saisieBloquee(): boolean {
    return !this.classeId() || !this.enseignementId() || !this.periodeId();
  }

  chargerEleves(): void {
    if (!this.classeId()) { this.eleves.set([]); return; }
    this.http.get<{ contenu: Eleve[] }>(`${environment.apiUrl}/eleves`, {
      params: { classeId: this.classeId(), taille: '100' },
    }).subscribe(p => {
      this.eleves.set(p.contenu);
      const carte = new Map<number, any>();
      this.eleves().forEach(e => carte.set(e.id, { valeur: '', coefficient: 1, intitule: '', dateNote: '' }));
      this.formulaires.set(carte);
    });
  }

  chargerNotes(): void {
    if (!this.enseignementId()) { this.notesExistantes.set([]); return; }
    this.http.get<Note[]>(`${environment.apiUrl}/notes`, {
      params: { enseignementId: this.enseignementId() },
    }).subscribe(n => this.notesExistantes.set(n));
  }

  majChamp(eleveId: number, champ: string, valeur: string): void {
    this.formulaires.update(carte => {
      const copie = new Map(carte);
      copie.set(eleveId, { ...copie.get(eleveId), [champ]: valeur });
      return copie;
    });
  }

  enregistrer(eleve: Eleve): void {
    const f = this.formulaires().get(eleve.id);
    const valeur = Number(f?.valeur);
    const coefficient = Number(f?.coefficient ?? 1);
    if (!noteValide(valeur)) {
      this.toasts.erreur('La valeur doit etre un multiple de 0,25 compris entre 0 et 20.');
      return;
    }
    if (!coefficientValide(coefficient)) {
      this.toasts.erreur('Le coefficient doit etre un multiple de 0,25 compris entre 0,5 et 5.');
      return;
    }
    if (!f?.intitule?.trim()) {
      this.toasts.erreur('L intitule de la note est requis.');
      return;
    }
    this.http.post<Note>(`${environment.apiUrl}/notes`, {
      eleveId: eleve.id,
      enseignementId: Number(this.enseignementId()),
      periodeId: Number(this.periodeId()),
      valeur, coefficient,
      intitule: f.intitule.trim(),
      dateNote: f.dateNote || null,
    }).subscribe({
      next: () => { this.toasts.succes('Note enregistrée.'); this.chargerNotes(); },
      error: err => this.toasts.erreur(err?.error?.detail ?? 'Enregistrement impossible.'),
    });
  }

  supprimer(note: Note): void {
    this.http.delete(`${environment.apiUrl}/notes/${note.id}`).subscribe({
      next: () => { this.toasts.succes('Note supprimée.'); this.chargerNotes(); },
      error: err => this.toasts.erreur(err?.error?.detail ?? 'Suppression impossible.'),
    });
  }
}
