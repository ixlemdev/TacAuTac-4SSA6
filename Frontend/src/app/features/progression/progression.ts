import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { Analyse, LigneHistorique, NOM_CRITERE, Suivi } from '../../core/modeles';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';
import { Messages, PageBase } from '../../shared/page';

// Niveau estimé, moyennes et historique (MS5). /progression = moi, /progression/:apprenantId = un apprenant de mon groupe.
@Component({
  selector: 'app-progression',
  imports: [DatePipe, RouterLink, Messages],
  template: `
    <h1>{{ apprenantId() ? "Progression de l'apprenant" : 'Ma progression' }}</h1>
    <p class="sous-titre">Calculée à partir de chaque enregistrement analysé.</p>
    <app-messages [erreur]="erreur()" />

    @if (suivi(); as s) {
      <div class="grille-2">
        <div class="carte">
          <h2>Niveau estimé : {{ s.niveauEstime ?? 'pas encore' }}</h2>
          <p>Niveau visé : <span class="badge">{{ s.niveauCible }}</span></p>
          <p>{{ s.nbSeances }} enregistrement(s) noté(s), dernière activité le {{ s.derniereActivite | date: 'dd/MM/yyyy HH:mm' }}</p>
        </div>
        <div class="carte">
          <h2>Moyenne par critère</h2>
          @for (m of moyennes(); track m.nom) {
            <div class="barre"><span>{{ m.nom }}</span><progress max="100" [value]="m.valeur"></progress><strong>{{ m.valeur }}</strong></div>
          }
        </div>
      </div>
    } @else if (charge()) {
      <div class="carte vide">Aucun enregistrement noté pour l'instant.</div>
    }

    <div class="carte">
      <h2>Historique</h2>
      <table>
        <thead><tr><th>Date</th><th>Source</th><th>Note</th><th></th><th></th></tr></thead>
        <tbody>
          @for (h of historique(); track h.id) {
            <tr>
              <td>{{ h.date | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ h.source }}</td>
              <td><strong>{{ h.scoreGlobal }}</strong></td>
              <td>@if (h.valideParFormateur) { <span class="badge vert">validée</span> }</td>
              <td>@if (h.analyseId) { <a [routerLink]="['/analyses', h.analyseId]">Voir</a> }</td>
            </tr>
          } @empty { <tr><td colspan="5" class="vide">Rien à afficher.</td></tr> }
        </tbody>
      </table>
    </div>

    @if (apprenantId()) {
      <div class="carte">
        <h2>Enregistrements à valider</h2>
        @for (a of aValider(); track a.id) {
          <p><a [routerLink]="['/analyses', a.id]">Enregistrement #{{ a.enregistrementId }}</a>, note de l'IA {{ a.scores?.global }}, {{ a.dateAnalyse | date: 'dd/MM/yyyy HH:mm' }}</p>
        } @empty { <p class="vide">Tout est validé.</p> }
      </div>
    }
  `,
})
export class Progression extends PageBase implements OnInit {
  readonly apprenantId = input<string>();
  private readonly api = inject(ApiService);
  private readonly moi = inject(UtilisateurDevService);
  protected readonly charge = signal(false);
  protected readonly suivi = signal<Suivi | null>(null);
  protected readonly historique = signal<LigneHistorique[]>([]);
  protected readonly aValider = signal<Analyse[]>([]);
  protected readonly moyennes = computed(() =>
    Object.entries(this.suivi()?.moyennesParCritere ?? {}).map(([critere, valeur]) => ({
      nom: (NOM_CRITERE as Record<string, string>)[critere.toLowerCase()] ?? critere,
      valeur: Math.round(valeur * 10) / 10,
    })),
  );

  ngOnInit(): void {
    const id = this.apprenantId() ?? this.moi.utilisateur().id;
    this.faire(this.api.suivi(id), (s) => {
      this.suivi.set(s);
      this.charge.set(true);
      if (s) this.faire(this.api.historique(id), (h) => this.historique.set(h));
    });
    if (this.apprenantId()) {
      this.faire(this.api.analyses({ apprenantId: id }), (l) =>
        this.aValider.set(l.filter((a) => a.statut === 'TERMINEE' && !a.validation)));
    }
  }
}
