import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, act } from '@testing-library/react';
import { BrowserRouter } from 'react-router-dom';
import { DashboardPage } from '../pages/DashboardPage.js';
import { dashboardService } from '../services/dashboardService.js';
import { resumeService } from '../services/resumeService.js';
import { jobService } from '../services/jobService.js';

vi.mock('../services/dashboardService.js', () => ({
  dashboardService: {
    getSummary: vi.fn(),
  },
}));

vi.mock('../services/resumeService.js', () => ({
  resumeService: {
    getResumes: vi.fn(),
  },
}));

vi.mock('../services/jobService.js', () => ({
  jobService: {
    getJobs: vi.fn(),
  },
}));

describe('DashboardPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders KPI summary cards and upcoming interviews', async () => {
    vi.mocked(dashboardService.getSummary).mockResolvedValueOnce({
      totalApplications: 12,
      activeApplications: 8,
      activeInterviews: 3,
      offersReceived: 2,
      averageMatchScore: 84,
      upcomingInterviews: [
        {
          id: 'intw-1',
          applicationId: 'app-1',
          jobTitle: 'Principal Engineer',
          company: 'Datadog',
          roundName: 'System Architecture & Scale',
          interviewType: 'SYSTEM_DESIGN',
          scheduledAt: '2026-08-30T15:00:00Z',
          durationMinutes: 60,
          meetingLink: 'https://meet.google.com/xyz',
        },
      ],
      recentActivity: [
        {
          id: 'act-1',
          applicationId: 'app-1',
          jobTitle: 'Principal Engineer',
          company: 'Datadog',
          newStatus: 'INTERVIEWING',
          eventDate: '2026-08-29T11:00:00Z',
          note: 'Recruiter called to schedule architecture interview',
        },
      ],
    });

    vi.mocked(resumeService.getResumes).mockResolvedValueOnce({
      content: [],
      pageNumber: 0,
      pageSize: 50,
      totalElements: 0,
      totalPages: 0,
      isLast: true,
    });

    vi.mocked(jobService.getJobs).mockResolvedValueOnce({
      content: [],
      pageNumber: 0,
      pageSize: 50,
      totalElements: 0,
      totalPages: 0,
      isLast: true,
    });

    await act(async () => {
      render(
        <BrowserRouter>
          <DashboardPage />
        </BrowserRouter>
      );
    });

    expect(screen.getByText('Candidate Placement Dashboard')).toBeInTheDocument();
    expect(screen.getByText('12')).toBeInTheDocument();
    expect(screen.getByText('8')).toBeInTheDocument();
    expect(screen.getByText('3')).toBeInTheDocument();
    expect(screen.getByText('2')).toBeInTheDocument();
    expect(screen.getByText('84%')).toBeInTheDocument();
    expect(screen.getByText('System Architecture & Scale')).toBeInTheDocument();
    expect(screen.getByText('Datadog • Principal Engineer')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Join Call/i })).toBeInTheDocument();
  });
});
