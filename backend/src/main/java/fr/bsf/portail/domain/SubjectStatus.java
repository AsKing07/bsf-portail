package fr.bsf.portail.domain;

/**
 * Statuts d'un sujet (D-025, {@code DATA_MODEL.md} §3.4). Codes en français (D-074).
 *
 * <p>Les noms des constantes sont exactement les valeurs autorisées par la contrainte {@code subject_status_check}
 * de la base : un test le vérifie. Ajouter un statut, c'est donc écrire une migration <strong>et</strong> une
 * constante, dans la même pull request.
 */
public enum SubjectStatus {
    DEPOSE,
    COMPLEMENT_DEMANDE,
    PREQUALIFIE,
    ORIENTE,
    AJOURNE,
    REFUSE
}
