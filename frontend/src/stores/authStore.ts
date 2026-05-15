import { create } from 'zustand';
import type { UserInfo } from '../types';
import { authApi } from '../api/client';

interface AuthState {
  user: UserInfo | null;
  loading: boolean;
  login: (username: string, password: string) => Promise<void>;
  register: (username: string, password: string, email?: string) => Promise<void>;
  logout: () => Promise<void>;
  fetchMe: () => Promise<void>;
}

export const useAuthStore = create<AuthState>((set) => ({
  user: null,
  loading: false,

  login: async (username, password) => {
    const { data: res } = await authApi.login({ username, password });
    const auth = res.data;
    localStorage.setItem('accessToken', auth.accessToken);
    localStorage.setItem('refreshToken', auth.refreshToken);
    set({ user: auth.user });
  },

  register: async (username, password, email) => {
    const { data: res } = await authApi.register({ username, password, email });
    const auth = res.data;
    localStorage.setItem('accessToken', auth.accessToken);
    localStorage.setItem('refreshToken', auth.refreshToken);
    set({ user: auth.user });
  },

  logout: async () => {
    const token = localStorage.getItem('refreshToken');
    if (token) {
      await authApi.logout(token).catch(() => {});
    }
    localStorage.clear();
    set({ user: null });
  },

  fetchMe: async () => {
    const token = localStorage.getItem('accessToken');
    if (!token) return;
    try {
      set({ loading: true });
      const { data: res } = await authApi.me();
      set({ user: res.data });
    } catch {
      localStorage.clear();
      set({ user: null });
    } finally {
      set({ loading: false });
    }
  },
}));
