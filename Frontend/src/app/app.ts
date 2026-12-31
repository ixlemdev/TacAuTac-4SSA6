import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { environment } from '../environments/environment';
import { RoleMetier } from './core/models';
import { ProfilApiService } from './core/profil-api.service';
import { NotificationsDirectService } from './core/notifications-direct.service';
import { SessionService } from './core/session.service';
import { UtilisateurDevService } from './core/utilisateur-dev.service';
import { UtilisateurDevBar } from './shared/utilisateur-dev-bar';

// Le menu : chaque rôle voit seulement ses pages
const MENU: { lien: string; nom: string; roles: RoleMetier[] }[] = [
  { lien: '/profil', nom: 'Mon profil', roles: ['APPRENANT', 'FORMATEUR', 'ADMIN'] },
  { lien: '/entrainement', nom: "S'entraîner", roles: ['APPRENANT'] },
  { lien: '/seances', nom: 'Mes séances', roles: ['APPRENANT'] },
  { lien: '/progression', nom: 'Ma progression', roles: ['APPRENANT'] },
  { lien: '/examens', nom: 'Examen blanc', roles: ['APPRENANT'] },
  { lien: '/suivi', nom: 'Suivi des groupes', roles: ['FORMATEUR'] },
  { lien: '/sujets', nom: 'Sujets', roles: ['FORMATEUR'] },
  { lien: '/parcours', nom: 'Parcours', roles: ['APPRENANT', 'FORMATEUR'] },
  { lien: '/groupes', nom: 'Groupes', roles: ['APPRENANT', 'FORMATEUR', 'ADMIN'] },
  { lien: '/etablissements', nom: 'Établissements', roles: ['FORMATEUR', 'ADMIN'] },
  { lien: '/attestations', nom: 'Attestations', roles: ['ADMIN'] },
];

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, UtilisateurDevBar],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly modeDev = environment.modeDev;
  protected readonly utilisateurs = inject(UtilisateurDevService);
  protected readonly session = inject(SessionService);
  protected readonly direct = inject(NotificationsDirectService);
  protected readonly menu = computed(() =>
    MENU.filter((m) => m.roles.some((r) => this.utilisateurs.utilisateur().roles.includes(r))),
  );

  private readonly profils = inject(ProfilApiService);

  constructor() {
    void this.direct.ecouter();
    if (this.utilisateurs.estFormateur() && !this.utilisateurs.estApprenant()) this.preparerFormateur();
  }

  // Première connexion d'un formateur : sa fiche est créée dans MS1 sans rien lui demander,
  // pour que l'administrateur puisse le choisir dans un groupe. MS1 exige une langue et un
  // niveau : on envoie des valeurs par défaut, elles ne servent pas pour un formateur.
  private preparerFormateur(): void {
    this.profils.moi().subscribe({
      error: (e) => {
        if (e.status !== 404) return;
        this.profils
          .creerProfil({ langueCible: 'EN', niveauCible: 'B2', certificationVisee: null })
          .subscribe({ error: (err) => console.error('Fiche du formateur non créée', err) });
      },
    });
  }
}
