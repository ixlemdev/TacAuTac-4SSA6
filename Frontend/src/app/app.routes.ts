import { Routes } from '@angular/router';

// Pages du MS1 (profil-service). Chaque page est chargée à la demande.
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'profil' },
  {
    path: 'profil',
    title: 'Mon profil | Tac au Tac',
    loadComponent: () => import('./features/profil/mon-profil').then((m) => m.MonProfil),
  },
  {
    path: 'groupes',
    title: 'Groupes | Tac au Tac',
    loadComponent: () => import('./features/groupes/groupes').then((m) => m.Groupes),
  },
  {
    path: 'etablissements',
    title: 'Établissements | Tac au Tac',
    loadComponent: () =>
      import('./features/etablissements/etablissements').then((m) => m.Etablissements),
  },
  { path: '**', redirectTo: 'profil' },
];
