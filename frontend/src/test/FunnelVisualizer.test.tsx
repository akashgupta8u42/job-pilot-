import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { FunnelVisualizer } from '../components/analytics/FunnelVisualizer.js';
import { FunnelStatsResponse } from '../types/analytics.js';

describe('FunnelVisualizer', () => {
  const mockFunnel: FunnelStatsResponse = {
    totalApplications: 10,
    appliedCount: 10,
    screeningCount: 7,
    interviewingCount: 4,
    offerCount: 2,
    acceptedCount: 1,
    rejectedCount: 0,
    withdrawnCount: 0,
    screeningRate: 70.0,
    interviewRate: 40.0,
    offerRate: 20.0,
    acceptanceRate: 10.0,
    stageBreakdown: {
      APPLIED: 3,
      SCREENING: 3,
      INTERVIEWING: 2,
      OFFER: 1,
      ACCEPTED: 1,
      WISHLIST: 0,
      REJECTED: 0,
      WITHDRAWN: 0,
    },
  };

  it('renders funnel stages with conversion percentages', () => {
    render(<FunnelVisualizer funnel={mockFunnel} />);

    expect(screen.getByText('Applied')).toBeInTheDocument();
    expect(screen.getByText('Screening')).toBeInTheDocument();
    expect(screen.getByText('70.0%')).toBeInTheDocument();
    expect(screen.getByText('40.0%')).toBeInTheDocument();
    expect(screen.getByText('20.0%')).toBeInTheDocument();
    expect(screen.getByText('10.0%')).toBeInTheDocument();
    expect(screen.getByText('Current Pipeline Distribution')).toBeInTheDocument();
  });
});
