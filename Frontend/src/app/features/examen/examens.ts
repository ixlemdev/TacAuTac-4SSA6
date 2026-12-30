import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { Examen, Sujet } from '../../core/modeles';
import { Messages, PageBase } from '../../shared/page';

// Épreuves blanches de l'apprenant (MS4).
@Component({
  selector: 'app-examens',
  imports: [DatePipe, Messages],
  template: `
    <h1>Examen blanc</h1>
    <p class="sous-titre">Deux prises de parole, une note sur 25, et une attestation si le niveau est atteint.</p>
    <app-messages [erreur]="erreur()" />
    <div class="carte">
      <h2>Commencer une épreuve</h2>
      <div class="ligne">
        @for (c of choix(); track c.id) {
          <button class="btn secondaire" type="button" (click)="commencer(c)" [disabled]="enCours()">{{ c.certification }} {{ c.niveau }} ({{ c.langue }})</button>
        } @empty { <p class="vide">Aucun sujet de certification disponible.</p> }
      </div>
    </div>
    <div class="carte">
      <h2>Mes épreuves</h2>
      <table>
        <tbody>
          @for (e of examens(); track e.id) {
            <tr class="cliquable" (click)="ouvrir(e.id)">
              <td>#{{ e.id }}</td><td><strong>{{ e.certification }} {{ e.niveauVise }}</strong></td>
              <td><span class="badge gris">{{ e.statut }}</span></td>
              <td>@if (e.noteEstimee !== null) { {{ e.noteEstimee }} / 25 }</td>
              <td>{{ e.dateFin | date: 'dd/MM/yyyy HH:mm' }}</td>
            </tr>
          } @empty { <tr><td class="vide">Aucune épreuve.</td></tr> }
        </tbody>
      </table>
    </div>
  `,
})
export class Examens extends PageBase implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  protected readonly choix = signal<Sujet[]>([]);
  protected readonly examens = signal<Examen[]>([]);

  ngOnInit(): void {
    // on propose seulement les épreuves pour lesquelles MS2 a un sujet
    this.faire(this.api.sujets({}), (l) => {
      const vus = new Map(l.filter((s) => s.certification).map((s) => [`${s.certification} ${s.langue} ${s.niveau}`, s]));
      this.choix.set([...vus.values()]);
    });
    this.faire(this.api.examens(), (e) => this.examens.set(e));
  }

  commencer(s: Sujet): void {
    this.faire(this.api.creerExamen({ certification: s.certification!, langue: s.langue, niveauVise: s.niveau }), (r) => this.ouvrir(r.examen.id));
  }

  ouvrir(id: number): void {
    void this.router.navigate(['/examens', id]);
  }
}
