import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { map, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { Analyse, CRITERES, Critere, Exercice, NOM_CRITERE } from '../../core/modeles';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';
import { Messages, PageBase } from '../../shared/page';

// Le feedback d'un enregistrement (MS-IA). L'apprenant le lit, le formateur écoute et valide la note.
// Deux adresses : /analyses/:id et /enregistrements/:enregistrementId (liens des notifications)
@Component({
  selector: 'app-analyse',
  imports: [DatePipe, FormsModule, RouterLink, Messages],
  template: `
    <h1>Résultat</h1>
    <p class="sous-titre">La note de l'IA est indicative : le formateur peut la corriger.</p>
    <app-messages [erreur]="erreur()" [succes]="succes()" />

    @if (analyse(); as a) {
      @if (a.statut === 'EN_COURS') { <div class="alerte info">Analyse en cours...</div> }
      @if (a.statut === 'ECHEC') {
        <div class="alerte erreur">L'analyse a échoué : {{ a.raisonEchec }}</div>
        <button class="btn" type="button" (click)="relancer(a.id)" [disabled]="enCours()">Relancer l'analyse</button>
      }
      <div class="carte espace">
        @if (son()) { <audio controls [src]="son()"></audio> }
        @else { <button class="btn secondaire" type="button" (click)="ecouter(a.enregistrementId)">Écouter l'enregistrement</button> }
      </div>

      @if (a.horsSujet) { <div class="alerte erreur">Hors sujet : la note est limitée à 40, même si la voix est bonne.</div> }
      @if (notes(); as n) {
        <div class="grille-2">
          <div class="carte">
            <h2>{{ n.global }} / 100 <span class="badge">{{ n.niveauEstime }}</span>
              @if (a.validation) { <span class="badge vert">Validé par le formateur</span> }
            </h2>
            @for (c of criteres; track c) {
              <div class="barre">
                <span>{{ nom[c] }}</span>
                <progress max="100" [value]="n[c] ?? 0"></progress>
                <strong>{{ n[c] ?? 'non évalué' }}</strong>
              </div>
            }
            @if (a.validation; as v) {
              <p class="alerte succes espace">{{ v.commentaire || 'Note confirmée.' }}
                <br /><small>{{ v.dateValidation | date: 'dd/MM/yyyy HH:mm' }}, note de l'IA : {{ a.scores?.global }}</small></p>
            }
          </div>
          <div class="carte">
            <h2>Feedback</h2>
            <p>{{ a.feedback?.texteRedige }}</p>
            @for (g of groupes(a); track g.titre) {
              <h3>{{ g.titre }}</h3>
              <ul>@for (p of g.phrases; track $index) { <li>{{ p }}</li> }</ul>
            }
          </div>
        </div>
        <div class="carte">
          <h2>Ce que l'IA a entendu</h2>
          <p>@for (m of a.mots; track $index) {<span [class.doute]="m.scorePrononciation < 60" [title]="m.scorePrononciation + ' / 100'">{{ m.mot }} </span>}</p>
          <small>En rouge : les mots mal reconnus. {{ a.motsParMinute }} mots par minute, {{ a.nbPauses }} pause(s).</small>
          @for (e of a.erreurs; track $index) {
            <p class="alerte erreur espace"><s>{{ e.extrait }}</s> → <strong>{{ e.correction || '?' }}</strong> : {{ e.explication }}</p>
          }
        </div>

        @if (moi.estFormateur()) {
          <div class="carte">
            <h2>Valider ou corriger la note</h2>
            <p class="sous-titre">Un critère laissé vide garde la note de l'IA.</p>
            <form (ngSubmit)="valider(a.id)">
              <div class="ligne">
                @for (c of criteres; track c) {
                  <div class="champ"><label [for]="c">{{ nom[c] }}</label>
                    <input [id]="c" [name]="c" type="number" min="0" max="100" [(ngModel)]="corrections[c]" [placeholder]="n[c] ?? ''" /></div>
                }
              </div>
              <div class="champ"><label for="com">Commentaire</label><input id="com" name="com" [(ngModel)]="commentaire" maxlength="1000" /></div>
              <button class="btn" type="submit" [disabled]="enCours()">Valider</button>
            </form>
          </div>
        } @else {
          <div class="carte">
            <h2>Pour progresser : {{ nom[plusFaible()] }}</h2>
            @for (e of exercices(); track e.id) {
              <p><a routerLink="/entrainement" [queryParams]="{ sujet: e.sujet.id }">{{ e.titre }}</a> ({{ e.sujet.titre }})</p>
            } @empty { <p class="vide">Aucun exercice proposé par un formateur sur ce critère pour l'instant.</p> }
            <a class="btn" routerLink="/entrainement" [queryParams]="{ sujet: a.sujetId }">Recommencer ce sujet</a>
          </div>
        }
      }
    }
  `,
})
export class AnalysePage extends PageBase implements OnInit {
  readonly id = input<string>();
  readonly enregistrementId = input<string>();
  private readonly api = inject(ApiService);
  protected readonly moi = inject(UtilisateurDevService);
  protected readonly criteres = CRITERES;
  protected readonly nom = NOM_CRITERE;

  protected readonly analyse = signal<Analyse | null>(null);
  protected readonly son = signal('');
  protected readonly exercices = signal<Exercice[]>([]);
  protected corrections: Partial<Record<Critere, number | null>> = {};
  protected commentaire = '';

  // la note du formateur remplace celle de l'IA dès qu'elle existe
  protected readonly notes = computed(() => this.analyse()?.validation?.scoresAjustes ?? this.analyse()?.scores ?? null);
  protected readonly plusFaible = computed(() => {
    const n = this.notes()!;
    return [...CRITERES].sort((a, b) => (n[a] ?? 101) - (n[b] ?? 101))[0];
  });

  ngOnInit(): void {
    const id = this.id();
    this.faire(
      id ? this.api.analyse(id) : this.api.analyses({ enregistrementId: this.enregistrementId() }).pipe(map(([a]) => a)),
      (a) => {
        if (!a) return this.erreur.set("Pas encore d'analyse : elle arrive dès que MS-IA est disponible.");
        this.afficher(a);
        if (a.statut === 'EN_COURS') this.faire(this.api.attendreAnalyse(a.enregistrementId), (f) => this.afficher(f!));
      },
    );
  }

  private afficher(a: Analyse): void {
    this.analyse.set(a);
    if (!this.notes() || this.moi.estFormateur()) return;
    this.api.exercicesRecommandes(this.plusFaible(), a.niveau).subscribe({
      next: (e) => this.exercices.set(e),
      error: () => {}, // MS2 arrêté : le feedback reste lisible
    });
  }

  ecouter(enregistrementId: number): void {
    this.faire(this.api.audio(enregistrementId), (adresse) => this.son.set(adresse));
  }

  relancer(id: string): void {
    this.faire(
      this.api.relancer(id).pipe(switchMap((a) => this.api.attendreAnalyse(a.enregistrementId))),
      (a) => this.afficher(a!),
      'Analyse refaite.',
    );
  }

  protected groupes(a: Analyse): { titre: string; phrases: string[] }[] {
    return [
      { titre: 'Points forts', phrases: a.feedback?.pointsForts ?? [] },
      { titre: 'À travailler', phrases: a.feedback?.axesDeTravail ?? [] },
      { titre: 'Phrases corrigées', phrases: a.feedback?.reformulations ?? [] },
    ].filter((g) => g.phrases.length);
  }

  valider(id: string): void {
    const notes = Object.fromEntries(Object.entries(this.corrections).filter(([, v]) => v !== null && v !== undefined));
    this.faire(this.api.valider(id, { ...notes, commentaire: this.commentaire }), (a) => {
      this.analyse.set(a);
      this.corrections = {};
    }, "Note validée. L'apprenant est prévenu.");
  }
}
