import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { GroupeResponse } from '../../core/models';
import { Alerte, Synthese } from '../../core/modeles';
import { ProfilApiService } from '../../core/profil-api.service';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';
import { Messages, PageBase } from '../../shared/page';

// Tableau de bord du formateur : la synthèse d'un groupe et ses alertes (MS5, avec les membres donnés par MS1).
@Component({
  selector: 'app-suivi',
  imports: [DatePipe, DecimalPipe, RouterLink, Messages],
  template: `
    <h1>Suivi des groupes</h1>
    <p class="sous-titre">Choisis un groupe, puis un apprenant pour écouter et valider ses enregistrements.</p>
    <app-messages [erreur]="erreur()" [succes]="succes()" />
    <div class="ligne">
      @for (g of groupes(); track g.id) {
        <button class="btn" [class.secondaire]="choisi() !== g.id" type="button" (click)="choisir(g.id)">{{ g.nom }} ({{ g.nombreMembres }})</button>
      } @empty { <p class="vide">Aucun groupe. L'administrateur doit t'en confier un.</p> }
    </div>
    @if (synthese(); as s) {
      <div class="carte espace">
        <h2>Apprenants</h2>
        @if (!s.profilServiceDisponible) { <p class="alerte erreur">profil-service est arrêté : la liste des membres reviendra avec lui.</p> }
        <table>
          <thead><tr><th>Apprenant</th><th>Niveau estimé</th><th>Moyenne</th><th>Tendance</th><th>Enregistrements</th><th></th></tr></thead>
          <tbody>
            @for (m of s.membres; track m.apprenantId) {
              <tr><td><strong>{{ m.prenom }} {{ m.nom }}</strong></td><td>{{ m.niveauEstime ?? '-' }}</td><td>{{ (m.scoreMoyenGlobal | number: '1.0-1') ?? '-' }}</td>
                <td>{{ m.tendance }}</td><td>{{ m.nbSeances }}</td><td><a class="btn petit" [routerLink]="['/progression', m.apprenantId]">Ouvrir</a></td></tr>
            } @empty { <tr><td colspan="6" class="vide">Aucun membre.</td></tr> }
          </tbody>
        </table>
      </div>
      <div class="carte">
        <h2>Alertes à traiter</h2>
        @for (a of alertes(); track a.id) {
          <p class="alerte info"><strong>{{ nom(a.apprenantId) }}</strong> {{ a.message }} <small>{{ a.date | date: 'dd/MM/yyyy HH:mm' }}</small>&nbsp;
            <button class="btn petit" type="button" (click)="traiter(a.id)">Traitée</button></p>
        } @empty { <p class="vide">Aucune alerte.</p> }
      </div>
    }
  `,
})
export class SuiviPage extends PageBase implements OnInit {
  private readonly api = inject(ApiService);
  private readonly profils = inject(ProfilApiService);
  private readonly moi = inject(UtilisateurDevService);
  protected readonly groupes = signal<GroupeResponse[]>([]);
  protected readonly choisi = signal<number | null>(null);
  protected readonly synthese = signal<Synthese | null>(null);
  protected readonly alertes = signal<Alerte[]>([]);

  ngOnInit(): void {
    this.faire(this.profils.rechercherGroupes(this.moi.utilisateur().id), (g) => {
      this.groupes.set(g);
      if (g.length) this.choisir(g[0].id);
    });
  }

  protected nom(apprenantId: string): string {
    const m = this.synthese()?.membres.find((x) => x.apprenantId === apprenantId);
    return m ? `${m.prenom} ${m.nom} :` : '';
  }

  choisir(id: number): void {
    this.choisi.set(id);
    this.faire(this.api.synthese(id), (s) => this.synthese.set(s));
    this.faire(this.api.alertesGroupe(id), (a) => this.alertes.set(a));
  }

  traiter(id: number): void {
    this.faire(this.api.traiterAlerte(id), () => this.choisir(this.choisi()!), 'Alerte traitée.');
  }
}
