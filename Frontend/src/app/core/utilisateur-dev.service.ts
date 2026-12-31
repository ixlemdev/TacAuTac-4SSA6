import { Injectable, computed, signal } from '@angular/core';
import { RoleMetier } from './models';

// Utilisateur "simulé" pour tester sans Keycloak (profil Spring dev).
// Il est gardé dans le localStorage du navigateur.
export interface UtilisateurDev {
  id: string;
  roles: RoleMetier[];
  nom: string;
  prenom: string;
  email: string;
}

const CLE = 'tacautac.utilisateurDev';

export const UTILISATEURS_EXEMPLE: UtilisateurDev[] = [
  { id: 'apprenant-1', roles: ['APPRENANT'], nom: 'Matoussi', prenom: 'Nada', email: 'apprenant1@tacautac.tn' },
  { id: 'formateur-1', roles: ['FORMATEUR'], nom: 'Ben Ali', prenom: 'Sami', email: 'formateur1@tacautac.tn' },
  { id: 'admin-1', roles: ['ADMIN'], nom: 'Admin', prenom: 'Super', email: 'admin@tacautac.tn' },
];

@Injectable({ providedIn: 'root' })
export class UtilisateurDevService {
  readonly utilisateur = signal<UtilisateurDev>(this.lire());

  readonly estApprenant = computed(() => this.utilisateur().roles.includes('APPRENANT'));
  readonly estAdmin = computed(() => this.utilisateur().roles.includes('ADMIN'));
  readonly estFormateur = computed(() => this.utilisateur().roles.includes('FORMATEUR'));

  changer(u: UtilisateurDev): void {
    localStorage.setItem(CLE, JSON.stringify(u));
    this.utilisateur.set(u);
  }

  private lire(): UtilisateurDev {
    try {
      const brut = localStorage.getItem(CLE);
      if (brut) return JSON.parse(brut) as UtilisateurDev;
    } catch {
      /* valeur illisible : on reprend l'exemple */
    }
    return UTILISATEURS_EXEMPLE[0];
  }
}
