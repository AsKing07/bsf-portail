package fr.bsf.portail.domain;

/**
 * Statuts d'une version de livrable ({@code DATA_MODEL.md} §3.4). Codes en français (D-074).
 *
 * <p>Identiques aux valeurs de la contrainte {@code deliverable_version_status_check} : un test le vérifie.
 * Une version {@code VALIDE} est définitive ; une nouvelle version n'est possible qu'après un {@code REFUSE} (RG-13).
 */
public enum DeliverableVersionStatus {
    DEPOSE,
    VALIDE,
    REFUSE
}
