export interface UserInfo {
  id: string;
  username: string;
  email: string;
  avatarUrl: string | null;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserInfo;
}

export interface ApiResponse<T> {
  success: boolean;
  message: string | null;
  data: T;
}

export interface ProjectResponse {
  id: string;
  name: string;
  description: string | null;
  owner: { id: string; username: string };
  members: MemberInfo[];
  promptCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface MemberInfo {
  id: string;
  username: string;
  email: string;
  role: 'OWNER' | 'EDITOR' | 'VIEWER';
  joinedAt: string;
}

export interface PromptResponse {
  id: string;
  projectId: string;
  name: string;
  description: string | null;
  category: string | null;
  tags: string[] | null;
  variableSchema: string | null;
  content: string | null;
  currentVersionNumber: number | null;
  currentVersionId: string | null;
  defaultModel: string | null;
  environment: string;
  createdAt: string;
  updatedAt: string;
}

export interface PromptVersionResponse {
  id: string;
  promptId: string;
  versionNumber: number;
  content: string;
  changelog: string | null;
  createdBy: string | null;
  isCurrent: boolean;
  createdAt: string;
}

export interface LLMChatResponse {
  model: string;
  content: string;
  promptTokens: number;
  completionTokens: number;
  totalTokens: number;
  latencyMs: number;
}
