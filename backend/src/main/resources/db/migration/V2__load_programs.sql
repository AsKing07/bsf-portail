-- BSF-53 — Données de référence : les deux formations (§6.1).
-- Ce sont des données de référence, pas des comptes : aucune migration ne crée de compte (D-045, RG-22).
-- Le même code identifie la formation d'un alternant dans bsf-auth (D-068).

INSERT INTO program (code, label, active) VALUES
    ('M2I', 'M2I Lead Developer', true),
    ('MAALSI', 'MAALSI', true);
