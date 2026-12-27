import { RoleCode, roleLabel } from '@core/auth/roles';

export interface NavEntry {
  label: string;
  link: string;
}

export interface NavSection {
  title: string;
  roles: readonly RoleCode[];
  entries: readonly NavEntry[];
}

/**
 * Menu du Portail (D-052, D-060) : une section par rôle détenu, sans sélecteur de rôle. Une entrée n'arrive ici
 * qu'avec sa page : ajouter la route d'abord, l'entrée ensuite.
 */
export const NAVIGATION: readonly NavSection[] = [
  {
    title: 'Mes sujets',
    roles: ['PORTEUR'],
    entries: [
      { label: 'Mes sujets', link: '/sujets' },
      { label: 'Déposer un sujet', link: '/sujets/nouveau' },
    ],
  },
  {
    title: 'Ce que je soutiens',
    roles: ['EXPERT'],
    entries: [{ label: 'Ce que je soutiens', link: '/soutiens' }],
  },
  {
    title: 'Qualification et pilotage',
    roles: ['RESPONSABLE_PEDAGOGIQUE'],
    entries: [
      { label: 'File de qualification', link: '/qualification' },
      { label: 'Sujets à orienter', link: '/orientation' },
    ],
  },
  {
    title: 'Mon cadre',
    roles: ['REFERENT_M2I', 'REFERENT_MAALSI'],
    entries: [
      { label: 'Sujets à cadrer', link: '/cadrage' },
      { label: 'Projets de mon cadre', link: '/projets' },
    ],
  },
  {
    title: 'Administration',
    roles: ['ADMINISTRATEUR'],
    entries: [
      { label: 'Comptes', link: '/administration/comptes' },
      { label: 'Entités', link: '/administration/entites' },
    ],
  },
];

/** Sections visibles pour ces rôles. Une entrée présente dans deux sections n'apparaît que dans la première. */
export function navigationFor(roles: readonly string[], sections = NAVIGATION): NavSection[] {
  const seen = new Set<string>();
  return sections
    .filter((section) => section.roles.some((role) => roles.includes(role)))
    .map((section) => ({
      ...section,
      title:
        section.title === 'Mon cadre' ? `${section.title} — ${programsOf(roles)}` : section.title,
      entries: section.entries.filter((entry) => !seen.has(entry.link) && seen.add(entry.link)),
    }))
    .filter((section) => section.entries.length > 0);
}

/** « M2I », « MAALSI » ou les deux, d'après les rôles de référent. */
function programsOf(roles: readonly string[]): string {
  return roles
    .filter((role) => role.startsWith('REFERENT_'))
    .map((role) => roleLabel(role).replace('Référent ', ''))
    .join(' et ');
}
