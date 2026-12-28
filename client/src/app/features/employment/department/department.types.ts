// An inactive department stays in the employments that have it, but cannot be chosen for others.
export type DepartmentStatus = 'active' | 'inactive';

export interface Department {
  id: number;
  name: string;
  short_name: string | null; // abbreviation
  status: DepartmentStatus;
}

// Sent whole on both create and update: null clears the short name.
export type SaveDepartmentBody = Omit<Department, 'id' | 'status'>;
