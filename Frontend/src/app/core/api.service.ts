import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, first, map, of, switchMap, throwError, timer } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Alerte, Analyse, Bilan, DetailExamen, Enregistrement, Examen, Exercice, LigneHistorique, Notification, Page,
  Parcours, Preferences, Rappel, Scores, Seance, Suivi, Sujet, Synthese,
} from './modeles';

type Filtres = Record<string, string | number | boolean | null | undefined>;

// Tous les appels à MS2, MS3, MS4, MS5, MS6 et MS-IA, par la Gateway.
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiUrl + '/api';

  // un filtre vide n'est pas envoyé
  private get<T>(chemin: string, filtres: Filtres = {}): Observable<T> {
    const params = Object.fromEntries(
      Object.entries(filtres).filter(([, v]) => v !== null && v !== undefined && v !== ''),
    ) as Record<string, string | number | boolean>;
    return this.http.get<T>(this.api + chemin, { params });
  }

  // ---- MS2 : sujets et parcours ----
  sujets = (f: Filtres) => this.get<Page<Sujet>>('/sujets', { size: 100, ...f }).pipe(map((p) => p.content));
  sujet = (id: number) => this.get<Sujet>(`/sujets/${id}`);
  enregistrerSujet = (s: Partial<Sujet>) =>
    s.id ? this.http.put<Sujet>(`${this.api}/sujets/${s.id}`, s) : this.http.post<Sujet>(`${this.api}/sujets`, s);
  archiverSujet = (id: number) => this.http.delete<void>(`${this.api}/sujets/${id}`);
  listeParcours = (f: Filtres = {}) => this.get<Parcours[]>('/parcours', f);
  parcours = (id: number) => this.get<Parcours>(`/parcours/${id}`);
  creerParcours = (p: Partial<Parcours>) => this.http.post<Parcours>(`${this.api}/parcours`, p);
  supprimerParcours = (id: number) => this.http.delete<void>(`${this.api}/parcours/${id}`);
  ajouterModule = (id: number, titre: string) => this.http.post(`${this.api}/parcours/${id}/modules`, { titre });
  supprimerModule = (id: number) => this.http.delete<void>(`${this.api}/modules/${id}`);
  ajouterExercice = (moduleId: number, e: { titre: string; sujetId: number; critereCible: string | null }) =>
    this.http.post(`${this.api}/modules/${moduleId}/exercices`, e);
  supprimerExercice = (id: number) => this.http.delete<void>(`${this.api}/exercices/${id}`);
  exercicesRecommandes = (critere: string, niveau: string) =>
    this.get<Exercice[]>('/exercices/recommandes', { critere: critere.toUpperCase(), niveau });

  // ---- MS3 : séances et enregistrements ----
  seances = (f: Filtres = {}) => this.get<Page<Seance>>('/seances', f).pipe(map((p) => p.content));
  supprimerSeance = (id: number) => this.http.delete<void>(`${this.api}/seances/${id}`);
  terminerSeance = (id: number) => this.http.patch<Seance>(`${this.api}/seances/${id}`, { statut: 'TERMINEE' });
  enregistrements = (seanceId: number) => this.get<Enregistrement[]>(`/seances/${seanceId}/enregistrements`);
  supprimerEnregistrement = (id: number) => this.http.delete<void>(`${this.api}/enregistrements/${id}`);
  // une balise <audio src> ne peut pas envoyer de jeton : on télécharge le son, puis on le lit
  audio = (id: number) =>
    this.http.get(`${this.api}/enregistrements/${id}/audio`, { responseType: 'blob' }).pipe(map((b) => URL.createObjectURL(b)));

  // reprend la séance déjà ouverte sur ce sujet, sinon en ouvre une (une seule séance en cours par sujet)
  ouvrirSeance(sujetId: number, examenId: number | null = null): Observable<Seance> {
    const creer = this.http.post<Seance>(`${this.api}/seances`, { sujetId, examenId });
    return this.seances({ sujetId, statut: 'EN_COURS' }).pipe(
      switchMap(([ouverte]) => {
        if (!ouverte) return creer;
        if (ouverte.examenId === examenId) return of(ouverte);
        return this.terminerSeance(ouverte.id).pipe(switchMap(() => creer));
      }),
    );
  }

  deposer(seanceId: number, son: Blob, dureeSec: number): Observable<Enregistrement> {
    const formulaire = new FormData();
    formulaire.append('fichier', son, 'voix');
    formulaire.append('dureeSec', String(dureeSec));
    return this.http.post<Enregistrement>(`${this.api}/seances/${seanceId}/enregistrements`, formulaire);
  }

  // ---- MS-IA : analyses ----
  analyses = (f: Filtres) => this.get<Analyse[]>('/analyses', f);
  analyse = (id: string) => this.get<Analyse>(`/analyses/${id}`);
  relancer = (id: string) => this.http.post<Analyse>(`${this.api}/analyses/${id}/relances`, {});
  valider = (id: string, notes: Partial<Scores> & { commentaire: string }) =>
    this.http.patch<Analyse>(`${this.api}/analyses/${id}/validation`, notes);

  // redemande toutes les 2 secondes, jusqu'au résultat (l'analyse est faite en arrière-plan, par Kafka)
  attendreAnalyse(enregistrementId: number): Observable<Analyse> {
    return timer(0, 2000).pipe(
      switchMap(() => this.analyses({ enregistrementId }).pipe(catchError(() => of([] as Analyse[])))),
      map(([a]) => a),
      first((a) => !!a && a.statut !== 'EN_COURS'),
    );
  }

  // ---- MS4 : épreuves et attestations ----
  examens = (f: Filtres = {}) => this.get<{ examens: Examen[]; total: number }>('/examens', { size: 50, ...f }).pipe(map((r) => r.examens));
  examen = (id: number) => this.get<DetailExamen>(`/examens/${id}`);
  creerExamen = (d: { certification: string; langue: string; niveauVise: string }) =>
    this.http.post<{ examen: Examen; sujet: Sujet }>(`${this.api}/examens`, d);
  changerExamen = (id: number, corps: object) => this.http.patch<DetailExamen>(`${this.api}/examens/${id}/statut`, corps);
  bilan = (id: number) => this.get<Bilan>(`/examens/${id}/bilan`);
  attendreBilan = (id: number) =>
    timer(0, 2000).pipe(
      switchMap(() => this.bilan(id)),
      first((b) => b.statut !== 'EN_COURS'),
    );
  emettreAttestation = (examenId: number) =>
    this.http.post<{ id: number; codeVerification: string }>(`${this.api}/examens/${examenId}/attestation`, {});
  revoquerAttestation = (id: number) => this.http.patch(`${this.api}/attestations/${id}/statut`, { statut: 'REVOQUEE' });
  lienVerification = (code: string) => `${this.api}/attestations/verifications/${code}`;
  telechargerAttestation(id: number): Observable<void> {
    return this.http.get(`${this.api}/attestations/${id}/pdf`, { responseType: 'blob' }).pipe(
      map((pdf) => {
        const lien = document.createElement('a');
        lien.href = URL.createObjectURL(pdf);
        lien.download = `attestation-${id}.pdf`;
        lien.click();
      }),
    );
  }

  // ---- MS5 : progression ----
  // 404 = aucune analyse pour l'instant
  suivi = (id: string, langue?: string) =>
    this.get<Suivi>(`/progression/apprenants/${id}`, { langue }).pipe(
      catchError((e: HttpErrorResponse) => (e.status === 404 ? of(null) : throwError(() => e))),
    );
  historique = (id: string) => this.get<LigneHistorique[]>(`/progression/apprenants/${id}/historique`);
  synthese = (groupeId: number) => this.get<Synthese>(`/progression/groupes/${groupeId}`);
  alertesGroupe = (groupeId: number) => this.get<Alerte[]>(`/progression/groupes/${groupeId}/alertes`);
  traiterAlerte = (id: number) => this.http.patch(`${this.api}/progression/alertes/${id}`, { traitee: true });

  // ---- MS6 : notifications ----
  notifications = () => this.get<Notification[]>('/notifications');
  compteur = () => this.get<{ nonLues: number }>('/notifications/compteur').pipe(map((c) => c.nonLues));
  marquerLue = (id: number) => this.http.patch(`${this.api}/notifications/${id}`, { lue: true });
  toutMarquerLu = () => this.http.patch(`${this.api}/notifications`, { lue: true });
  supprimerNotification = (id: number) => this.http.delete(`${this.api}/notifications/${id}`);
  envoyerMessage = (m: { destinataireId: string; titre: string; message: string }) =>
    this.http.post(`${this.api}/notifications`, m);
  preferences = () => this.get<Preferences>('/notifications/preferences');
  enregistrerPreferences = (p: Preferences) => this.http.put<Preferences>(`${this.api}/notifications/preferences`, p);
  rappel = () =>
    this.get<Rappel>('/notifications/rappel').pipe(
      catchError((e: HttpErrorResponse) => (e.status === 404 ? of(null) : throwError(() => e))),
    );
  reglerRappel = (r: Rappel) => this.http.put<Rappel>(`${this.api}/notifications/rappel`, r);
  supprimerRappel = () => this.http.delete(`${this.api}/notifications/rappel`);
}
