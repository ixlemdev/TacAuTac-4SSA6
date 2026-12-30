import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ROLES, RoleMetier } from '../core/models';
import {
  UTILISATEURS_EXEMPLE,
  UtilisateurDev,
  UtilisateurDevService,
} from '../core/utilisateur-dev.service';

// Barre du haut (mode dev seulement) : choisir "qui je suis" sans Keycloak.
@Component({
  selector: 'app-utilisateur-dev-bar',
  imports: [FormsModule],
  template: `
    <div class="barre">
      <span class="tag">MODE DEV</span>
      <span class="qui">
        Connecté·e en tant que <strong>{{ service.utilisateur().prenom }} {{ service.utilisateur().nom }}</strong>
        <code>{{ service.utilisateur().id }}</code>
        @for (r of service.utilisateur().roles; track r) {
          <span class="badge">{{ r }}</span>
        }
      </span>
      <span class="exemples">
        @for (u of exemples; track u.id) {
          <button class="btn petit secondaire" (click)="choisir(u)">{{ u.roles[0] }}</button>
        }
        <button class="btn petit" (click)="ouvert.set(!ouvert())">{{ ouvert() ? 'Fermer' : 'Personnaliser' }}</button>
      </span>
    </div>

    @if (ouvert()) {
      <form class="panneau" (ngSubmit)="enregistrer()">
        <div class="champ"><label>Id (X-Utilisateur-Id)</label><input name="id" [(ngModel)]="brouillon.id" required /></div>
        <div class="champ"><label>Prénom</label><input name="prenom" [(ngModel)]="brouillon.prenom" /></div>
        <div class="champ"><label>Nom</label><input name="nom" [(ngModel)]="brouillon.nom" /></div>
        <div class="champ"><label>E-mail</label><input name="email" [(ngModel)]="brouillon.email" /></div>
        <div class="champ">
          <label>Rôles (X-Utilisateur-Roles)</label>
          <div class="roles">
            @for (r of roles; track r) {
              <label><input type="checkbox" [checked]="brouillon.roles.includes(r)" (change)="basculerRole(r)" /> {{ r }}</label>
            }
          </div>
        </div>
        <button class="btn" type="submit" [disabled]="!brouillon.id">Utiliser cet utilisateur</button>
      </form>
    }
  `,
  styles: `
    .barre {
      display: flex; align-items: center; gap: 14px; flex-wrap: wrap;
      padding: 10px 32px; background: #fffbeb; border-bottom: 1px solid #fde68a; font-size: 14px;
    }
    .tag { background: #f59e0b; color: #fff; font-weight: 800; font-size: 11px; padding: 3px 8px; border-radius: 6px; }
    .qui { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
    code { background: #fef3c7; padding: 2px 6px; border-radius: 6px; font-size: 12px; }
    .exemples { margin-left: auto; display: flex; gap: 6px; }
    .panneau {
      display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 0 14px; align-items: end;
      padding: 16px 32px; background: #fffdf5; border-bottom: 1px solid #fde68a;
    }
    .panneau .btn { margin-bottom: 14px; }
    .roles { display: flex; gap: 10px; flex-wrap: wrap; padding: 8px 0; font-size: 13px; }
  `,
})
export class UtilisateurDevBar {
  protected readonly service = inject(UtilisateurDevService);
  protected readonly exemples = UTILISATEURS_EXEMPLE;
  protected readonly roles = ROLES;
  protected readonly ouvert = signal(false);
  protected brouillon: UtilisateurDev = { ...this.service.utilisateur(), roles: [...this.service.utilisateur().roles] };

  choisir(u: UtilisateurDev): void {
    this.service.changer(u);
    this.brouillon = { ...u, roles: [...u.roles] };
    // on recharge la page pour que chaque écran relise les données avec le nouvel utilisateur
    location.reload();
  }

  basculerRole(r: RoleMetier): void {
    const roles = this.brouillon.roles;
    this.brouillon.roles = roles.includes(r) ? roles.filter((x) => x !== r) : [...roles, r];
  }

  enregistrer(): void {
    this.choisir({ ...this.brouillon, id: this.brouillon.id.trim() });
  }
}
