package fr.bsf.portail.domain;

import java.time.LocalDate;

/** Ce qu'on saisit pour un jalon. {@code description} est facultative. */
public record MilestoneContent(String title, String description, LocalDate dueDate) {}
