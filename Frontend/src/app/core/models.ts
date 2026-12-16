// Types copiés du contrat openapi-profil-service.yaml (MS1)

export type Langue = 'FR' | 'EN';
export type NiveauCecrl = 'B1' | 'B2' | 'C1' | 'C2';
export type RoleMetier = 'APPRENANT' | 'FORMATEUR' | 'ADMIN';

export const LANGUES: Langue[] = ['FR', 'EN'];
export const NIVEAUX: NiveauCecrl[] = ['B1', 'B2', 'C1', 'C2'];
export const ROLES: RoleMetier[] = ['APPRENANT', 'FORMATEUR', 'ADMIN'];

export const NOM_LANGUE: Record<Langue, string> = { FR: 'Français', EN: 'Anglais' };

export interface ProfilResponse {
  id: string;
  nom: string;
  prenom: string;
  email: string;
  role: RoleMetier;
  langueCible: Langue;
  niveauCible: NiveauCecrl;
  niveauActuel: NiveauCecrl | null;
  certificationVisee: string | null;
  consentementVocal: boolean;
  dateConsentement: string | null;
}

export interface ProfilCreationRequest {
  langueCible: Langue;
  niveauCible: NiveauCecrl;
  certificationVisee?: string | null;
}

export type ProfilModificationRequest = ProfilCreationRequest;

export interface EtablissementRequest {
  nom: string;
  ville: string;
}

export interface EtablissementResponse {
  id: number;
  nom: string;
  ville: string;
}

export interface GroupeRequest {
  nom: string;
  langue: Langue;
  niveau: NiveauCecrl;
  formateurId: string;
  etablissementId: number;
}

export interface GroupeResponse {
  id: number;
  nom: string;
  langue: Langue;
  niveau: NiveauCecrl;
  formateurId: string;
  etablissementId: number;
  nombreMembres: number;
}

export interface MembreResponse {
  id: string;
  nom: string;
  prenom: string;
  niveauCible: NiveauCecrl;
  niveauActuel: NiveauCecrl | null;
}

export interface Erreur {
  timestamp: string;
  status: number;
  erreur: string;
  message: string;
  chemin: string;
}
