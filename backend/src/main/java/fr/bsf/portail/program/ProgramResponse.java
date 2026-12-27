package fr.bsf.portail.program;

/** Ce que l'API renvoie : jamais l'entité elle-même, pour que la table puisse changer sans casser le front. */
record ProgramResponse(String code, String label, boolean active) {

    static ProgramResponse of(Program program) {
        return new ProgramResponse(program.code(), program.label(), program.active());
    }
}
