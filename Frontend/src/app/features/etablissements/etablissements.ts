import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { messageErreur } from '../../core/message-erreur';
import { EtablissementResponse, GroupeResponse, NOM_LANGUE } from '../../core/models';
import { ProfilApiService } from '../../core/profil-api.service';
import { UtilisateurDevService } from '../../core/utilisateur-dev.service';

const CLE = 'tacautac.etablissementsConnus';

// Page "Établissements" : POST /api/etablissements (ADMIN), GET /api/etablissements/{id}/groupes (FORMATEUR, ADMIN).
// Le contrat n'a pas de GET qui liste tous les établissements : on garde dans le navigateur
// ceux créés ou consultés ici, pour les retrouver facilement.
@Component({
  selector: 'app-etablissements',
  imports: [FormsModule, ReactiveFormsModule],
  templateUrl: './etablissements.html',
  styleUrl: './etablissements.css',
})
export class Etablissements {
  private readonly api = inject(ProfilApiService);
  private readonly fb = inject(FormBuilder);
  protected readonly moi = inject(UtilisateurDevService);
  protected readonly nomLangue = NOM_LANGUE;

  protected readonly autorise = computed(() => this.moi.estAdmin() || this.moi.estFormateur());
  protected readonly connus = signal<EtablissementResponse[]>(this.lireConnus());
  protected readonly choisi = signal<number | null>(null);
  protected readonly groupes = signal<GroupeResponse[] | null>(null);
  protected idRecherche: number | null = null;

  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly succes = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    nom: ['', [Validators.required, Validators.maxLength(120)]],
    ville: ['', [Validators.required, Validators.maxLength(80)]],
  });

  creer(): void {
    if (this.form.invalid) return;
    this.messages();
    this.enCours.set(true);
    const v = this.form.getRawValue();
    this.api.creerEtablissement({ nom: v.nom.trim(), ville: v.ville.trim() }).subscribe({
      next: (e) => {
        this.memoriser(e);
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
        // établissement trouvé : on l'ajoute à la liste s'il n'y est pas
        if (!this.connus().some((x) => x.id === Number(id))) {
          this.memoriser({ id: Number(id), nom: `Établissement #${id}`, ville: '' });
        }
        this.enCours.set(false);
      },
      error: (e) => this.echec(e),
    });
  }

  oublier(id: number): void {
    this.connus.update((l) => l.filter((x) => x.id !== id));
    localStorage.setItem(CLE, JSON.stringify(this.connus()));
    if (this.choisi() === id) {
      this.choisi.set(null);
      this.groupes.set(null);
    }
  }

  private memoriser(e: EtablissementResponse): void {
    this.connus.update((l) => [...l.filter((x) => x.id !== e.id), e].sort((a, b) => a.id - b.id));
    localStorage.setItem(CLE, JSON.stringify(this.connus()));
  }

  private lireConnus(): EtablissementResponse[] {
    try {
      return JSON.parse(localStorage.getItem(CLE) ?? '[]') as EtablissementResponse[];
    } catch {
      return [];
    }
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
