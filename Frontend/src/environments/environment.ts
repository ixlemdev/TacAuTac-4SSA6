// modeDev = true : pas de Keycloak. L'intercepteur ajoute les en-têtes X-Utilisateur-*
// lus par profil-service quand il tourne avec le profil Spring "dev".
// apiUrl vide : les appels partent vers /api/... et le proxy d'Angular (proxy.conf.json)
// les renvoie vers le backend, donc pas de problème CORS.
export const environment = {
  modeDev: true,
  apiUrl: '',
};
