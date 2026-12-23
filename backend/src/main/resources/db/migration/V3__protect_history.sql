-- BSF-53 — Ce que la base garantit elle-même, quel que soit le code qui l'appelle.
--
-- 1. Les décisions et les commentaires sont immuables (RG-14, §6.12) : toute modification ou suppression
--    est refusée, y compris pour le propriétaire de la base. Un trigger, et pas seulement un droit retiré,
--    parce qu'un droit se rend par erreur et qu'un trigger se voit dans le schéma.
-- 2. updated_at suit chaque modification, quel que soit l'outil d'accès aux données retenu plus tard.

CREATE FUNCTION forbid_change() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'La table % est en écriture seule : % refusé (historique immuable).', TG_TABLE_NAME, TG_OP
        USING ERRCODE = 'restrict_violation';
END;
$$;

CREATE TRIGGER decision_immutable
    BEFORE UPDATE OR DELETE ON decision
    FOR EACH ROW EXECUTE FUNCTION forbid_change();
CREATE TRIGGER decision_no_truncate
    BEFORE TRUNCATE ON decision
    FOR EACH STATEMENT EXECUTE FUNCTION forbid_change();

CREATE TRIGGER comment_immutable
    BEFORE UPDATE OR DELETE ON comment
    FOR EACH ROW EXECUTE FUNCTION forbid_change();
CREATE TRIGGER comment_no_truncate
    BEFORE TRUNCATE ON comment
    FOR EACH STATEMENT EXECUTE FUNCTION forbid_change();

CREATE FUNCTION touch_updated_at() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END;
$$;

CREATE TRIGGER subject_touch_updated_at
    BEFORE UPDATE ON subject
    FOR EACH ROW EXECUTE FUNCTION touch_updated_at();
CREATE TRIGGER project_touch_updated_at
    BEFORE UPDATE ON project
    FOR EACH ROW EXECUTE FUNCTION touch_updated_at();
CREATE TRIGGER risk_touch_updated_at
    BEFORE UPDATE ON risk
    FOR EACH ROW EXECUTE FUNCTION touch_updated_at();
