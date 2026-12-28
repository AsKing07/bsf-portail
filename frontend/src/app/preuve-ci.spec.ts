// Échoue exprès : prouve que la CI bloque la fusion (BSF-101). Ne pas fusionner.
describe('Preuve de la CI', () => {
  it('échoue exprès', () => {
    expect(1 + 1).toBe(3);
  });
});
