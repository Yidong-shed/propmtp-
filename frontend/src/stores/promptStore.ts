import { create } from 'zustand';
import type { PromptResponse, PromptVersionResponse } from '../types';
import { promptApi } from '../api/client';

interface PromptState {
  prompts: PromptResponse[];
  current: PromptResponse | null;
  versions: PromptVersionResponse[];
  loading: boolean;
  fetchList: (projectId: string) => Promise<void>;
  fetchOne: (id: string) => Promise<void>;
  create: (projectId: string, body: {
    name: string;
    description?: string;
    category?: string;
    tags?: string[];
    variableSchema?: string;
    content: string;
    defaultModel?: string;
  }) => Promise<PromptResponse>;
  update: (id: string, body: {
    name?: string;
    description?: string;
    category?: string;
    tags?: string[];
    variableSchema?: string;
    content?: string;
    changelog?: string;
    defaultModel?: string;
  }) => Promise<void>;
  fetchVersions: (promptId: string) => Promise<void>;
  rollback: (promptId: string, versionId: string) => Promise<void>;
}

export const usePromptStore = create<PromptState>((set) => ({
  prompts: [],
  current: null,
  versions: [],
  loading: false,

  fetchList: async (projectId) => {
    set({ loading: true });
    try {
      const { data: res } = await promptApi.list(projectId);
      set({ prompts: res.data, loading: false });
    } catch {
      set({ loading: false });
    }
  },

  fetchOne: async (id) => {
    set({ loading: true });
    try {
      const { data: res } = await promptApi.get(id);
      set({ current: res.data, loading: false });
    } catch {
      set({ loading: false });
    }
  },

  create: async (projectId, body) => {
    const { data: res } = await promptApi.create(projectId, body);
    set((s) => ({ prompts: [res.data, ...s.prompts] }));
    return res.data;
  },

  update: async (id, body) => {
    const { data: res } = await promptApi.update(id, body);
    set((s) => ({
      current: res.data,
      prompts: s.prompts.map((p) => (p.id === id ? res.data : p)),
    }));
  },

  fetchVersions: async (promptId) => {
    const { data: res } = await promptApi.getVersions(promptId);
    set({ versions: res.data });
  },

  rollback: async (promptId, versionId) => {
    const { data: res } = await promptApi.rollback(promptId, versionId);
    set((s) => ({
      current: res.data,
      prompts: s.prompts.map((p) => (p.id === promptId ? res.data : p)),
    }));
  },
}));
