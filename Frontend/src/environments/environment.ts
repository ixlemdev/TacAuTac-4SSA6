// Toute l'application passe par la Gateway, avec le jeton Keycloak.
// modeDev = true : sans Keycloak, avec la barre jaune et le proxy vers profil-service (apiUrl doit alors être vide).
export const environment = {
  modeDev: false,
  apiUrl: 'http://localhost:8080',
  keycloak: { url: 'http://localhost:8180', realm: 'tacautac', clientId: 'tacautac-front' },
};
