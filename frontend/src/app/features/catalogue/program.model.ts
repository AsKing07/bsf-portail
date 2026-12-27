/** Une formation, telle que la renvoie `GET /api/v1/programs`. */
export interface Program {
  code: string;
  label: string;
  active: boolean;
}
