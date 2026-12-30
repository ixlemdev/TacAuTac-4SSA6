import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { Enregistrement, Seance } from '../../core/modeles';
import { Messages, PageBase } from '../../shared/page';

// Mes séances et mes enregistrements (MS3).
@Component({
  selector: 'app-seances',
  imports: [DatePipe, RouterLink, Messages],
  template: `
    <h1>Mes séances</h1>
    <p class="sous-titre">Clique sur une séance pour voir ses enregistrements.</p>
    <app-messages [erreur]="erreur()" [succes]="succes()" />
    <div class="carte">
      <table>
        <thead><tr><th>Séance</th><th>Date</th><th>Sujet</th><th>Type</th><th>Statut</th><th></th></tr></thead>
        <tbody>
          @for (s of seances(); track s.id) {
            <tr class="cliquable" [class.choisi]="choisie() === s.id" (click)="choisir(s.id)">
              <td>#{{ s.id }}</td>
              <td>{{ s.dateDebut | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ titres()[s.sujetId] || 'Sujet ' + s.sujetId }} <span class="badge">{{ s.langue }} {{ s.niveau }}</span></td>
              <td>{{ s.contexte === 'EXAMEN' ? 'Épreuve' : 'Entraînement' }}</td>
              <td><span class="badge gris">{{ s.statut }}</span></td>
              <td>
                @if (s.statut === 'EN_COURS') {
                  <button class="btn petit secondaire" type="button" (click)="terminer(s.id); $event.stopPropagation()">Terminer</button>
                }
                <button class="btn petit danger" type="button" (click)="supprimer(s.id); $event.stopPropagation()">Supprimer</button>
              </td>
            </tr>
          } @empty { <tr><td colspan="6" class="vide">Pas encore de séance. Va sur « S'entraîner ».</td></tr> }
        </tbody>
      </table>
    </div>

    @if (choisie(); as id) {
      <div class="carte">
        <h2>Enregistrements de la séance #{{ id }}</h2>
        <table>
          <tbody>
            @for (e of enregistrements(); track e.id) {
              <tr>
                <td>#{{ e.id }}</td>
                <td>{{ e.dureeSec }} s</td>
                <td><span class="badge" [class.vert]="e.statutAnalyse === 'TERMINEE'" [class.gris]="e.statutAnalyse !== 'TERMINEE'">{{ e.statutAnalyse }}</span></td>
                <td><strong>{{ e.scoreGlobal ?? '' }}</strong></td>
                <td>
                  <a class="btn petit" [routerLink]="['/enregistrements', e.id]">Résultat</a>
                  <button class="btn petit danger" type="button" (click)="supprimerSon(e.id)">Supprimer</button>
                </td>
              </tr>
            } @empty { <tr><td class="vide">Aucun enregistrement.</td></tr> }
          </tbody>
        </table>
      </div>
    }
  `,
})
export class Seances extends PageBase implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly seances = signal<Seance[]>([]);
  protected readonly titres = signal<Record<number, string>>({});
  protected readonly choisie = signal<number | null>(null);
  protected readonly enregistrements = signal<Enregistrement[]>([]);

  ngOnInit(): void {
    this.api.sujets({}).subscribe({
      next: (l) => this.titres.set(Object.fromEntries(l.map((s) => [s.id, s.titre]))),
      error: () => {}, // MS2 arrêté : on affiche le numéro du sujet
    });
    this.charger();
  }

  private charger(): void {
    this.faire(this.api.seances({ size: 50, sort: 'id,desc' }), (s) => this.seances.set(s));
  }

  choisir(id: number): void {
    this.faire(this.api.enregistrements(id), (e) => {
      this.choisie.set(id);
      this.enregistrements.set(e);
    });
  }

  terminer(id: number): void {
    this.faire(this.api.terminerSeance(id), () => this.charger(), 'Séance terminée.');
  }

  supprimer(id: number): void {
    if (!confirm(`Supprimer la séance ${id}, ses enregistrements et leurs analyses ?`)) return;
    this.faire(this.api.supprimerSeance(id), () => {
      this.choisie.set(null);
      this.charger();
    }, 'Séance supprimée.');
  }

  supprimerSon(id: number): void {
    if (!confirm('Supprimer cet enregistrement et son analyse ?')) return;
    this.faire(this.api.supprimerEnregistrement(id), () => this.choisir(this.choisie()!), 'Enregistrement supprimé.');
  }
}
