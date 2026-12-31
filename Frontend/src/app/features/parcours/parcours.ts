import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { LANGUES, NIVEAUX, NOM_LANGUE } from '../../core/models';
import { CRITERES, NOM_CRITERE, Parcours, Sujet } from '../../core/modeles';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';
import { Messages, PageBase } from '../../shared/page';

// Parcours : des modules, et dans chaque module des exercices (MS2). Le formateur construit, l'apprenant suit.
@Component({
  selector: 'app-parcours',
  imports: [FormsModule, RouterLink, Messages],
  template: `
    <h1>Parcours</h1>
    <p class="sous-titre">Des exercices rangés par étapes. Un exercice travaille un critère précis.</p>
    <app-messages [erreur]="erreur()" [succes]="succes()" />
    @if (moi.estFormateur()) {
      <form class="carte ligne" (ngSubmit)="creer()">
        <div class="champ"><label for="t">Nouveau parcours</label><input id="t" name="t" [(ngModel)]="titre" placeholder="Titre" maxlength="150" /></div>
        <div class="champ"><label for="l">Langue</label><select id="l" name="l" [(ngModel)]="langue">@for (l of langues; track l) { <option [value]="l">{{ nomLangue[l] }}</option> }</select></div>
        <div class="champ"><label for="n">Niveau</label><select id="n" name="n" [(ngModel)]="niveau">@for (n of niveaux; track n) { <option [value]="n">{{ n }}</option> }</select></div>
        <div class="champ"><button class="btn" type="submit" [disabled]="!titre.trim()">Créer</button></div>
      </form>
    }
    <div class="carte">
      <table>
        <tbody>
          @for (p of liste(); track p.id) {
            <tr class="cliquable" [class.choisi]="choisi()?.id === p.id" (click)="ouvrir(p.id)">
              <td><strong>{{ p.titre }}</strong></td><td><span class="badge">{{ p.langue }} {{ p.niveauCible }}</span></td>
              <td>@if (moi.estFormateur()) { <button class="btn petit danger" type="button" (click)="supprimer(p); $event.stopPropagation()">Supprimer</button> }</td>
            </tr>
          } @empty { <tr><td class="vide">Aucun parcours.</td></tr> }
        </tbody>
      </table>
    </div>
    @if (choisi(); as p) {
      @for (m of p.modules; track m.id) {
        <div class="carte">
          <h2>{{ m.ordre }}. {{ m.titre }}
            @if (moi.estFormateur()) { <button class="btn petit danger" type="button" (click)="retirerModule(m.id)">Supprimer</button> }</h2>
          @for (e of m.exercices; track e.id) {
            <p>{{ e.titre }} : <a routerLink="/entrainement" [queryParams]="{ sujet: e.sujet.id }">{{ e.sujet.titre }}</a>
              @if (e.critereCible) { <span class="badge">{{ e.critereCible }}</span> }
              @if (moi.estFormateur()) { <button class="btn petit danger" type="button" (click)="retirerExercice(e.id)">Retirer</button> }</p>
          } @empty { <p class="vide">Pas encore d'exercice.</p> }
          @if (moi.estFormateur()) {
            <form class="ligne" (ngSubmit)="ajouterExercice(m.id, nom.value, +suj.value, crit.value); nom.value = ''">
              <div class="champ"><input #nom placeholder="Titre de l'exercice" aria-label="Titre de l'exercice" /></div>
              <div class="champ"><select #suj aria-label="Sujet">@for (s of sujets(); track s.id) { <option [value]="s.id">{{ s.titre }}</option> }</select></div>
              <div class="champ"><select #crit aria-label="Critère"><option value="">Tous les critères</option>@for (c of criteres; track c) { <option [value]="c">{{ nomCritere[c] }}</option> }</select></div>
              <div class="champ"><button class="btn secondaire" type="submit" [disabled]="!sujets().length">Ajouter</button></div>
            </form>
          }
        </div>
      } @empty { <p class="vide">Ce parcours est vide.</p> }
      @if (moi.estFormateur()) {
        <form class="carte ligne" (ngSubmit)="ajouterModule(p.id, mod.value); mod.value = ''">
          <div class="champ"><label for="mod">Nouveau module dans « {{ p.titre }} »</label><input id="mod" #mod /></div>
          <div class="champ"><button class="btn secondaire" type="submit">Ajouter le module</button></div>
        </form>
      }
    }
  `,
})
export class ParcoursPage extends PageBase implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly moi = inject(UtilisateurDevService);
  protected readonly langues = LANGUES;
  protected readonly niveaux = NIVEAUX;
  protected readonly nomLangue = NOM_LANGUE;
  protected readonly criteres = CRITERES;
  protected readonly nomCritere = NOM_CRITERE;
  protected readonly liste = signal<Parcours[]>([]);
  protected readonly choisi = signal<Parcours | null>(null);
  protected readonly sujets = signal<Sujet[]>([]);
  protected titre = '';
  protected langue: Parcours['langue'] = 'FR';
  protected niveau: Parcours['niveauCible'] = 'B2';

  ngOnInit(): void {
    this.charger();
    if (this.moi.estFormateur()) this.faire(this.api.sujets({}), (s) => this.sujets.set(s));
  }

  private charger(): void {
    this.faire(this.api.listeParcours(), (p) => this.liste.set(p));
  }

  ouvrir(id: number): void {
    this.faire(this.api.parcours(id), (p) => this.choisi.set(p));
  }

  creer(): void {
    this.faire(this.api.creerParcours({ titre: this.titre.trim(), langue: this.langue, niveauCible: this.niveau }), (p) => {
      this.titre = '';
      this.charger();
      this.ouvrir(p.id);
    }, 'Parcours créé.');
  }

  supprimer(p: Parcours): void {
    if (!confirm(`Supprimer le parcours « ${p.titre} » et ses exercices ?`)) return;
    this.faire(this.api.supprimerParcours(p.id), () => {
      this.choisi.set(null);
      this.charger();
    }, 'Parcours supprimé.');
  }

  ajouterModule(id: number, titre: string): void {
    if (titre.trim()) this.faire(this.api.ajouterModule(id, titre.trim()), () => this.ouvrir(id));
  }

  retirerModule(id: number): void {
    if (confirm('Supprimer ce module et ses exercices ?')) this.faire(this.api.supprimerModule(id), () => this.ouvrir(this.choisi()!.id));
  }

  ajouterExercice(moduleId: number, titre: string, sujetId: number, critere: string): void {
    if (!titre.trim()) return;
    this.faire(this.api.ajouterExercice(moduleId, { titre: titre.trim(), sujetId, critereCible: critere.toUpperCase() || null }), () => this.ouvrir(this.choisi()!.id));
  }

  retirerExercice(id: number): void {
    this.faire(this.api.supprimerExercice(id), () => this.ouvrir(this.choisi()!.id));
  }
}
