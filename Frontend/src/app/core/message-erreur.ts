import { HttpErrorResponse } from '@angular/common/http';
import { Erreur } from './models';

// Transforme une erreur HTTP en phrase lisible (le backend renvoie le schéma Erreur).
export function messageErreur(e: unknown): string {
  if (e instanceof HttpErrorResponse) {
    if (e.status === 0) {
      return 'Backend injoignable : vérifie que profil-service tourne sur le port 8081.';
    }
    const corps = e.error as Partial<Erreur> | null;
    if (corps && typeof corps === 'object' && corps.message) {
      return `${e.status} : ${corps.message}`;
    }
    return `${e.status} : ${e.statusText || 'erreur'}`;
  }
  return 'Erreur inattendue';
}
