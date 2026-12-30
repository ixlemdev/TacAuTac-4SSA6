import { HttpErrorResponse } from '@angular/common/http';

// Transforme une erreur HTTP en phrase lisible.
// profil-service et la Gateway écrivent "message", les autres services "detail" (ProblemDetail).
export function messageErreur(e: unknown): string {
  if (e instanceof HttpErrorResponse) {
    if (e.status === 0) {
      return 'Serveur injoignable : vérifie que la Gateway tourne sur le port 8080.';
    }
    const corps = e.error as { message?: string; detail?: string } | null;
    const texte = corps && typeof corps === 'object' ? corps.message || corps.detail : null;
    if (texte) return `${e.status} : ${texte}`;
    if (e.status === 503) return '503 : ce service est arrêté pour le moment, réessaie dans un instant.';
    return `${e.status} : ${e.statusText || 'erreur'}`;
  }
  return e instanceof Error ? e.message : 'Erreur inattendue';
}
