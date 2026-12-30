import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { messageErreur } from '../../core/message-erreur';
import {
  EtablissementResponse,
  GroupeResponse,
  LANGUES,
  Langue,
  MembreResponse,
  NIVEAUX,
  NOM_LANGUE,
  NiveauCecrl,
  ProfilResponse,
} from '../../core/models';
import { ProfilApiService } from '../../core/profil-api.service';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';

// Page "Groupes" (FORMATEUR, ADMIN) :
// GET /api/groupes?formateurId=&membreId=, POST /api/groupes (ADMIN),
// GET/POST /api/groupes/{id}/membres, DELETE /api/groupes/{id}/membres/{profilId}.
@Component({
  selector: 'app-groupes',
  imports: [FormsModule, ReactiveFormsModule],
  templateUrl: './groupes.html',
  styleUrl: './groupes.css',
})
export class Groupes implements OnInit {
  private readonly api = inject(ProfilApiService);
  private readonly fb = inject(FormBuilder);
  protected readonly moi = inject(UtilisateurDevService);

  protected readonly langues = LANGUES;
  protected readonly niveaux = NIVEAUX;
  protected readonly nomLangue = NOM_LANGUE;

  protected readonly autorise = computed(() => this.moi.estAdmin() || this.moi.estFormateur());
  // apprenant : vue "Mes groupes" en lecture seule
  protected readonly mesGroupes = signal<GroupeResponse[] | null>(null);

  // listes pour choisir par nom, sans taper d'identifiant
  protected readonly formateurs = signal<ProfilResponse[]>([]);
  protected readonly apprenants = signal<ProfilResponse[]>([]);
  protected readonly etablissements = signal<EtablissementResponse[]>([]);

  // recherche
  protected filtreFormateur = '';
  protected filtreMembre = '';
  protected readonly groupes = signal<GroupeResponse[]>([]);
  protected readonly recherche = signal(false);

  // groupe choisi + membres
  protected readonly groupeChoisi = signal<GroupeResponse | null>(null);
  protected readonly membres = signal<MembreResponse[]>([]);
  protected nouveauMembre = '';

  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly succes = signal<string | null>(null);

  // création d'un groupe (ADMIN)
  protected readonly formGroupe = this.fb.nonNullable.group({
    nom: ['', [Validators.required, Validators.maxLength(80)]],
    langue: ['EN' as Langue, Validators.required],
    niveau: ['B2' as NiveauCecrl, Validators.required],
    formateurId: ['', Validators.required],
    etablissementId: [null as number | null, Validators.required],
  });

  ngOnInit(): void {
    if (!this.autorise()) {
      // un apprenant voit les groupes dont il est membre (GET /api/groupes?membreId=<son id>)
      this.api.rechercherGroupes(undefined, this.moi.utilisateur().id).subscribe({
        next: (g) => this.mesGroupes.set(g),
        error: (e) => this.echec(e),
      });
      return;
    }
    this.api.listerProfils('FORMATEUR').subscribe({ next: (l) => this.formateurs.set(l), error: (e) => this.echec(e) });
    this.api.listerProfils('APPRENANT').subscribe({ next: (l) => this.apprenants.set(l), error: (e) => this.echec(e) });
    this.api.listerEtablissements().subscribe({ next: (l) => this.etablissements.set(l), error: (e) => this.echec(e) });
    // un formateur voit directement ses groupes
    if (this.moi.estFormateur()) {
      this.filtreFormateur = this.moi.utilisateur().id;
      this.chercher();
    }
  }

  chercher(): void {
    this.reinitialiserMessages();
    if (!this.filtreFormateur.trim() && !this.filtreMembre.trim()) {
      this.erreur.set('Indique au moins un filtre : formateur ou membre.');
      return;
    }
    this.enCours.set(true);
    this.api.rechercherGroupes(this.filtreFormateur.trim(), this.filtreMembre.trim()).subscribe({
      next: (g) => {
        this.groupes.set(g);
        this.recherche.set(true);
        this.groupeChoisi.set(null);
        this.enCours.set(false);
      },
      error: (e) => this.echec(e),
    });
  }

  choisir(g: GroupeResponse): void {
    this.reinitialiserMessages();
    this.groupeChoisi.set(g);
    this.membres.set([]);
    this.api.membres(g.id).subscribe({
      next: (m) => this.membres.set(m),
      error: (e) => this.echec(e),
    });
  }

  ajouterMembre(): void {
    const g = this.groupeChoisi();
    const id = this.nouveauMembre.trim();
    if (!g || !id) return;
    this.reinitialiserMessages();
    this.enCours.set(true);
    this.api.ajouterMembre(g.id, id).subscribe({
      next: (maj) => {
        this.nouveauMembre = '';
        this.succes.set('Apprenant ajouté au groupe.');
        this.majGroupe(maj);
        this.enCours.set(false);
      },
      error: (e) => this.echec(e),
    });
  }

  retirerMembre(m: MembreResponse): void {
    const g = this.groupeChoisi();
    if (!g) return;
    this.reinitialiserMessages();
    this.enCours.set(true);
    this.api.retirerMembre(g.id, m.id).subscribe({
      next: () => {
        this.succes.set(`${m.prenom} ${m.nom} a été retiré·e du groupe.`);
        this.majGroupe({ ...g, nombreMembres: g.nombreMembres - 1 });
        this.enCours.set(false);
      },
      error: (e) => this.echec(e),
    });
  }

  creerGroupe(): void {
    if (this.formGroupe.invalid) return;
    this.reinitialiserMessages();
    this.enCours.set(true);
    const v = this.formGroupe.getRawValue();
    this.api
      .creerGroupe({ ...v, formateurId: v.formateurId.trim(), etablissementId: Number(v.etablissementId) })
      .subscribe({
        next: (g) => {
          this.succes.set(`Groupe « ${g.nom} » créé (id ${g.id}).`);
          this.formGroupe.reset({ langue: 'EN', niveau: 'B2' });
          // on affiche directement les groupes de ce formateur
          this.filtreFormateur = g.formateurId;
          this.filtreMembre = '';
          this.enCours.set(false);
          this.chercher();
          this.succes.set(`Groupe « ${g.nom} » créé (id ${g.id}).`);
        },
        error: (e) => this.echec(e),
      });
  }

  protected nomFormateur(id: string): string {
    const f = this.formateurs().find((x) => x.id === id);
    return f ? `${f.prenom} ${f.nom}` : id;
  }

  protected nomEtablissement(id: number): string {
    return this.etablissements().find((x) => x.id === id)?.nom ?? `#${id}`;
  }

  // recharge les membres et met à jour le compteur dans la liste
  private majGroupe(maj: GroupeResponse): void {
    this.groupes.update((liste) => liste.map((x) => (x.id === maj.id ? maj : x)));
    this.groupeChoisi.set(maj);
    this.api.membres(maj.id).subscribe({ next: (m) => this.membres.set(m) });
  }

  private echec(e: unknown): void {
    this.erreur.set(messageErreur(e));
    this.enCours.set(false);
  }

  private reinitialiserMessages(): void {
    this.erreur.set(null);
    this.succes.set(null);
  }
}
