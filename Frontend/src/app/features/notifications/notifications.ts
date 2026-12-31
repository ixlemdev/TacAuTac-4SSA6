import { DatePipe } from '@angular/common';
import { Component, OnInit, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { Notification, Preferences, Rappel, TYPES_NOTIFICATION } from '../../core/modeles';
import { NotificationsDirectService } from '../../core/notifications-direct.service';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';
import { Messages, PageBase } from '../../shared/page';

const JOURS = [['MONDAY', 'Lun'], ['TUESDAY', 'Mar'], ['WEDNESDAY', 'Mer'], ['THURSDAY', 'Jeu'], ['FRIDAY', 'Ven'], ['SATURDAY', 'Sam'], ['SUNDAY', 'Dim']];

// Notifications, préférences et rappel d'entraînement (MS6).
@Component({
  selector: 'app-notifications',
  imports: [DatePipe, FormsModule, Messages],
  template: `
    <h1>Notifications</h1>
    <p class="sous-titre">Elles arrivent toutes seules, sans recharger la page.</p>
    <app-messages [erreur]="erreur()" [succes]="succes()" />
    <div class="carte">
      <button class="btn petit secondaire" type="button" (click)="toutLire()">Tout marquer comme lu</button>
      <table>
        <tbody>
          @for (n of liste(); track n.id) {
            <tr>
              <td>@if (!n.lue) { <span class="badge">nouveau</span> }</td>
              <td><strong>{{ n.titre }}</strong><br />{{ n.message }}<br /><small>{{ n.dateCreation | date: 'dd/MM/yyyy HH:mm' }}</small></td>
              <td>
                @if (n.lien) { <button class="btn petit" type="button" (click)="ouvrir(n)">Ouvrir</button> }
                <button class="btn petit danger" type="button" (click)="supprimer(n.id)">Supprimer</button>
              </td>
            </tr>
          } @empty { <tr><td class="vide">Aucune notification.</td></tr> }
        </tbody>
      </table>
    </div>
    <div class="grille-2">
      @if (preferences(); as p) {
        <form class="carte" (ngSubmit)="enregistrer(p)">
          <h2>Ce que je veux recevoir</h2>
          <p><label><input type="checkbox" name="mail" [(ngModel)]="p.emailActif" /> Aussi par e-mail</label></p>
          <p><label><input type="checkbox" name="direct" [(ngModel)]="p.tempsReelActif" /> En direct dans l'application</label></p>
          @for (t of types; track t) {
            <p><label><input type="checkbox" [name]="t" [checked]="!p.typesDesactives.includes(t)" (change)="basculer(p, t)" /> {{ nomType[t] ?? t }}</label></p>
          }
          <button class="btn" type="submit">Enregistrer</button>
        </form>
      }
      @if (moi.estApprenant()) {
      <form class="carte" (ngSubmit)="regler()">
        <h2>Rappel d'entraînement</h2>
        <p>@for (j of jours; track j[0]) {
          <label><input type="checkbox" [name]="j[0]" [checked]="rappel.jours.includes(j[0])" (change)="jour(j[0])" /> {{ j[1] }} </label>
        }</p>
        <div class="champ"><label for="h">Heure</label><input id="h" name="heure" type="time" [(ngModel)]="rappel.heure" /></div>
        <button class="btn" type="submit" [disabled]="!rappel.jours.length">Enregistrer</button>
        @if (existe()) { <button class="btn danger" type="button" (click)="retirer()">Supprimer le rappel</button> }
      </form>
      }
    </div>
  `,
})
export class Notifications extends PageBase implements OnInit {
  private readonly api = inject(ApiService);
  private readonly direct = inject(NotificationsDirectService);
  private readonly router = inject(Router);
  protected readonly moi = inject(UtilisateurDevService);
  // chacun ne voit que les notifications que son rôle peut recevoir
  protected readonly types = TYPES_NOTIFICATION.filter((t) =>
    t === 'MESSAGE_ADMIN' || (t === 'ALERTE_APPRENANT' ? this.moi.estFormateur() : this.moi.estApprenant()));
  protected readonly nomType: Record<string, string> = {
    FEEDBACK_PRET: 'Feedback prêt',
    ANALYSE_ECHOUEE: 'Analyse impossible',
    NOTE_VALIDEE: 'Note validée par le formateur',
    EPREUVE_TERMINEE: 'Épreuve terminée',
    NIVEAU_ATTEINT: 'Niveau atteint',
    ALERTE_APPRENANT: 'Alerte sur un apprenant',
    RAPPEL_ENTRAINEMENT: "Rappel d'entraînement",
    MESSAGE_ADMIN: "Message de l'administrateur",
  };
  protected readonly jours = JOURS;
  protected readonly liste = signal<Notification[]>([]);
  protected readonly preferences = signal<Preferences | null>(null);
  protected readonly existe = signal(false);
  protected rappel: Rappel = { jours: [], heure: '18:30', actif: true };

  constructor() {
    super();
    // une notification vient d'arriver : la liste se recharge toute seule
    effect(() => {
      if (this.direct.derniere()) this.charger();
    });
  }

  ngOnInit(): void {
    this.charger();
    this.faire(this.api.preferences(), (p) => this.preferences.set(p));
    // MS6 réserve le rappel d'entraînement aux apprenants (403 sinon)
    if (!this.moi.estApprenant()) return;
    this.faire(this.api.rappel(), (r) => {
      this.existe.set(!!r);
      if (r) this.rappel = { jours: r.jours, heure: r.heure.slice(0, 5), actif: r.actif };
    });
  }

  private charger(): void {
    this.faire(this.api.notifications(), (n) => this.liste.set(n));
    this.direct.actualiser();
  }

  ouvrir(n: Notification): void {
    this.faire(this.api.marquerLue(n.id), () => {
      this.direct.actualiser();
      void this.router.navigateByUrl(n.lien!);
    });
  }

  toutLire(): void {
    this.faire(this.api.toutMarquerLu(), () => this.charger());
  }

  supprimer(id: number): void {
    this.faire(this.api.supprimerNotification(id), () => this.charger());
  }

  basculer(p: Preferences, type: string): void {
    p.typesDesactives = p.typesDesactives.includes(type) ? p.typesDesactives.filter((t) => t !== type) : [...p.typesDesactives, type];
  }

  enregistrer(p: Preferences): void {
    this.faire(this.api.enregistrerPreferences(p), () => {}, 'Préférences enregistrées.');
  }

  jour(j: string): void {
    this.rappel.jours = this.rappel.jours.includes(j) ? this.rappel.jours.filter((x) => x !== j) : [...this.rappel.jours, j];
  }

  regler(): void {
    this.faire(this.api.reglerRappel(this.rappel), () => this.existe.set(true), 'Rappel enregistré.');
  }

  retirer(): void {
    this.faire(this.api.supprimerRappel(), () => {
      this.existe.set(false);
      this.rappel = { jours: [], heure: '18:30', actif: true };
    }, 'Rappel supprimé.');
  }
}
