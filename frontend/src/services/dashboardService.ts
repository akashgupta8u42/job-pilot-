import api from './api.js';
import { DashboardSummaryResponse } from '../types/analytics.js';

export const dashboardService = {
  async getSummary(): Promise<DashboardSummaryResponse> {
    const response = await api.get<DashboardSummaryResponse>('/dashboard/summary');
    return response.data;
  },
};
