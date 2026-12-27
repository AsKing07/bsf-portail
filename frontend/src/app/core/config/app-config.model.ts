/**
 * Configuration lue au démarrage dans `config.json` (servi depuis `public/`). Un même build sert tous les
 * environnements : au déploiement, seul ce fichier change. Rien de secret ici, tout est visible du navigateur.
 */
export interface AppConfig {
  /** Adresse de bsf-auth, telle qu'il l'annonce comme `issuer` (sans barre finale). */
  authIssuer: string;
  /** Adresse du back-end du Portail, sans barre finale ni `/api`. */
  portailApi: string;
}
