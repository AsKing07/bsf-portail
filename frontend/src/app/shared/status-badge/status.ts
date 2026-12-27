/** Libellés, couleurs et icônes des statuts (Figma 15:78, codes D-025 et D-074). */
export type StatusTone =
  'info' | 'avertissement' | 'succes' | 'marque' | 'neutre' | 'erreur' | 'sombre' | 'marque-plein';

export interface StatusDisplay {
  label: string;
  tone: StatusTone;
  /** Tracé dans un carré de 12 × 12. */
  icon: string;
}

const ARROW_UP = 'M3.5 5 6 2.5 8.5 5M6 9.5v-7';
const CHECK = 'M2.5 6.3 5 8.8l4.5-5.5';
const CROSS = 'M9 3 3 9M3 3l6 6';

const DEPOSE: StatusDisplay = { label: 'Déposé', tone: 'info', icon: ARROW_UP };
const REFUSE: StatusDisplay = { label: 'Refusé', tone: 'erreur', icon: CROSS };

/** Un même code peut s'afficher autrement selon l'objet : on range donc par objet, puis par statut. */
export const STATUSES = {
  sujet: {
    DEPOSE,
    COMPLEMENT_DEMANDE: {
      label: 'Complément demandé',
      tone: 'avertissement',
      icon: 'M4.2 4.3C4.2 2.8 5 2 6.2 2s2 .9 2 1.9c0 1.5-2 1.7-2 3.3M6.2 9.6v.01',
    },
    PREQUALIFIE: { label: 'Préqualifié', tone: 'succes', icon: CHECK },
    ORIENTE: { label: 'Orienté', tone: 'marque', icon: 'M7 3.5 9.5 6 7 8.5M2.5 6h7' },
    AJOURNE: { label: 'Ajourné', tone: 'neutre', icon: 'M4.2 2.5v7M7.8 2.5v7' },
    REFUSE,
  },
  projet: {
    CADRE: { label: 'Cadré', tone: 'avertissement', icon: 'M2.5 2.5h7v7h-7z' },
    EQUIPE_AFFECTEE: {
      label: 'Équipe affectée',
      tone: 'info',
      icon: 'M3.5 2a2 2 0 1 1 0 4 2 2 0 0 1 0-4ZM8.5 2a2 2 0 1 1 0 4 2 2 0 0 1 0-4ZM1.5 9.5h9',
    },
    EN_COURS: { label: 'En cours', tone: 'marque', icon: 'M3.3 2.5 8.8 6 3.3 9.5z' },
    TERMINE: { label: 'Terminé', tone: 'succes', icon: 'M5 6.3l2 2 3.5-4.5M1.5 6.3l2 2 3-4' },
    ABANDONNE: { label: 'Abandonné', tone: 'sombre', icon: 'M3 3h6v6H3z' },
    CAPITALISE: { label: 'Capitalisé', tone: 'marque-plein', icon: 'M6 1.5 10.5 6 6 10.5 1.5 6z' },
  },
  livrable: {
    DEPOSE,
    VALIDE: { label: 'Validé', tone: 'succes', icon: CHECK },
    REFUSE,
  },
} as const satisfies Record<string, Record<string, StatusDisplay>>;

export type StatusObject = keyof typeof STATUSES;
export type SubjectStatus = keyof typeof STATUSES.sujet;
export type ProjectStatus = keyof typeof STATUSES.projet;
export type DeliverableStatus = keyof typeof STATUSES.livrable;

/** Un code inconnu s'affiche tel quel : un statut ajouté côté serveur reste visible. */
export function statusDisplay(object: StatusObject, code: string): StatusDisplay {
  const known: Record<string, StatusDisplay> = STATUSES[object];
  return Object.hasOwn(known, code) ? known[code] : { label: code, tone: 'neutre', icon: '' };
}
