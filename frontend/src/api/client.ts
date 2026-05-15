import axios from 'axios';
import type {
  ApiResponse,
  AuthResponse,
  ProjectResponse,
  PromptResponse,
  UserInfo,
  PromptVersionResponse,
  LLMChatResponse,
  MemberInfo,
} from '../types';

const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (res) => res,
  async (error) => {
    const original = error.config;
    if (error.response?.status === 401 && !original._retry) {
      original._retry = true;
      const refreshToken = localStorage.getItem('refreshToken');
      if (refreshToken) {
        try {
          const { data } = await axios.post('/api/auth/refresh', { refreshToken });
          const auth: AuthResponse = data.data;
          localStorage.setItem('accessToken', auth.accessToken);
          localStorage.setItem('refreshToken', auth.refreshToken);
          original.headers.Authorization = `Bearer ${auth.accessToken}`;
          return api(original);
        } catch {
          localStorage.clear();
          window.location.href = '/login';
        }
      }
    }
    return Promise.reject(error);
  }
);

// Auth
export const authApi = {
  register: (body: { username: string; password: string; email?: string }) =>
    api.post<ApiResponse<AuthResponse>>('/auth/register', body),
  login: (body: { username: string; password: string }) =>
    api.post<ApiResponse<AuthResponse>>('/auth/login', body),
  refresh: (refreshToken: string) =>
    api.post<ApiResponse<AuthResponse>>('/auth/refresh', { refreshToken }),
  logout: (refreshToken: string) =>
    api.post<ApiResponse<null>>('/auth/logout', { refreshToken }),
  me: () => api.get<ApiResponse<AuthResponse['user']>>('/auth/me'),
  listUsers: () => api.get<ApiResponse<UserInfo[]>>('/auth/users'),
};

// Projects
export const projectApi = {
  list: () => api.get<ApiResponse<ProjectResponse[]>>('/projects'),
  get: (id: string) => api.get<ApiResponse<ProjectResponse>>(`/projects/${id}`),
  create: (body: { name: string; description?: string }) =>
    api.post<ApiResponse<ProjectResponse>>('/projects', body),
  update: (id: string, body: { name?: string; description?: string }) =>
    api.put<ApiResponse<ProjectResponse>>(`/projects/${id}`, body),
  delete: (id: string) => api.delete<ApiResponse<null>>(`/projects/${id}`),
  addMember: (projectId: string, body: { username: string; role: string }) =>
    api.post<ApiResponse<ProjectResponse>>(`/projects/${projectId}/members`, body),
  removeMember: (projectId: string, userId: string) =>
    api.delete<ApiResponse<ProjectResponse>>(`/projects/${projectId}/members/${userId}`),
  getMembers: (projectId: string) =>
    api.get<ApiResponse<MemberInfo[]>>(`/projects/${projectId}/members`),
};

// Prompts
export const promptApi = {
  list: (projectId: string) =>
    api.get<ApiResponse<PromptResponse[]>>(`/projects/${projectId}/prompts`),
  get: (id: string) => api.get<ApiResponse<PromptResponse>>(`/prompts/${id}`),
  create: (projectId: string, body: {
    name: string;
    description?: string;
    category?: string;
    tags?: string[];
    variableSchema?: string;
    content: string;
    defaultModel?: string;
  }) => api.post<ApiResponse<PromptResponse>>(`/projects/${projectId}/prompts`, body),
  update: (id: string, body: {
    name?: string;
    description?: string;
    category?: string;
    tags?: string[];
    variableSchema?: string;
    content?: string;
    changelog?: string;
    defaultModel?: string;
  }) => api.put<ApiResponse<PromptResponse>>(`/prompts/${id}`, body),
  getVersions: (promptId: string) =>
    api.get<ApiResponse<PromptVersionResponse[]>>(`/prompts/${promptId}/versions`),
  rollback: (promptId: string, versionId: string) =>
    api.post<ApiResponse<PromptResponse>>(`/prompts/${promptId}/rollback/${versionId}`),
  diff: (promptId: string, a: string, b: string) =>
    api.get<ApiResponse<{ versionA: PromptVersionResponse; versionB: PromptVersionResponse }>>(
      `/prompts/${promptId}/diff?a=${a}&b=${b}`
    ),
};

// Debug
export const debugApi = {
  run: (body: {
    promptId: string;
    versionId?: string;
    model: string;
    parameters?: Record<string, unknown>;
    inputVariables?: Record<string, unknown>;
  }) => api.post<ApiResponse<LLMChatResponse>>('/debug/run', body),
};
