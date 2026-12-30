import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { SessionService } from './session.service';
import { UtilisateurDevService } from './utilisateur-dev.service';

// Avec Keycloak : chaque appel /api reçoit "Authorization: Bearer <jwt>".
// En mode dev : les en-têtes lus par EnTetesUtilisateurProvider (backend).
export const enTetesInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.includes('/api/')) {
    return next(req);
  }
  if (!environment.modeDev) {
    return from(inject(SessionService).jeton()).pipe(
      switchMap((jeton) => next(req.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } }))),
    );
  }
  const u = inject(UtilisateurDevService).utilisateur();
  // Attention : pas d'accents dans le nom/prénom (les en-têtes HTTP les gèrent mal)
  return next(
    req.clone({
      setHeaders: {
        'X-Utilisateur-Id': u.id,
        'X-Utilisateur-Roles': u.roles.join(','),
        'X-Utilisateur-Nom': u.nom,
        'X-Utilisateur-Prenom': u.prenom,
        'X-Utilisateur-Email': u.email,
      },
    }),
  );
};
