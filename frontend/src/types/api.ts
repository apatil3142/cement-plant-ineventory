export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ProblemDetail {
  title?: string;
  status?: number;
  detail?: string;
  errorCode?: string;
  timestamp?: string;
  fieldErrors?: Record<string, string>;
}

export interface PlantDto {
  id: number;
  code: string;
  name: string;
  location: string | null;
  active: boolean;
}

export interface UserProfile {
  id: number;
  username: string;
  email: string;
  fullName: string;
  plantId: number;
  plantCode: string;
  plantName: string;
  active: boolean;
  roles: string[];
  permissions: string[];
  createdAt: string;
}

export interface RoleDto {
  id: number;
  name: string;
  description: string | null;
  permissions: string[];
}

export interface AuthResponse {
  accessToken: string;
  expiresInSeconds: number;
  user: UserProfile;
}
