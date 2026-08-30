import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { SkillDemandChart } from '../components/analytics/SkillDemandChart.js';
import { SkillAnalyticsResponse } from '../types/analytics.js';

describe('SkillDemandChart', () => {
  const mockSkills: SkillAnalyticsResponse = {
    totalJobsAnalyzed: 8,
    totalUniqueSkills: 15,
    matchedSkillsCount: 10,
    missingSkillsCount: 5,
    topDemandedSkills: [
      {
        skillName: 'Java',
        jobCount: 7,
        demandPercentage: 87.5,
        inPrimaryResume: true,
      },
      {
        skillName: 'Kubernetes',
        jobCount: 5,
        demandPercentage: 62.5,
        inPrimaryResume: false,
      },
    ],
  };

  it('renders top demanded skills with resume coverage badges', () => {
    render(<SkillDemandChart skills={mockSkills} />);

    expect(screen.getByText('Java')).toBeInTheDocument();
    expect(screen.getByText('87.5%')).toBeInTheDocument();
    expect(screen.getByText('In Resume')).toBeInTheDocument();

    expect(screen.getByText('Kubernetes')).toBeInTheDocument();
    expect(screen.getByText('62.5%')).toBeInTheDocument();
    expect(screen.getByText('Skill Gap')).toBeInTheDocument();
  });
});
