import { Routes } from '@angular/router';

// Chaque page est chargée à la demande. Les droits sont vérifiés par les services : ici on range seulement les pages.
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'profil' },

  // MS1 : profil, groupes, établissements
  { path: 'profil', title: 'Mon profil | Tac au Tac', loadComponent: () => import('./features/profil/mon-profil').then((m) => m.MonProfil) },
  { path: 'groupes', title: 'Groupes | Tac au Tac', loadComponent: () => import('./features/groupes/groupes').then((m) => m.Groupes) },
  { path: 'etablissements', title: 'Établissements | Tac au Tac', loadComponent: () => import('./features/etablissements/etablissements').then((m) => m.Etablissements) },

  // MS2 : sujets et parcours
  { path: 'sujets', title: 'Sujets | Tac au Tac', loadComponent: () => import('./features/sujets/sujets').then((m) => m.Sujets) },
  { path: 'parcours', title: 'Parcours | Tac au Tac', loadComponent: () => import('./features/parcours/parcours').then((m) => m.ParcoursPage) },

  // MS3 et MS-IA : parler, puis lire le feedback
  { path: 'entrainement', title: "S'entraîner | Tac au Tac", loadComponent: () => import('./features/entrainement/entrainement').then((m) => m.Entrainement) },
  { path: 'seances', title: 'Mes séances | Tac au Tac', loadComponent: () => import('./features/seances/seances').then((m) => m.Seances) },
  { path: 'analyses/:id', title: 'Résultat | Tac au Tac', loadComponent: () => import('./features/seances/analyse-page').then((m) => m.AnalysePage) },
  { path: 'enregistrements/:enregistrementId', title: 'Résultat | Tac au Tac', loadComponent: () => import('./features/seances/analyse-page').then((m) => m.AnalysePage) },

  // MS4 : examen blanc et attestations
  { path: 'examens', title: 'Examen blanc | Tac au Tac', loadComponent: () => import('./features/examen/examens').then((m) => m.Examens) },
  { path: 'examens/:id', title: 'Épreuve | Tac au Tac', loadComponent: () => import('./features/examen/epreuve').then((m) => m.Epreuve) },
  { path: 'attestations', title: 'Attestations | Tac au Tac', loadComponent: () => import('./features/attestations/attestations').then((m) => m.Attestations) },

  // MS5 : progression
  { path: 'progression', title: 'Ma progression | Tac au Tac', loadComponent: () => import('./features/progression/progression').then((m) => m.Progression) },
  { path: 'progression/:apprenantId', title: 'Progression | Tac au Tac', loadComponent: () => import('./features/progression/progression').then((m) => m.Progression) },
  { path: 'suivi', title: 'Suivi | Tac au Tac', loadComponent: () => import('./features/suivi/suivi').then((m) => m.SuiviPage) },

  // MS6 : notifications
  { path: 'notifications', title: 'Notifications | Tac au Tac', loadComponent: () => import('./features/notifications/notifications').then((m) => m.Notifications) },
  { path: '**', redirectTo: 'profil' },
];
