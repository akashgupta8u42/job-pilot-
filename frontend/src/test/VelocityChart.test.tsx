import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { VelocityChart } from '../components/analytics/VelocityChart.js';
import { VelocityResponse } from '../types/analytics.js';

describe('VelocityChart', () => {
  const mockVelocity: VelocityResponse = {
    timeframe: 'weekly',
    totalSubmitted: 14,
    averageResponseTimeDays: 4.2,
    averagePerPeriod: 7.0,
    velocityPoints: [
      {
        period: '2026-W33',
        label: 'W33',
        startDate: '2026-08-10',
        endDate: '2026-08-16',
        applicationCount: 5,
      },
      {
        period: '2026-W34',
        label: 'W34',
        startDate: '2026-08-17',
        endDate: '2026-08-23',
        applicationCount: 9,
      },
    ],
  };

  it('renders velocity metrics and allows timeframe toggle', () => {
    const handleTimeframeChange = vi.fn();

    render(
      <VelocityChart
        velocity={mockVelocity}
        timeframe="weekly"
        onTimeframeChange={handleTimeframeChange}
      />
    );

    expect(screen.getByText('14')).toBeInTheDocument();
    expect(screen.getByText('4.2 days')).toBeInTheDocument();
    expect(screen.getByText('W33')).toBeInTheDocument();
    expect(screen.getByText('W34')).toBeInTheDocument();

    const monthlyButton = screen.getByRole('button', { name: /Monthly \(6 Mos\)/i });
    fireEvent.click(monthlyButton);

    expect(handleTimeframeChange).toHaveBeenCalledWith('monthly');
  });
});
