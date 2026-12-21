import { roleLabel } from './roles';

describe('roleLabel', () => {
  it('traduit chaque code du catalogue MVP', () => {
    expect(roleLabel('ALTERNANT')).toBe('Alternant');
    expect(roleLabel('REFERENT_M2I')).toBe('Référent M2I');
    expect(roleLabel('RESPONSABLE_PEDAGOGIQUE')).toBe('Responsable pédagogique');
  });

  it('affiche tel quel un code inconnu, pour ne rien masquer', () => {
    expect(roleLabel('NOUVEAU_ROLE')).toBe('NOUVEAU_ROLE');
  });
});
