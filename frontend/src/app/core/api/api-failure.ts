import { HttpErrorResponse } from '@angular/common/http';

/** Ce que l'écran doit faire d'un échec. */
export type ApiFailureKind =
  | 'session' // 401 : se reconnecter
  | 'interdit' // 403
  | 'introuvable' // 404
  | 'refus' // 400, 409, 422 : le message du serveur dit quoi corriger
  | 'injoignable' // pas de réponse
  | 'panne'; // 5xx, ou réponse illisible

/** Échec d'un appel, prêt à afficher. */
export interface ApiFailure {
  kind: ApiFailureKind;
  status: number;
  /** Code stable du format d'erreur commun, ex. `RESSOURCE_INTROUVABLE`. Vide si le serveur n'a rien dit. */
  code: string;
  message: string;
  /** Champs refusés, tels que le serveur les nomme. Vide si le refus ne vise aucun champ précis. */
  fields: readonly FieldRefusal[];
}

/** Un champ refusé : son nom dans la requête envoyée, et ce qui ne va pas. */
export interface FieldRefusal {
  name: string;
  message: string;
}

const KIND_BY_STATUS: Readonly<Record<number, ApiFailureKind>> = {
  0: 'injoignable',
  400: 'refus',
  401: 'session',
  403: 'interdit',
  404: 'introuvable',
  409: 'refus',
  422: 'refus',
};

const DEFAULT_MESSAGE: Readonly<Record<ApiFailureKind, string>> = {
  session: 'Votre session a expiré. Reconnectez-vous pour continuer.',
  interdit: 'Votre compte ne dispose pas des droits nécessaires.',
  introuvable: "Cet élément n'existe pas ou n'existe plus.",
  refus: 'La demande a été refusée. Vérifiez votre saisie.',
  injoignable: "Le serveur n'a pas répondu. Vérifiez votre connexion, puis réessayez.",
  panne: 'Une erreur est survenue. Réessayez plus tard.',
};

/**
 * Traduit n'importe quelle erreur d'appel. Le message du serveur (format commun `ApiError`) est repris pour un refus,
 * une interdiction ou un élément introuvable ; pour les autres cas, le nôtre est plus utile.
 */
export function toApiFailure(error: unknown): ApiFailure {
  if (!(error instanceof HttpErrorResponse)) {
    return { kind: 'panne', status: 0, code: '', message: DEFAULT_MESSAGE.panne, fields: [] };
  }
  const kind = KIND_BY_STATUS[error.status] ?? 'panne';
  const body = (error.error ?? {}) as { code?: unknown; message?: unknown; fields?: unknown };
  const serverMessage = typeof body.message === 'string' ? body.message.trim() : '';
  const useServerMessage =
    ['refus', 'interdit', 'introuvable'].includes(kind) && serverMessage !== '';
  return {
    kind,
    status: error.status,
    code: typeof body.code === 'string' ? body.code : '',
    message: useServerMessage ? serverMessage : DEFAULT_MESSAGE[kind],
    fields:
      kind === 'refus' && Array.isArray(body.fields) ? body.fields.filter(isFieldRefusal) : [],
  };
}

function isFieldRefusal(value: unknown): value is FieldRefusal {
  const field = value as Partial<FieldRefusal> | null;
  return typeof field?.name === 'string' && typeof field.message === 'string';
}
