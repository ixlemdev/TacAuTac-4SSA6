import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  EtablissementRequest,
  EtablissementResponse,
  GroupeRequest,
  GroupeResponse,
  MembreResponse,
  ProfilCreationRequest,
  ProfilModificationRequest,
  ProfilResponse,
  RoleMetier,
} from './models';

// Un seul service pour tous les endpoints de MS1 (profil-service).
@Injectable({ providedIn: 'root' })
export class ProfilApiService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiUrl + '/api';

  // ---- Profils ----
  listerProfils(role: RoleMetier): Observable<ProfilResponse[]> {
    return this.http.get<ProfilResponse[]>(`${this.api}/profils`, { params: { role } });
  }

  moi(): Observable<ProfilResponse> {
    return this.http.get<ProfilResponse>(`${this.api}/profils/me`);
  }

  creerProfil(requete: ProfilCreationRequest): Observable<ProfilResponse> {
    return this.http.post<ProfilResponse>(`${this.api}/profils`, requete);
  }

  consulterProfil(id: string): Observable<ProfilResponse> {
    return this.http.get<ProfilResponse>(`${this.api}/profils/${encodeURIComponent(id)}`);
  }

  modifierProfil(id: string, requete: ProfilModificationRequest): Observable<ProfilResponse> {
    return this.http.put<ProfilResponse>(`${this.api}/profils/${encodeURIComponent(id)}`, requete);
  }

  changerConsentement(id: string, consentementVocal: boolean): Observable<ProfilResponse> {
    const corps = { consentementVocal };
    return this.http.patch<ProfilResponse>(`${this.api}/profils/${encodeURIComponent(id)}/consentement`, corps);
  }

  // ---- Établissements ----
  listerEtablissements(): Observable<EtablissementResponse[]> {
    return this.http.get<EtablissementResponse[]>(`${this.api}/etablissements`);
  }

  creerEtablissement(requete: EtablissementRequest): Observable<EtablissementResponse> {
    return this.http.post<EtablissementResponse>(`${this.api}/etablissements`, requete);
  }

  groupesEtablissement(id: number): Observable<GroupeResponse[]> {
    return this.http.get<GroupeResponse[]>(`${this.api}/etablissements/${id}/groupes`);
  }

  // ---- Groupes ----
  creerGroupe(requete: GroupeRequest): Observable<GroupeResponse> {
    return this.http.post<GroupeResponse>(`${this.api}/groupes`, requete);
  }

  rechercherGroupes(formateurId?: string, membreId?: string): Observable<GroupeResponse[]> {
    let params = new HttpParams();
    if (formateurId) params = params.set('formateurId', formateurId);
    if (membreId) params = params.set('membreId', membreId);
    return this.http.get<GroupeResponse[]>(`${this.api}/groupes`, { params });
  }

  membres(groupeId: number): Observable<MembreResponse[]> {
    return this.http.get<MembreResponse[]>(`${this.api}/groupes/${groupeId}/membres`);
  }

  ajouterMembre(groupeId: number, profilId: string): Observable<GroupeResponse> {
    return this.http.post<GroupeResponse>(`${this.api}/groupes/${groupeId}/membres`, { profilId });
  }

  retirerMembre(groupeId: number, profilId: string): Observable<void> {
    return this.http.delete<void>(`${this.api}/groupes/${groupeId}/membres/${encodeURIComponent(profilId)}`);
  }
}
