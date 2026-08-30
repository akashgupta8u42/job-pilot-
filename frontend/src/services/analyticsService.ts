import api from './api.js';
import {
  FunnelStatsResponse,
  SkillAnalyticsResponse,
  VelocityResponse,
} from '../types/analytics.js';

export const analyticsService = {
  async getFunnel(): Promise<FunnelStatsResponse> {
    const response = await api.get<FunnelStatsResponse>('/analytics/funnel');
    return response.data;
  },

  async getSkills(): Promise<SkillAnalyticsResponse> {
    const response = await api.get<SkillAnalyticsResponse>('/analytics/skills');
    return response.data;
  },

  async getVelocity(timeframe: 'weekly' | 'monthly' = 'weekly'): Promise<VelocityResponse> {
    const response = await api.get<VelocityResponse>('/analytics/velocity', {
      params: { timeframe },
    });
    return response.data;
  },
};
