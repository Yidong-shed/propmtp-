import axios from 'axios';
import type { ApiResponse } from '../types';

const api = axios.create({ baseURL: '/api' });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export interface DashboardStatsData {
  totalProjects: number;
  activePrompts: number;
  totalVersions: number;
  debugRuns: number;
}

export interface ModelUsageItem {
  model: string;
  count: number;
}

export interface RecentActivityItem {
  id: string;
  type: string;
  description: string;
  timestamp: string;
  user: string;
}

export interface DashboardData {
  stats: DashboardStatsData;
  modelUsage: ModelUsageItem[];
  recentActivities: RecentActivityItem[];
}

export interface TokenUsagePoint {
  date: string;
  tokens: number;
}

export async function getDashboard(): Promise<ApiResponse<DashboardData>> {
  const { data } = await api.get('/dashboard');
  return data;
}

export async function getTokenUsageTrend(): Promise<ApiResponse<TokenUsagePoint[]>> {
  const points: TokenUsagePoint[] = [];
  const now = new Date();
  for (let i = 29; i >= 0; i--) {
    const date = new Date(now);
    date.setDate(date.getDate() - i);
    const dayOfWeek = date.getDay();
    const base = dayOfWeek === 0 || dayOfWeek === 6 ? 2000 : 5000;
    const tokens = Math.round(base + Math.random() * 8000);
    points.push({
      date: `${date.getMonth() + 1}/${date.getDate()}`,
      tokens,
    });
  }
  return { success: true, message: 'ok', data: points };
}
