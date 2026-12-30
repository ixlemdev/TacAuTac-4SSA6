import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { LANGUES, NIVEAUX, NOM_LANGUE } from '../../core/models';
import { Sujet, TYPES_TACHE } from '../../core/modeles';
import { Messages, PageBase } from '../../shared/page';

const VIDE: Partial<Sujet> = { titre: '', langue: 'FR', niveau: 'B2', typeTache: 'MONOLOGUE_SUIVI', certification: '', consigne: '', tempsParoleSec: 60 };

// Le formateur crée, modifie et archive les sujets (MS2).
@Component({
  selector: 'app-sujets',
  imports: [FormsModule, Messages],
  template: `
    <h1>Sujets</h1>
    <p class="sous-titre">Les consignes que les apprenants verront dans « S'entraîner ».</p>
    <app-messages [erreur]="erreur()" [succes]="succes()" />
    <form class="carte" (ngSubmit)="enregistrer()">
      <h2>{{ sujet.id ? 'Modifier le sujet #' + sujet.id : 'Nouveau sujet' }}</h2>
      <div class="champ"><label for="t">Titre</label><input id="t" name="t" [(ngModel)]="sujet.titre" required maxlength="150" /></div>
      <div class="champ"><label for="c">Consigne</label><textarea id="c" name="c" rows="3" [(ngModel)]="sujet.consigne" required maxlength="2000"></textarea></div>
      <div class="ligne">
        <div class="champ"><label for="l">Langue</label><select id="l" name="l" [(ngModel)]="sujet.langue">@for (l of langues; track l) { <option [value]="l">{{ nomLangue[l] }}</option> }</select></div>
        <div class="champ"><label for="n">Niveau</label><select id="n" name="n" [(ngModel)]="sujet.niveau">@for (n of niveaux; track n) { <option [value]="n">{{ n }}</option> }</select></div>
        <div class="champ"><label for="y">Type</label><select id="y" name="y" [(ngModel)]="sujet.typeTache">@for (y of types; track y) { <option [value]="y">{{ y }}</option> }</select></div>
        <div class="champ"><label for="e">Certification</label><input id="e" name="e" [(ngModel)]="sujet.certification" placeholder="ex. DELF" /></div>
        <div class="champ"><label for="p">Temps de parole (s)</label><input id="p" name="p" type="number" min="10" max="60" [(ngModel)]="sujet.tempsParoleSec" /></div>
      </div>
      <div class="champ"><label for="r">Questions de relance (une par ligne)</label><textarea id="r" name="r" rows="2" [(ngModel)]="relances"></textarea></div>
      <button class="btn" type="submit" [disabled]="!sujet.titre || !sujet.consigne || enCours()">Enregistrer</button>
      @if (sujet.id) { <button class="btn secondaire" type="button" (click)="vider()">Annuler</button> }
    </form>
    <div class="carte">
      <table>
        <tbody>
          @for (s of sujets(); track s.id) {
            <tr>
              <td><strong>{{ s.titre }}</strong></td><td><span class="badge">{{ s.langue }} {{ s.niveau }}</span></td><td>{{ s.certification }}</td>
              <td><button class="btn petit secondaire" type="button" (click)="modifier(s.id)">Modifier</button>
                <button class="btn petit danger" type="button" (click)="archiver(s)">Archiver</button></td>
            </tr>
          } @empty { <tr><td class="vide">Aucun sujet.</td></tr> }
        </tbody>
      </table>
    </div>
  `,
})
export class Sujets extends PageBase implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly langues = LANGUES;
  protected readonly niveaux = NIVEAUX;
  protected readonly nomLangue = NOM_LANGUE;
  protected readonly types = TYPES_TACHE;
  protected readonly sujets = signal<Sujet[]>([]);
  protected sujet: Partial<Sujet> = { ...VIDE };
  protected relances = '';

  ngOnInit(): void {
    this.charger();
  }

  private charger(): void {
    this.faire(this.api.sujets({}), (s) => this.sujets.set(s));
  }

  vider(): void {
    this.sujet = { ...VIDE };
    this.relances = '';
  }

  modifier(id: number): void {
    this.faire(this.api.sujet(id), (s) => {
      this.sujet = s;
      this.relances = (s.relances ?? []).map((r) => r.texte).join('\n');
      scrollTo(0, 0);
    });
  }

  enregistrer(): void {
    const relances = this.relances.split('\n').map((t) => t.trim()).filter(Boolean).map((texte, i) => ({ texte, ordre: i + 1 }));
    this.faire(this.api.enregistrerSujet({ ...this.sujet, certification: this.sujet.certification || null, relances }), () => {
      this.vider();
      this.charger();
    }, 'Sujet enregistré.');
  }

  archiver(s: Sujet): void {
    if (!confirm(`Archiver « ${s.titre} » ? Les apprenants ne le verront plus.`)) return;
    this.faire(this.api.archiverSujet(s.id), () => this.charger(), 'Sujet archivé.');
  }
}
