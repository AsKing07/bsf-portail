/** Libellés affichés des rôles de bsf-auth (codes D-074, catalogue MVP). */
export const ROLE_LABELS = {
  ADMINISTRATEUR: 'Administrateur',
  RESPONSABLE_PEDAGOGIQUE: 'Responsable pédagogique',
  REFERENT_M2I: 'Référent M2I',
  REFERENT_MAALSI: 'Référent MAALSI',
  PORTEUR: 'Porteur de sujet',
  ALTERNANT: 'Alternant',
  TUTEUR: 'Tuteur',
  EXPERT: 'Expert',
} as const;

export type RoleCode = keyof typeof ROLE_LABELS;

/** Un code inconnu s'affiche tel quel : un rôle ajouté côté bsf-auth reste visible. */
export function roleLabel(code: string): string {
  return (ROLE_LABELS as Record<string, string>)[code] ?? code;
}
