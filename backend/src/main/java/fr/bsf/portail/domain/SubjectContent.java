package fr.bsf.portail.domain;

import jakarta.persistence.Embeddable;

/**
 * Ce que le porteur saisit pour décrire son sujet. Regroupé, parce que le dépôt et la modification reçoivent les mêmes
 * champs. Les trois derniers sont facultatifs et peuvent valoir {@code null}.
 *
 * @param specificationUrl lien vers un cahier des charges, en {@code https}. Le serveur ne l'ouvre jamais (RG-24).
 */
@Embeddable
public record SubjectContent(
        String title,
        String problem,
        String value,
        String expectedDeliverable,
        String constraints,
        String dataDescription,
        String specificationUrl) {}
