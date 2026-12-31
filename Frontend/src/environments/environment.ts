// modeDev : sans Keycloak, apiUrl vide (proxy vers profil-service)
export const environment = {
  modeDev: false,
  apiUrl: 'http://localhost:8080',
  keycloak: { url: 'http://localhost:8180', realm: 'tacautac', clientId: 'tacautac-front' },
};
