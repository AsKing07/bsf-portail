-- BSF-97 — Entité d'un sujet (D-100, amende D-051). C'est elle que lit le filtre du portefeuille (BSF-78).
--
--   - obligatoire : pré-remplie avec l'entité du porteur au dépôt, modifiable (BSF-12) ;
--   - enregistrée ici, pas relue sur le compte du porteur : s'il change de service, l'historique ne bouge pas ;
--   - le code vient de bsf-auth (table entity), SANS clé étrangère : deux bases. Que l'entité existe et soit
--     active est une règle serveur ; la base ne vérifie que le format du code.
--
-- Pas de valeur par défaut : cette migration échoue si des sujets existent déjà. C'est voulu, on n'invente pas
-- l'entité d'un sujet. Aucun sujet ne peut exister à ce stade : l'API de dépôt n'est pas écrite.

ALTER TABLE subject
    ADD COLUMN entity_code varchar(30) NOT NULL,
    ADD CONSTRAINT subject_entity_code_format CHECK (entity_code ~ '^[A-Z][A-Z0-9_]*$');

CREATE INDEX subject_entity_idx ON subject (entity_code);
