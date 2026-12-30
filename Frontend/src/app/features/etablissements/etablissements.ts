import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { messageErreur } from '../../core/message-erreur';
import { EtablissementResponse, GroupeResponse, NOM_LANGUE } from '../../core/models';
import { ProfilApiService } from '../../core/profil-api.service';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';

// Page "Établissements" : POST /api/etablissements (ADMIN), GET /api/etablissements/{id}/groupes (FORMATEUR, ADMIN).
// La liste vient de GET /api/etablissements.
@Component({
  selector: 'app-etablissements',
  imports: [ReactiveFormsModule],
  templateUrl: './etablissements.html',
  styleUrl: './etablissements.css',
})
export class Etablissements implements OnInit {
  private readonly api = inject(ProfilApiService);
  private readonly fb = inject(FormBuilder);
  protected readonly moi = inject(UtilisateurDevService);
  protected readonly nomLangue = NOM_LANGUE;

  protected readonly autorise = computed(() => this.moi.estAdmin() || this.moi.estFormateur());
  protected readonly connus = signal<EtablissementResponse[]>([]);
  protected readonly choisi = signal<number | null>(null);
  protected readonly groupes = signal<GroupeResponse[] | null>(null);

  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly succes = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    nom: ['', [Validators.required, Validators.maxLength(120)]],
    ville: ['', [Validators.required, Validators.maxLength(80)]],
  });

  ngOnInit(): void {
    if (this.autorise()) this.charger();
  }

  private charger(): void {
    this.api.listerEtablissements().subscribe({ next: (l) => this.connus.set(l), error: (e) => this.echec(e) });
  }

  creer(): void {
    if (this.form.invalid) return;
    this.messages();
    this.enCours.set(true);
    const v = this.form.getRawValue();
    this.api.creerEtablissement({ nom: v.nom.trim(), ville: v.ville.trim() }).subscribe({
      next: (e) => {
        this.charger();
        this.form.reset();
        this.succes.set(`Établissement « ${e.nom} » créé (id ${e.id}).`);
        this.enCours.set(false);
      },
      error: (e) => this.echec(e),
    });
  }

  voirGroupes(id: number | null): void {
    if (id == null || Number.isNaN(Number(id))) return;
    this.messages();
    this.enCours.set(true);
    this.choisi.set(Number(id));
    this.groupes.set(null);
    this.api.groupesEtablissement(Number(id)).subscribe({
      next: (g) => {
        this.groupes.set(g);
        this.enCours.set(false);
      },
      error: (e) => this.echec(e),
    });
  }

  private echec(e: unknown): void {
    this.erreur.set(messageErreur(e));
    this.enCours.set(false);
  }

  private messages(): void {
    this.erreur.set(null);
    this.succes.set(null);
  }
}
