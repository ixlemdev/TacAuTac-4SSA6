// Formes des réponses de MS2, MS3, MS4, MS5, MS6 et MS-IA (celles de MS1 sont dans models.ts)
import { Langue, NiveauCecrl } from './models';

export type Critere = 'prononciation' | 'fluidite' | 'intonation' | 'lexique' | 'grammaire' | 'coherence';
export const CRITERES: Critere[] = ['prononciation', 'fluidite', 'intonation', 'lexique', 'grammaire', 'coherence'];
export const NOM_CRITERE: Record<Critere, string> = {
  prononciation: 'Prononciation',
  fluidite: 'Fluidité',
  intonation: 'Intonation',
  lexique: 'Vocabulaire',
  grammaire: 'Grammaire',
  coherence: 'Cohérence',
};

export const TYPES_TACHE = [
  'ENTRETIEN_DIRIGE', 'MONOLOGUE_SUIVI', 'JEU_DE_ROLE', 'EXPOSE', 'DEBAT', 'SYNTHESE_DOCUMENTS',
] as const;
export type TypeTache = (typeof TYPES_TACHE)[number];

export interface Page<T> { content: T[]; page: { totalElements: number; totalPages: number; number: number } }

// ---- MS2 ----
export interface Sujet {
  id: number; titre: string; langue: Langue; niveau: NiveauCecrl; typeTache: TypeTache;
  certification: string | null; consigne: string; tempsParoleSec: number; actif: boolean;
  documentDeclencheur?: string | null; tempsPreparationSec?: number | null; formateurId?: string;
  relances?: { id?: number; texte: string; ordre?: number }[];
}
export interface Exercice {
  id: number; moduleId: number; titre: string; critereCible: string | null; ordre: number; sujet: Sujet;
}
export interface Module { id: number; titre: string; ordre: number; exercices: Exercice[] }
export interface Parcours {
  id: number; titre: string; langue: Langue; niveauCible: NiveauCecrl; formateurId: string; modules?: Module[];
}

// ---- MS3 ----
export interface Seance {
  id: number; apprenantId: string; sujetId: number; langue: Langue; niveau: NiveauCecrl;
  contexte: 'ENTRAINEMENT' | 'EXAMEN'; examenId: number | null; statut: string; dateDebut: string;
}
export interface Enregistrement {
  id: number; seanceId: number; format: string; dureeSec: number; dateDepot: string;
  statutAnalyse: 'EN_ATTENTE' | 'TERMINEE' | 'ECHEC'; analyseId: string | null; scoreGlobal: number | null;
}

// ---- MS-IA ----
export type Scores = Record<Critere, number | null> & { global: number; niveauEstime: NiveauCecrl };
export interface Analyse {
  id: string; enregistrementId: number; apprenantId: string; sujetId: number | null; langue: Langue; niveau: NiveauCecrl;
  contexte: string; statut: 'EN_COURS' | 'TERMINEE' | 'ECHEC'; raisonEchec: string | null; dateAnalyse: string | null;
  horsSujet: boolean; transcription: string | null; motsParMinute: number | null; nbPauses: number | null; scores: Scores | null;
  mots: { mot: string; scorePrononciation: number }[];
  erreurs: { type: string; extrait: string; correction: string; explication: string }[];
  feedback: { pointsForts: string[]; axesDeTravail: string[]; reformulations: string[]; texteRedige: string } | null;
  validation: { formateurId: string; scoresAjustes: Scores; commentaire: string; dateValidation: string } | null;
}

// ---- MS4 ----
export interface Examen {
  id: number; apprenantId: string; certification: string; langue: Langue; niveauVise: NiveauCecrl; sujetId: number;
  statut: string; noteEstimee: number | null; niveauAtteint: string | null; dateFin: string | null;
}
export interface PartieExamen { type: 'MONOLOGUE' | 'INTERACTION'; ordre: number; enregistrementId: number | null; score: number | null }
export interface DetailExamen {
  examen: Examen; parties: PartieExamen[];
  attestation: { id: number; codeVerification: string; statut: 'VALIDE' | 'REVOQUEE' } | null;
}
export interface Bilan {
  statut: string; noteSur25: number | null; niveauAtteint: string | null; parties: PartieExamen[]; conseils: string[];
}

// ---- MS5 ----
export interface Suivi {
  apprenantId: string; langue: Langue; niveauCible: NiveauCecrl; niveauEstime: NiveauCecrl | null; ecartCible: number | null;
  moyennesParCritere: Record<string, number>; nbSeances: number; derniereActivite: string | null;
}
export interface LigneHistorique {
  id: number; analyseId: string; enregistrementId: number; source: string; niveauSujet: NiveauCecrl | null; date: string;
  scoreGlobal: number | null; valideParFormateur?: boolean;
}
export interface Synthese {
  groupeId: number; profilServiceDisponible: boolean; message: string | null;
  membres: {
    apprenantId: string; nom: string; prenom: string; niveauEstime: string | null; scoreMoyenGlobal: number | null;
    tendance: string; nbSeances: number;
  }[];
}
export interface Alerte { id: number; apprenantId: string; type: string; message: string; date: string; traitee: boolean }

// ---- MS6 ----
export const TYPES_NOTIFICATION = [
  'FEEDBACK_PRET', 'ANALYSE_ECHOUEE', 'NOTE_VALIDEE', 'EPREUVE_TERMINEE', 'NIVEAU_ATTEINT', 'ALERTE_APPRENANT',
  'RAPPEL_ENTRAINEMENT', 'MESSAGE_ADMIN',
];
export interface Notification {
  id: number; type: string; titre: string; message: string; lien: string | null; lue: boolean; dateCreation: string;
}
export interface Preferences { emailActif: boolean; tempsReelActif: boolean; typesDesactives: string[] }
export interface Rappel { jours: string[]; heure: string; actif: boolean; dernierEnvoi?: string | null }
