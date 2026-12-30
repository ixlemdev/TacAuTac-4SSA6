import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { environment } from '../../environments/environment';
import { UtilisateurDevService } from './utilisateur-dev.service';

// En mode dev, chaque appel /api reçoit les en-têtes lus par EnTetesUtilisateurProvider (backend).
// Plus tard, avec Keycloak, c'est ici qu'on ajoutera "Authorization: Bearer <jwt>".
export const enTetesInterceptor: HttpInterceptorFn = (req, next) => {
  if (!environment.modeDev || !req.url.includes('/api/')) {
    return next(req);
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
