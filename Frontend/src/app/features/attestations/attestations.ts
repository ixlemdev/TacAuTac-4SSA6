import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, of, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { DetailExamen } from '../../core/modeles';
import { Messages, PageBase } from '../../shared/page';

// L'administrateur délivre ou révoque les attestations des épreuves terminées (MS4).
@Component({
  selector: 'app-attestations',
  imports: [DatePipe, RouterLink, Messages],
  template: `
    <h1>Attestations</h1>
    <p class="sous-titre">Les épreuves terminées de tous les apprenants.</p>
    <app-messages [erreur]="erreur()" [succes]="succes()" />
    <div class="carte">
      <table>
        <thead><tr><th>Épreuve</th><th>Date</th><th>Note</th><th>Niveau</th><th>Attestation</th><th></th></tr></thead>
        <tbody>
          @for (d of details(); track d.examen.id) {
            <tr>
              <td><a [routerLink]="['/examens', d.examen.id]">#{{ d.examen.id }} {{ d.examen.certification }} {{ d.examen.niveauVise }}</a></td>
              <td>{{ d.examen.dateFin | date: 'dd/MM/yyyy HH:mm' }}</td><td>{{ d.examen.noteEstimee }} / 25</td><td>{{ d.examen.niveauAtteint ?? '-' }}</td>
              <td>{{ d.attestation?.statut ?? 'aucune' }}</td>
              <td>
                @if (!d.attestation) { <button class="btn petit" type="button" (click)="delivrer(d.examen.id)">Délivrer</button> }
                @else if (d.attestation.statut === 'VALIDE') { <button class="btn petit danger" type="button" (click)="revoquer(d.attestation.id)">Révoquer</button> }
              </td>
            </tr>
          } @empty { <tr><td colspan="6" class="vide">Aucune épreuve terminée.</td></tr> }
        </tbody>
      </table>
    </div>
  `,
})
export class Attestations extends PageBase implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly details = signal<DetailExamen[]>([]);

  ngOnInit(): void {
    this.charger();
  }

  private charger(): void {
    this.faire(
      this.api.examens({ statut: 'TERMINE' }).pipe(switchMap((l) => (l.length ? forkJoin(l.map((e) => this.api.examen(e.id))) : of([])))),
      (d) => this.details.set(d),
    );
  }

  delivrer(examenId: number): void {
    this.faire(this.api.emettreAttestation(examenId), () => this.charger(), 'Attestation délivrée.');
  }

  revoquer(id: number): void {
    if (!confirm('Révoquer cette attestation ? La vérification publique le montrera.')) return;
    this.faire(this.api.revoquerAttestation(id), () => this.charger(), 'Attestation révoquée.');
  }
}
