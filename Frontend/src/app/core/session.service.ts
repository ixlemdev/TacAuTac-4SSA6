import { Injectable, inject } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../environments/environment';
import { RoleMetier, ROLES } from './models';
import { UtilisateurDevService } from './utilisateur-dev.service';

// Connexion Keycloak : code d'autorisation + PKCE. Le mot de passe est tapé chez Keycloak, jamais ici.
@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly utilisateurs = inject(UtilisateurDevService);
  private readonly keycloak = new Keycloak(environment.keycloak);

  // appelée une fois, avant l'affichage de l'application
  async demarrer(): Promise<void> {
    if (environment.modeDev) return;
    await this.keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
    const jeton = this.keycloak.tokenParsed!;
    // les pages lisent l'utilisateur ici, que l'on soit en mode dev ou avec Keycloak
    this.utilisateurs.utilisateur.set({
      id: jeton.sub!,
      roles: ROLES.filter((r) => jeton.realm_access?.roles.includes(r)) as RoleMetier[],
      nom: jeton['family_name'] ?? '',
      prenom: jeton['given_name'] ?? '',
      email: jeton['email'] ?? '',
    });
  }

  // un jeton dure 5 minutes : il est renouvelé s'il expire dans moins de 30 secondes
  async jeton(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
    }
    return this.keycloak.token!;
  }

  deconnecter(): void {
    void this.keycloak.logout({ redirectUri: location.origin + '/' });
  }
}
