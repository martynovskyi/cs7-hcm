export type AccountStatus = 'new' | 'active' | 'disabled';

export interface Account {
  id: number;
  login: string;
  name: string | null;
  surname: string | null;
  email: string | null;
  status: AccountStatus;
}

export interface AccountDetailData extends Account {
  created_at: string;
  created_by: number;
  updated_at: string;
  updated_by: number;
  roles: string[];
}

export type EditableAccount = Pick<Account, 'id' | 'login' | 'email' | 'name' | 'surname'>;

export interface AccountsPage {
  data: Account[];
  total: number;
  page: number;
  limit: number;
}

export interface Role {
  id: number;
  name: string;
}
