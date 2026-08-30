import React, { useEffect, useState, useCallback } from 'react';
import { analyticsService } from '../services/analyticsService.js';
import {
  FunnelStatsResponse,
  SkillAnalyticsResponse,
  VelocityResponse,
} from '../types/analytics.js';
import { PageHeader } from '../components/layout/PageHeader.js';
import { Card, Alert } from '../components/common/index.js';
import {
  FunnelVisualizer,
  SkillDemandChart,
  VelocityChart,
} from '../components/analytics/index.js';

export const AnalyticsPage: React.FC = () => {
  const [funnel, setFunnel] = useState<FunnelStatsResponse | null>(null);
  const [skills, setSkills] = useState<SkillAnalyticsResponse | null>(null);
  const [velocity, setVelocity] = useState<VelocityResponse | null>(null);
  const [velocityTimeframe, setVelocityTimeframe] = useState<'weekly' | 'monthly'>('weekly');

  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchAnalytics = useCallback(async (tf: 'weekly' | 'monthly') => {
    setIsLoading(true);
    setError(null);
    try {
      const [funnelData, skillsData, velocityData] = await Promise.all([
        analyticsService.getFunnel(),
        analyticsService.getSkills(),
        analyticsService.getVelocity(tf),
      ]);
      setFunnel(funnelData);
      setSkills(skillsData);
      setVelocity(velocityData);
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message || 'Failed to aggregate recruitment analytics.'
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchAnalytics(velocityTimeframe);
  }, [fetchAnalytics, velocityTimeframe]);

  const handleTimeframeChange = async (tf: 'weekly' | 'monthly') => {
    setVelocityTimeframe(tf);
    try {
      const v = await analyticsService.getVelocity(tf);
      setVelocity(v);
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(axiosError.response?.data?.message || 'Failed to refresh velocity timeframe.');
    }
  };

  return (
    <div className="space-y-6 animate-fade-in pb-8">
      <PageHeader
        title="Placement Analytics & Insights"
        subtitle="Deep recruitment conversion funnel, in-demand skill gap analysis, and application submission velocity"
        breadcrumbs={[{ label: 'Workspace', href: '/dashboard' }, { label: 'Analytics' }]}
      />

      {error && (
        <Alert variant="error" onClose={() => setError(null)}>
          {error}
        </Alert>
      )}

      {isLoading || !funnel || !skills || !velocity ? (
        <div className="space-y-6">
          <div className="p-6 bg-white rounded-2xl border border-slate-200/80 h-56 animate-pulse" />
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="p-6 bg-white rounded-2xl border border-slate-200/80 h-72 animate-pulse" />
            <div className="p-6 bg-white rounded-2xl border border-slate-200/80 h-72 animate-pulse" />
          </div>
        </div>
      ) : (
        <div className="space-y-6">
          {/* Funnel Conversion Analytics */}
          <Card
            title="Application Funnel Conversion"
            subtitle="Stage-by-stage progression rates from initial submission to job offer acceptance"
          >
            <FunnelVisualizer funnel={funnel} />
          </Card>

          {/* Skill Demand vs Primary Resume Coverage & Application Velocity */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            {/* Skill Demand Frequency */}
            <Card
              title="Target Skill Demand & Market Gaps"
              subtitle="Top demanded skills across target jobs matched against primary candidate resume"
            >
              <SkillDemandChart skills={skills} />
            </Card>

            {/* Application Velocity Timeline */}
            <Card
              title="Application Submission Velocity"
              subtitle="Weekly and monthly application throughput and average recruiter response time"
            >
              <VelocityChart
                velocity={velocity}
                timeframe={velocityTimeframe}
                onTimeframeChange={handleTimeframeChange}
              />
            </Card>
          </div>
        </div>
      )}
    </div>
  );
};
