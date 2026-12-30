import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { LANGUES, NIVEAUX, NOM_LANGUE } from '../../core/models';
import { Sujet } from '../../core/modeles';
import { ProfilApiService } from '../../core/profil-api.service';
import { Enregistreur, SonPret } from '../../shared/enregistreur';
import { Messages, PageBase } from '../../shared/page';

// Choisir un sujet (MS2), parler (MS3), attendre le feedback (MS-IA).
@Component({
  selector: 'app-entrainement',
  imports: [FormsModule, RouterLink, Enregistreur, Messages],
  template: `
    <h1>S'entraîner</h1>
    <p class="sous-titre">1. Choisis un sujet. 2. Parle, 60 secondes au maximum. 3. Lis ton feedback.</p>
    <app-messages [erreur]="erreur()" [succes]="succes()" />
    @if (consentement() === false) {
      <div class="alerte info">Il faut d'abord accepter l'enregistrement de ta voix dans <a routerLink="/profil">Mon profil</a>.</div>
    }

    @if (sujet(); as s) {
      <div class="carte">
        <button class="btn petit secondaire" type="button" (click)="sujet.set(null)" [disabled]="attente()">← Autre sujet</button>
        <h2 class="espace">{{ s.titre }} <span class="badge">{{ s.langue }} {{ s.niveau }}</span></h2>
        <p>{{ s.consigne }}</p>
        @if (s.documentDeclencheur) { <p class="alerte info">{{ s.documentDeclencheur }}</p> }
        @if (s.relances?.length) {
          <p><strong>Questions de relance</strong></p>
          <ul>@for (r of s.relances; track r.id) { <li>{{ r.texte }}</li> }</ul>
        }
        @if (attente()) {
          <p class="alerte info">⏳ {{ attente() }}</p>
        } @else {
          <app-enregistreur [max]="s.tempsParoleSec" [occupe]="enCours()" (envoyer)="envoyer(s, $event)" />
        }
      </div>
    } @else {
      <div class="carte">
        <div class="ligne">
          <div class="champ">
            <label for="l">Langue</label>
            <select id="l" [(ngModel)]="langue" (change)="chercher()">
              @for (l of langues; track l) { <option [value]="l">{{ nomLangue[l] }}</option> }
            </select>
          </div>
          <div class="champ">
            <label for="n">Niveau</label>
            <select id="n" [(ngModel)]="niveau" (change)="chercher()">
              <option value="">Tous</option>
              @for (n of niveaux; track n) { <option [value]="n">{{ n }}</option> }
            </select>
          </div>
        </div>
        <table>
          <tbody>
            @for (s of sujets(); track s.id) {
              <tr>
                <td><strong>{{ s.titre }}</strong></td>
                <td><span class="badge">{{ s.niveau }}</span></td>
                <td>{{ s.certification }}</td>
                <td><button class="btn petit" type="button" (click)="ouvrir(s.id)">Choisir</button></td>
              </tr>
            } @empty { <tr><td class="vide">Aucun sujet pour ce choix.</td></tr> }
          </tbody>
        </table>
      </div>
    }
  `,
})
export class Entrainement extends PageBase implements OnInit {
  private readonly api = inject(ApiService);
  private readonly profils = inject(ProfilApiService);
  private readonly router = inject(Router);
  protected readonly langues = LANGUES;
  protected readonly niveaux = NIVEAUX;
  protected readonly nomLangue = NOM_LANGUE;

  protected langue = 'FR';
  protected niveau = '';
  protected readonly sujets = signal<Sujet[]>([]);
  protected readonly sujet = signal<Sujet | null>(null);
  protected readonly attente = signal('');
  private readonly profil = signal<{ consentementVocal: boolean } | null>(null);
  protected readonly consentement = computed(() => this.profil()?.consentementVocal);

  ngOnInit(): void {
    // un exercice recommandé ouvre directement son sujet : /entrainement?sujet=3
    const demande = new URLSearchParams(location.search).get('sujet');
    if (demande) this.ouvrir(Number(demande));
    this.profils.moi().subscribe({
      next: (p) => {
        this.profil.set(p);
        this.langue = p.langueCible;
        this.chercher();
      },
      error: () => {
        this.profil.set({ consentementVocal: false });
        this.chercher();
      },
    });
  }

  chercher(): void {
    this.faire(this.api.sujets({ langue: this.langue, niveau: this.niveau }), (s) => this.sujets.set(s));
  }

  ouvrir(id: number): void {
    this.faire(this.api.sujet(id), (s) => this.sujet.set(s));
  }

  envoyer(sujet: Sujet, { son, dureeSec }: SonPret): void {
    this.succes.set(null);
    this.attente.set('Envoi, puis analyse de ta voix. Cela prend quelques secondes...');
    this.faire(
      this.api.ouvrirSeance(sujet.id).pipe(
        switchMap((seance) => this.api.deposer(seance.id, son, dureeSec)),
        switchMap((e) => this.api.attendreAnalyse(e.id)),
        // en cas d'erreur, le micro redevient disponible
        finalize(() => this.attente.set('')),
      ),
      (analyse) => void this.router.navigate(['/analyses', analyse!.id]),
    );
  }
}
