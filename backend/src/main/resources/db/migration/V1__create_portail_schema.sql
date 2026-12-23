-- BSF-53 — Schéma initial de la base du Portail.
--
-- Traduit le modèle figé par D-051 (BSF-57), avec ses amendements (D-059, D-060, D-068 à D-072, D-075,
-- D-084). Contenu des colonnes : claude/DATA_DICTIONARY.md ; noms physiques : claude/DATA_MODEL-EN.md ;
-- contraintes et règles de gestion : DATA_MODEL.md §3.3 à §3.5.
--
-- Règles de lecture :
--   - une migration fusionnée dans main ne se modifie JAMAIS : toute correction passe par une nouvelle migration ;
--   - les références vers bsf-auth (owner_id, author_id…) sont des uuid SANS clé étrangère : deux bases.
--     L'intégrité tient parce qu'aucun compte n'est jamais supprimé (D-020) ;
--   - les codes d'énumération restent en français (D-074) ; ils doivent rester identiques aux constantes
--     des enum Java (fr.bsf.portail.domain), ce qu'un test vérifie ;
--   - ce que la base ne vérifie pas, volontairement : la validité d'une transition et qui la déclenche (D-048),
--     les maximums de 5 (RG-05, RG-07), l'existence et l'état des comptes. Ce sont des règles serveur.

-- ---------------------------------------------------------------------------------------------------------
-- Formations (cadres pédagogiques) — donnée de référence, chargée par V2. §6.1
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE program (
    code   varchar(20)  NOT NULL,
    label  varchar(100) NOT NULL,
    active boolean      NOT NULL DEFAULT true,
    CONSTRAINT program_pk PRIMARY KEY (code),
    CONSTRAINT program_label_not_blank CHECK (char_length(btrim(label)) > 0)
);

-- ---------------------------------------------------------------------------------------------------------
-- Sujets déposés. §6.2
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE subject (
    id                   uuid          NOT NULL DEFAULT gen_random_uuid(),
    title                varchar(200)  NOT NULL,
    problem              varchar(4000) NOT NULL,
    value                varchar(4000) NOT NULL,
    constraints          varchar(4000),
    data_description     varchar(2000),
    expected_deliverable varchar(2000) NOT NULL,
    specification_url    varchar(2048),
    owner_id             uuid          NOT NULL,  -- bsf-auth, sans FK : l'utilisateur qui dépose
    sponsor_id           uuid          NOT NULL,  -- bsf-auth, sans FK : pré-rempli avec le porteur (D-061)
    status               varchar(30)   NOT NULL DEFAULT 'DEPOSE',
    program_code         varchar(20),
    created_at           timestamptz   NOT NULL DEFAULT now(),
    updated_at           timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT subject_pk PRIMARY KEY (id),
    CONSTRAINT subject_title_not_blank CHECK (char_length(btrim(title)) > 0),
    CONSTRAINT subject_problem_not_blank CHECK (char_length(btrim(problem)) > 0),
    CONSTRAINT subject_value_not_blank CHECK (char_length(btrim(value)) > 0),
    CONSTRAINT subject_expected_deliverable_not_blank CHECK (char_length(btrim(expected_deliverable)) > 0),
    -- Six statuts (§3.4, D-025).
    CONSTRAINT subject_status_check CHECK (status IN (
        'DEPOSE', 'COMPLEMENT_DEMANDE', 'PREQUALIFIE', 'ORIENTE', 'AJOURNE', 'REFUSE')),
    -- RG-02 : la formation est posée à l'orientation, et seulement là.
    CONSTRAINT subject_program_iff_oriented CHECK ((status = 'ORIENTE') = (program_code IS NOT NULL)),
    -- RG-24 (D-059) : lien facultatif, https seulement. Jamais récupéré côté serveur.
    CONSTRAINT subject_specification_url_https CHECK (specification_url ~ '^https://'),
    CONSTRAINT subject_program_fk FOREIGN KEY (program_code) REFERENCES program (code),
    -- Cible de la clé étrangère composite de project (RG-03).
    CONSTRAINT subject_id_program_uq UNIQUE (id, program_code)
);

CREATE INDEX subject_status_idx ON subject (status);
CREATE INDEX subject_owner_idx ON subject (owner_id);
CREATE INDEX subject_sponsor_idx ON subject (sponsor_id);  -- « Ce que je soutiens » (D-060)

-- ---------------------------------------------------------------------------------------------------------
-- Alternants pressentis pour un sujet : suggestion sans effet sur les droits (D-023). §6.3
-- Au plus 5 par sujet : règle serveur (RG-05).
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE subject_suggested_apprentice (
    subject_id    uuid        NOT NULL,
    apprentice_id uuid        NOT NULL,  -- bsf-auth, sans FK
    created_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT subject_suggested_apprentice_pk PRIMARY KEY (subject_id, apprentice_id),
    CONSTRAINT subject_suggested_apprentice_subject_fk FOREIGN KEY (subject_id) REFERENCES subject (id)
);

-- ---------------------------------------------------------------------------------------------------------
-- Projets : un sujet orienté, cadré. Le titre et le contenu restent sur le sujet, sans copie. §6.4
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE project (
    id              uuid          NOT NULL DEFAULT gen_random_uuid(),
    subject_id      uuid          NOT NULL,
    program_code    varchar(20)   NOT NULL,
    objectives      varchar(4000) NOT NULL,
    status          varchar(30)   NOT NULL DEFAULT 'CADRE',
    lessons_learned varchar(8000),
    created_at      timestamptz   NOT NULL DEFAULT now(),
    updated_at      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT project_pk PRIMARY KEY (id),
    -- RG-01 : un sujet donne au plus un projet.
    CONSTRAINT project_subject_uq UNIQUE (subject_id),
    CONSTRAINT project_objectives_not_blank CHECK (char_length(btrim(objectives)) > 0),
    -- Six statuts (§3.4, D-025).
    CONSTRAINT project_status_check CHECK (status IN (
        'CADRE', 'EQUIPE_AFFECTEE', 'EN_COURS', 'TERMINE', 'ABANDONNE', 'CAPITALISE')),
    -- RG-18 : pas de capitalisation sans retour d'expérience.
    CONSTRAINT project_capitalized_has_lessons CHECK (
        status <> 'CAPITALISE' OR (lessons_learned IS NOT NULL AND char_length(btrim(lessons_learned)) > 0)),
    CONSTRAINT project_program_fk FOREIGN KEY (program_code) REFERENCES program (code),
    -- RG-03 : la formation du projet est celle de l'orientation du sujet.
    CONSTRAINT project_subject_program_fk FOREIGN KEY (subject_id, program_code)
        REFERENCES subject (id, program_code)
);

CREATE INDEX project_status_idx ON project (status);

-- ---------------------------------------------------------------------------------------------------------
-- Jalons d'un projet. Pas de statut : l'avancement se lit dans les livrables validés. §6.5
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE milestone (
    id          uuid         NOT NULL DEFAULT gen_random_uuid(),
    project_id  uuid         NOT NULL,
    title       varchar(150) NOT NULL,
    description varchar(1000),
    due_date    date         NOT NULL,  -- un jour calendaire, pas un instant
    created_at  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT milestone_pk PRIMARY KEY (id),
    CONSTRAINT milestone_title_not_blank CHECK (char_length(btrim(title)) > 0),
    CONSTRAINT milestone_project_fk FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT milestone_project_title_uq UNIQUE (project_id, title),
    -- Cible de la clé étrangère composite de deliverable (jalon du même projet).
    CONSTRAINT milestone_id_project_uq UNIQUE (id, project_id)
);

-- ---------------------------------------------------------------------------------------------------------
-- Membres de l'équipe, par périodes : un retrait est daté, jamais supprimé (RG-12). §6.6
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE team_member (
    id             uuid         NOT NULL DEFAULT gen_random_uuid(),
    project_id     uuid         NOT NULL,
    user_id        uuid         NOT NULL,  -- bsf-auth, sans FK : un alternant actif (RG-09)
    project_role   varchar(50)  NOT NULL,  -- même nom que le Passeport (D-072)
    assigned_at    timestamptz  NOT NULL DEFAULT now(),
    assigned_by    uuid         NOT NULL,  -- bsf-auth, sans FK : le référent du cadre (RG-08)
    reason         varchar(2000) NOT NULL,
    removed_at     timestamptz,
    removed_by     uuid,                   -- bsf-auth, sans FK
    removal_reason varchar(2000),
    CONSTRAINT team_member_pk PRIMARY KEY (id),
    CONSTRAINT team_member_project_fk FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT team_member_project_role_not_blank CHECK (char_length(btrim(project_role)) > 0),
    CONSTRAINT team_member_reason_not_blank CHECK (char_length(btrim(reason)) > 0),
    CONSTRAINT team_member_removed_after_assigned CHECK (removed_at IS NULL OR removed_at >= assigned_at),
    -- Un retrait porte toujours son auteur et son motif, et seulement un retrait.
    CONSTRAINT team_member_removed_by_iff_removed CHECK ((removed_at IS NULL) = (removed_by IS NULL)),
    CONSTRAINT team_member_removal_reason_iff_removed CHECK ((removed_at IS NULL) = (removal_reason IS NULL)),
    CONSTRAINT team_member_removal_reason_not_blank CHECK (
        removal_reason IS NULL OR char_length(btrim(removal_reason)) > 0)
);

-- RG-06 : au plus une affectation active par alternant, tous projets confondus.
CREATE UNIQUE INDEX team_member_one_active_assignment_uq ON team_member (user_id) WHERE removed_at IS NULL;
CREATE INDEX team_member_active_by_project_idx ON team_member (project_id) WHERE removed_at IS NULL;

-- ---------------------------------------------------------------------------------------------------------
-- Compétences ciblées par un projet, référencées par leur CODE dans le Référentiel (D-084). §6.7
-- Aucun libellé n'est stocké (règle 3) ; ni niveau ni type de preuve depuis D-075.
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE expected_skill (
    project_id    uuid        NOT NULL,
    skill_code    varchar(64) NOT NULL,
    proof_details varchar(500),
    created_by    uuid        NOT NULL,  -- bsf-auth, sans FK : référent du cadre ou responsable pédagogique
    created_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT expected_skill_pk PRIMARY KEY (project_id, skill_code),
    CONSTRAINT expected_skill_project_fk FOREIGN KEY (project_id) REFERENCES project (id),
    -- Format du code publié par le Référentiel ([A-Za-z0-9_], 64 au plus), mis en majuscules par le serveur
    -- avant enregistrement (RG-16, §3.12). Refuse aussi, par construction, un libellé stocké par erreur.
    CONSTRAINT expected_skill_code_format CHECK (skill_code ~ '^[A-Z0-9_]+$')
);

-- ---------------------------------------------------------------------------------------------------------
-- Livrables, rattachés à un jalon du MÊME projet (RG-13). §6.8
-- Les contributeurs ne sont pas stockés : ils se calculent depuis team_member (RG-28, D-070).
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE deliverable (
    id           uuid         NOT NULL DEFAULT gen_random_uuid(),
    project_id   uuid         NOT NULL,
    milestone_id uuid         NOT NULL,
    title        varchar(200) NOT NULL,
    created_by   uuid         NOT NULL,  -- bsf-auth, sans FK : un membre actif
    created_at   timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT deliverable_pk PRIMARY KEY (id),
    CONSTRAINT deliverable_title_not_blank CHECK (char_length(btrim(title)) > 0),
    CONSTRAINT deliverable_project_fk FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT deliverable_milestone_same_project_fk FOREIGN KEY (milestone_id, project_id)
        REFERENCES milestone (id, project_id),
    CONSTRAINT deliverable_milestone_title_uq UNIQUE (milestone_id, title)
);

CREATE INDEX deliverable_project_idx ON deliverable (project_id);

-- ---------------------------------------------------------------------------------------------------------
-- Versions d'un livrable : c'est la version qui porte le statut. §6.9
-- Une référence, pas un fichier (D-010).
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE deliverable_version (
    id             uuid          NOT NULL DEFAULT gen_random_uuid(),
    deliverable_id uuid          NOT NULL,
    version_number smallint      NOT NULL,
    url            varchar(2048) NOT NULL,
    submitted_by   uuid          NOT NULL,  -- bsf-auth, sans FK
    submitted_at   timestamptz   NOT NULL DEFAULT now(),
    status         varchar(30)   NOT NULL DEFAULT 'DEPOSE',
    CONSTRAINT deliverable_version_pk PRIMARY KEY (id),
    CONSTRAINT deliverable_version_deliverable_fk FOREIGN KEY (deliverable_id) REFERENCES deliverable (id),
    CONSTRAINT deliverable_version_number_positive CHECK (version_number >= 1),
    CONSTRAINT deliverable_version_number_uq UNIQUE (deliverable_id, version_number),
    -- http et https seulement : refuse javascript:, data:, file:… Jamais récupérée côté serveur.
    CONSTRAINT deliverable_version_url_http CHECK (url ~ '^https?://'),
    -- Trois statuts (§3.4).
    CONSTRAINT deliverable_version_status_check CHECK (status IN ('DEPOSE', 'VALIDE', 'REFUSE'))
);

-- ---------------------------------------------------------------------------------------------------------
-- Décisions : historique unique et IMMUABLE de toutes les transitions (RG-14). §6.10
-- Exactement un objet parmi sujet, projet, version de livrable, avec de vraies clés étrangères.
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE decision (
    id                     uuid          NOT NULL DEFAULT gen_random_uuid(),
    subject_id             uuid,
    project_id             uuid,
    deliverable_version_id uuid,
    status_before          varchar(30),  -- NULL : création de l'objet
    status_after           varchar(30)   NOT NULL,
    reason                 varchar(2000),
    author_id              uuid          NOT NULL,  -- bsf-auth, sans FK ; jamais le porteur de l'objet (D-053)
    created_at             timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT decision_pk PRIMARY KEY (id),
    CONSTRAINT decision_subject_fk FOREIGN KEY (subject_id) REFERENCES subject (id),
    CONSTRAINT decision_project_fk FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT decision_deliverable_version_fk FOREIGN KEY (deliverable_version_id)
        REFERENCES deliverable_version (id),
    CONSTRAINT decision_exactly_one_object CHECK (num_nonnulls(subject_id, project_id, deliverable_version_id) = 1),
    -- Les statuts appartiennent à l'objet : un sujet ne passe pas à EN_COURS.
    CONSTRAINT decision_status_matches_object CHECK (
        (subject_id IS NOT NULL
            AND status_after IN ('DEPOSE', 'COMPLEMENT_DEMANDE', 'PREQUALIFIE', 'ORIENTE', 'AJOURNE', 'REFUSE')
            AND (status_before IS NULL OR status_before IN (
                'DEPOSE', 'COMPLEMENT_DEMANDE', 'PREQUALIFIE', 'ORIENTE', 'AJOURNE', 'REFUSE')))
        OR (project_id IS NOT NULL
            AND status_after IN ('CADRE', 'EQUIPE_AFFECTEE', 'EN_COURS', 'TERMINE', 'ABANDONNE', 'CAPITALISE')
            AND (status_before IS NULL OR status_before IN (
                'CADRE', 'EQUIPE_AFFECTEE', 'EN_COURS', 'TERMINE', 'ABANDONNE', 'CAPITALISE')))
        OR (deliverable_version_id IS NOT NULL
            AND status_after IN ('DEPOSE', 'VALIDE', 'REFUSE')
            AND (status_before IS NULL OR status_before IN ('DEPOSE', 'VALIDE', 'REFUSE')))),
    -- RG-15 : motif obligatoire pour ces cinq statuts.
    CONSTRAINT decision_reason_required CHECK (
        status_after NOT IN ('COMPLEMENT_DEMANDE', 'REFUSE', 'AJOURNE', 'ABANDONNE', 'ORIENTE')
        OR (reason IS NOT NULL AND char_length(btrim(reason)) > 0))
);

CREATE INDEX decision_subject_idx ON decision (subject_id) WHERE subject_id IS NOT NULL;
CREATE INDEX decision_project_idx ON decision (project_id) WHERE project_id IS NOT NULL;
CREATE INDEX decision_deliverable_version_idx ON decision (deliverable_version_id)
    WHERE deliverable_version_id IS NOT NULL;

-- ---------------------------------------------------------------------------------------------------------
-- Risques et blocages d'un projet. Hors moteur de statuts : aucune décision n'est écrite. §6.11
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE risk (
    id          uuid          NOT NULL DEFAULT gen_random_uuid(),
    project_id  uuid          NOT NULL,
    kind        varchar(10)   NOT NULL DEFAULT 'RISQUE',
    label       varchar(200)  NOT NULL,
    description varchar(2000),
    probability smallint,
    impact      smallint,
    mitigation  varchar(2000),
    state       varchar(10)   NOT NULL DEFAULT 'OUVERT',
    closed_at   timestamptz,
    created_by  uuid          NOT NULL,  -- bsf-auth, sans FK
    created_at  timestamptz   NOT NULL DEFAULT now(),
    updated_at  timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT risk_pk PRIMARY KEY (id),
    CONSTRAINT risk_project_fk FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT risk_label_not_blank CHECK (char_length(btrim(label)) > 0),
    CONSTRAINT risk_kind_check CHECK (kind IN ('RISQUE', 'BLOCAGE')),
    CONSTRAINT risk_state_check CHECK (state IN ('OUVERT', 'CLOS')),
    CONSTRAINT risk_probability_range CHECK (probability BETWEEN 1 AND 3),
    CONSTRAINT risk_impact_range CHECK (impact BETWEEN 1 AND 3),
    -- Un risque se cote ; un blocage est un risque déjà réalisé.
    CONSTRAINT risk_scored_when_risk CHECK (kind <> 'RISQUE' OR (probability IS NOT NULL AND impact IS NOT NULL)),
    CONSTRAINT risk_closed_at_iff_closed CHECK ((state = 'CLOS') = (closed_at IS NOT NULL))
);

CREATE INDEX risk_project_idx ON risk (project_id);

-- ---------------------------------------------------------------------------------------------------------
-- Commentaires sur un sujet ou un projet : non modifiables, non supprimables. §6.12
-- ---------------------------------------------------------------------------------------------------------
CREATE TABLE comment (
    id         uuid          NOT NULL DEFAULT gen_random_uuid(),
    subject_id uuid,
    project_id uuid,
    author_id  uuid          NOT NULL,  -- bsf-auth, sans FK
    content    varchar(4000) NOT NULL,
    created_at timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT comment_pk PRIMARY KEY (id),
    CONSTRAINT comment_subject_fk FOREIGN KEY (subject_id) REFERENCES subject (id),
    CONSTRAINT comment_project_fk FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT comment_exactly_one_object CHECK (num_nonnulls(subject_id, project_id) = 1),
    CONSTRAINT comment_content_not_blank CHECK (char_length(btrim(content)) > 0)
);

CREATE INDEX comment_subject_idx ON comment (subject_id) WHERE subject_id IS NOT NULL;
CREATE INDEX comment_project_idx ON comment (project_id) WHERE project_id IS NOT NULL;
