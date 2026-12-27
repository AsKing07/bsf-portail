package fr.bsf.portail.security;

/** Rôles du claim {@code roles} : exactement la liste {@code RoleCode} du contrat de {@code bsf-auth}. */
public enum Role {
    ADMINISTRATEUR,
    RESPONSABLE_PEDAGOGIQUE,
    REFERENT_M2I,
    REFERENT_MAALSI,
    PORTEUR,
    ALTERNANT,
    TUTEUR,
    EXPERT
}
