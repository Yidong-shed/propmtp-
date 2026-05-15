import { create } from 'zustand';
import type { ProjectResponse } from '../types';
import { projectApi } from '../api/client';

interface ProjectState {
  projects: ProjectResponse[];
  current: ProjectResponse | null;
  loading: boolean;
  fetchList: () => Promise<void>;
  fetchOne: (id: string) => Promise<void>;
  create: (name: string, description?: string) => Promise<ProjectResponse>;
  update: (id: string, body: { name?: string; description?: string }) => Promise<void>;
  remove: (id: string) => Promise<void>;
}

export const useProjectStore = create<ProjectState>((set) => ({
  projects: [],
  current: null,
  loading: false,

  fetchList: async () => {
    set({ loading: true });
    try {
      const { data: res } = await projectApi.list();
      set({ projects: res.data, loading: false });
    } catch {
      set({ loading: false });
    }
  },

  fetchOne: async (id) => {
    set({ loading: true });
    try {
      const { data: res } = await projectApi.get(id);
      set({ current: res.data, loading: false });
    } catch {
      set({ loading: false });
    }
  },

  create: async (name, description) => {
    const { data: res } = await projectApi.create({ name, description });
    set((s) => ({ projects: [res.data, ...s.projects] }));
    return res.data;
  },

  update: async (id, body) => {
    const { data: res } = await projectApi.update(id, body);
    set((s) => ({
      current: res.data,
      projects: s.projects.map((p) => (p.id === id ? res.data : p)),
    }));
  },

  remove: async (id) => {
    await projectApi.delete(id);
    set((s) => ({
      projects: s.projects.filter((p) => p.id !== id),
      current: s.current?.id === id ? null : s.current,
    }));
  },
}));
