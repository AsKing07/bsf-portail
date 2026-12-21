/** Libellés affichés des rôles de bsf-auth (codes D-074, catalogue MVP). */
export const ROLE_LABELS: Readonly<Record<string, string>> = {
  ADMINISTRATEUR: 'Administrateur',
  RESPONSABLE_PEDAGOGIQUE: 'Responsable pédagogique',
  REFERENT_M2I: 'Référent M2I',
  REFERENT_MAALSI: 'Référent MAALSI',
  PORTEUR: 'Porteur de sujet',
  ALTERNANT: 'Alternant',
  TUTEUR: 'Tuteur',
  EXPERT: 'Expert',
};

/** Un code inconnu s'affiche tel quel : un rôle ajouté côté bsf-auth reste visible. */
export function roleLabel(code: string): string {
  return ROLE_LABELS[code] ?? code;
}
