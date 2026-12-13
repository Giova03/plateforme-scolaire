import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards';
import { ConnexionPage } from './pages/connexion.page';
import { ShellComponent } from './pages/shell.component';
import { TableauDeBordPage } from './pages/tableau-de-bord.page';
import { ElevesPage } from './pages/eleves.page';
import { ClassesPage } from './pages/classes.page';
import { UtilisateursPage } from './pages/utilisateurs.page';
import { NotesPage } from './pages/notes.page';
import { BulletinPage } from './pages/bulletin.page';
import { EmploiDuTempsPage } from './pages/emploi-du-temps.page';
import { MessageriePage } from './pages/messagerie.page';
import { ProfilPage } from './pages/profil.page';
import { AccesRefusePage, IntrouvablePage } from './pages/erreur.pages';

export const routes: Routes = [
  { path: 'connexion', component: ConnexionPage },
  {
    path: '',
    component: ShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'tableau-de-bord' },
      { path: 'tableau-de-bord', component: TableauDeBordPage },
      { path: 'eleves', component: ElevesPage },
      { path: 'classes', component: ClassesPage },
      { path: 'notes', component: NotesPage, canActivate: [roleGuard], data: { roles: ['PROFESSEUR', 'ADMIN'] } },
      { path: 'bulletin', component: BulletinPage },
      { path: 'emploi-du-temps', component: EmploiDuTempsPage },
      { path: 'messagerie', component: MessageriePage, canActivate: [roleGuard], data: { roles: ['ADMIN', 'PROFESSEUR', 'PARENT'] } },
      { path: 'utilisateurs', component: UtilisateursPage, canActivate: [roleGuard], data: { roles: ['ADMIN'] } },
      { path: 'profil', component: ProfilPage },
    ],
  },
  { path: 'acces-refuse', component: AccesRefusePage },
  { path: '**', component: IntrouvablePage },
];
