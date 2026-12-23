package fr.bsf.portail.domain;

/**
 * Statuts d'un projet (D-025, {@code DATA_MODEL.md} §3.4). Codes en français (D-074).
 *
 * <p>Identiques aux valeurs de la contrainte {@code project_status_check} : un test le vérifie.
 * {@code CADRE} et {@code EQUIPE_AFFECTEE} restent distincts, pour que le portefeuille signale les projets sans
 * équipe. {@code TERMINE}, {@code CAPITALISE} et {@code ABANDONNE} clôturent le projet.
 */
public enum ProjectStatus {
    CADRE,
    EQUIPE_AFFECTEE,
    EN_COURS,
    TERMINE,
    ABANDONNE,
    CAPITALISE
}
