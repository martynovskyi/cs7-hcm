// An inactive position stays in the employments that have it, but cannot be chosen for others.
export type PositionStatus = 'active' | 'inactive';

export interface Position {
  id: number;
  name: string;
  status: PositionStatus;
}

export type SavePositionBody = Omit<Position, 'id' | 'status'>;
