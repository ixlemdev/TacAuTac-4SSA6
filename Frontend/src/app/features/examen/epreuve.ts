import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { finalize, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { Bilan, DetailExamen, Sujet } from '../../core/modeles';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';
import { Enregistreur, SonPret } from '../../shared/enregistreur';
import { Messages, PageBase } from '../../shared/page';

// Une épreuve : préparation, monologue, interaction, analyse, bilan, attestation.
@Component({
  selector: 'app-epreuve',
  imports: [RouterLink, Enregistreur, Messages],
  template: `
    <app-messages [erreur]="erreur()" [succes]="succes()" />
    @if (detail(); as d) {
      <h1>{{ d.examen.certification }} {{ d.examen.niveauVise }} <span class="badge gris">{{ d.examen.statut }}</span></h1>
      <p class="sous-titre">Épreuve #{{ d.examen.id }}</p>
      @if (sujet(); as s) { <div class="carte"><h2>{{ s.titre }}</h2><p>{{ s.consigne }}</p>
        @if (d.examen.statut === 'PASSAGE' && partie() === 'INTERACTION') { <p><strong>Réponds maintenant à cette question :</strong> {{ s.relances?.[0]?.texte ?? questionParDefaut }}</p> }
      </div> }

      @if (moi.utilisateur().id === d.examen.apprenantId) {
        @if (d.examen.statut === 'PREPARATION') {
          <button class="btn" type="button" (click)="passer()" [disabled]="enCours()">Je suis prêt, commencer</button>
        }
        @if (d.examen.statut === 'PASSAGE') {
          <div class="carte">
            <h2>{{ partie() === 'MONOLOGUE' ? 'Partie 1 : monologue' : 'Partie 2 : interaction' }}</h2>
            @if (attente()) { <p class="alerte info">⏳ {{ attente() }}</p> }
            @else if (partie() === 'MONOLOGUE') { <app-enregistreur [occupe]="enCours()" (envoyer)="monologue($event)" /> }
            @else { <app-enregistreur [occupe]="enCours()" (envoyer)="interaction($event)" /> }
          </div>
        }
      }
      @if (d.examen.statut === 'EN_ANALYSE') { <p class="alerte info">⏳ Les deux parties sont en cours d'analyse...</p> }
      @if (d.examen.statut === 'ECHEC_ANALYSE') { <p class="alerte erreur">Une partie n'a pas pu être analysée. Commence une nouvelle épreuve.</p> }

      @if (bilan(); as b) {
        @if (b.noteSur25 !== null) {
          <div class="carte">
            <h2>{{ b.noteSur25 }} / 25, niveau atteint : {{ b.niveauAtteint ?? 'non atteint' }}</h2>
            @for (p of b.parties; track p.ordre) {
              <div class="barre"><span>{{ p.type }}</span><progress max="100" [value]="p.score ?? 0"></progress>
                <a [routerLink]="['/enregistrements', p.enregistrementId]">{{ p.score }}</a></div>
            }
            @for (c of b.conseils; track $index) { <p>🎯 {{ c }}</p> }
            @if (d.attestation; as a) {
              <button class="btn" type="button" (click)="telecharger(a.id)">📄 Attestation (PDF)</button>
              <a class="btn secondaire" target="_blank" [href]="api.lienVerification(a.codeVerification)">Vérifier l'attestation</a>
              @if (a.statut === 'REVOQUEE') { <span class="badge gris">révoquée</span> }
            } @else { <p class="sous-titre">L'attestation est délivrée par l'administrateur.</p> }
          </div>
        }
      }
    }
  `,
})
export class Epreuve extends PageBase implements OnInit {
  readonly id = input.required<string>();
  protected readonly api = inject(ApiService);
  protected readonly moi = inject(UtilisateurDevService);
  protected readonly detail = signal<DetailExamen | null>(null);
  protected readonly sujet = signal<Sujet | null>(null);
  protected readonly bilan = signal<Bilan | null>(null);
  protected readonly partie = signal<'MONOLOGUE' | 'INTERACTION'>('MONOLOGUE');
  protected readonly attente = signal('');
  protected readonly questionParDefaut = "Défends ton opinion devant quelqu'un qui pense le contraire.";
  private seanceId = 0;
  private monologueId = 0;

  ngOnInit(): void {
    this.charger();
  }

  private charger(): void {
    this.faire(this.api.examen(Number(this.id())), (d) => {
      this.detail.set(d);
      if (!this.sujet()) this.faire(this.api.sujet(d.examen.sujetId), (s) => this.sujet.set(s));
      if (d.examen.statut === 'EN_ANALYSE') this.faire(this.api.attendreBilan(d.examen.id), () => this.charger());
      if (d.examen.statut === 'TERMINE') this.faire(this.api.bilan(d.examen.id), (b) => this.bilan.set(b));
    });
  }

  passer(): void {
    this.faire(this.api.changerExamen(Number(this.id()), { statut: 'PASSAGE' }), () => this.charger());
  }

  monologue({ son, dureeSec }: SonPret): void {
    this.attente.set('Envoi de la partie 1...');
    this.faire(
      this.api.ouvrirSeance(this.detail()!.examen.sujetId, this.detail()!.examen.id).pipe(
        switchMap((s) => {
          this.seanceId = s.id;
          return this.api.deposer(s.id, son, dureeSec);
        }),
        finalize(() => this.attente.set('')),
      ),
      (e) => {
        this.monologueId = e.id;
        this.partie.set('INTERACTION');
      },
    );
  }

  interaction({ son, dureeSec }: SonPret): void {
    this.attente.set('Envoi de la partie 2...');
    this.faire(
      this.api.deposer(this.seanceId, son, dureeSec).pipe(
        switchMap((e) =>
          this.api.changerExamen(Number(this.id()), { statut: 'EN_ANALYSE', monologueId: this.monologueId, interactionId: e.id })),
        finalize(() => this.attente.set('')),
      ),
      () => this.charger(),
    );
  }

  telecharger(id: number): void {
    this.faire(this.api.telechargerAttestation(id));
  }
}
