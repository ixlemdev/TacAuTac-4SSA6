import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { messageErreur } from '../../core/message-erreur';
import { LANGUES, NIVEAUX, NOM_LANGUE, Langue, NiveauCecrl, ProfilResponse } from '../../core/models';
import { ProfilApiService } from '../../core/profil-api.service';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';

// Page "Mon profil" : GET /api/profils/me, POST /api/profils (1re connexion),
// PUT /api/profils/{id} et PATCH /api/profils/{id}/consentement.
@Component({
  selector: 'app-mon-profil',
  imports: [ReactiveFormsModule, DatePipe, NgTemplateOutlet],
  templateUrl: './mon-profil.html',
  styleUrl: './mon-profil.css',
})
export class MonProfil implements OnInit {
  private readonly api = inject(ProfilApiService);
  private readonly fb = inject(FormBuilder);
  protected readonly moi = inject(UtilisateurDevService);

  protected readonly langues = LANGUES;
  protected readonly niveaux = NIVEAUX;
  protected readonly nomLangue = NOM_LANGUE;

  protected readonly profil = signal<ProfilResponse | null>(null);
  protected readonly chargement = signal(true);
  protected readonly pasDeProfil = signal(false); // 404 : il faut créer le profil
  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly succes = signal<string | null>(null);

  // même formulaire pour la création et la modification (mêmes champs dans le contrat)
  protected readonly form = this.fb.nonNullable.group({
    langueCible: ['EN' as Langue, Validators.required],
    niveauCible: ['B2' as NiveauCecrl, Validators.required],
    certificationVisee: ['', Validators.maxLength(60)],
  });

  ngOnInit(): void {
    // l'administrateur n'apprend pas et n'a pas de groupe : aucun profil à créer
    if (!this.moi.estApprenant() && !this.moi.estFormateur()) {
      this.chargement.set(false);
      return;
    }
    this.charger();
  }

  charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.api.moi().subscribe({
      next: (p) => {
        this.afficher(p);
        this.chargement.set(false);
      },
      error: (e) => {
        this.chargement.set(false);
        if (e instanceof HttpErrorResponse && e.status === 404) {
          this.pasDeProfil.set(true);
        } else {
          this.erreur.set(messageErreur(e));
        }
      },
    });
  }

  // le formateur ne remplit pas le formulaire : MS1 exige une langue et un niveau, il reçoit les valeurs par défaut
  creer(): void {
    if (this.form.invalid) return;
    this.envoyer(this.api.creerProfil(this.corps()), 'Profil créé. Bienvenue !');
  }

  enregistrer(): void {
    const p = this.profil();
    if (!p || this.form.invalid) return;
    this.envoyer(this.api.modifierProfil(p.id, this.corps()), 'Modifications enregistrées.');
  }

  annuler(): void {
    const p = this.profil();
    if (p) this.remplirFormulaire(p);
  }

  basculerConsentement(): void {
    const p = this.profil();
    if (!p) return;
    const nouveau = !p.consentementVocal;
    this.envoyer(
      this.api.changerConsentement(p.id, nouveau),
      nouveau ? 'Consentement vocal donné.' : 'Consentement vocal retiré.',
    );
  }

  initiales(p: { prenom?: string; nom?: string }): string {
    return ((p.prenom?.[0] ?? '') + (p.nom?.[0] ?? '')).toUpperCase() || '?';
  }

  private corps() {
    const v = this.form.getRawValue();
    return {
      langueCible: v.langueCible,
      niveauCible: v.niveauCible,
      certificationVisee: v.certificationVisee.trim() || null,
    };
  }

  private envoyer(appel: ReturnType<ProfilApiService['moi']>, message: string): void {
    this.enCours.set(true);
    this.erreur.set(null);
    this.succes.set(null);
    appel.subscribe({
      next: (p) => {
        this.afficher(p);
        this.succes.set(message);
        this.enCours.set(false);
      },
      error: (e) => {
        this.erreur.set(messageErreur(e));
        this.enCours.set(false);
      },
    });
  }

  private afficher(p: ProfilResponse): void {
    this.profil.set(p);
    this.pasDeProfil.set(false);
    this.remplirFormulaire(p);
  }

  private remplirFormulaire(p: ProfilResponse): void {
    this.form.reset({
      langueCible: p.langueCible,
      niveauCible: p.niveauCible,
      certificationVisee: p.certificationVisee ?? '',
    });
  }
}
