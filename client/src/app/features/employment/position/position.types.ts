export interface Position {
  id: number;
  name: string;
}

export type SavePositionBody = Omit<Position, 'id'>;
