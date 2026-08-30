import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, act } from '@testing-library/react';
import { MatchModal } from '../components/matching/MatchModal.js';
import { resumeService } from '../services/resumeService.js';
import { JobResponse } from '../types/job.js';
import { ResumeResponse } from '../types/resume.js';

vi.mock('../services/resumeService.js', () => ({
  resumeService: {
    matchWithJob: vi.fn(),
  },
}));

describe('MatchModal', () => {
  const mockJob: JobResponse = {
    id: 'job-1',
    title: 'Lead Architect',
    company: 'Stripe',
    parsedSkills: ['Java', 'Spring Boot', 'Distributed Systems'],
    rawDescription: 'Designing global payment distributed systems.',
    createdAt: '2026-08-29T10:00:00Z',
    updatedAt: '2026-08-29T10:00:00Z',
  };

  const mockResumes: ResumeResponse[] = [
    {
      id: 'resume-1',
      fileName: 'alex_architect_resume.pdf',
      fileSize: 50000,
      fileType: 'application/pdf',
      isPrimary: true,
      rawText: 'Java architect with 10 years experience.',
      parsedData: null,
      createdAt: '2026-08-29T10:00:00Z',
      updatedAt: '2026-08-29T10:00:00Z',
    },
  ];

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('computes and renders 88% hybrid match score and badges', async () => {
    vi.mocked(resumeService.matchWithJob).mockResolvedValueOnce({
      id: 'match-1',
      resumeId: 'resume-1',
      jobId: 'job-1',
      matchScore: 88,
      matchedSkills: ['Java', 'Spring Boot', 'PostgreSQL', 'Distributed Systems'],
      missingSkills: ['Kubernetes'],
      suggestions: [
        'Highlight experience with Kubernetes orchestration in recent projects.',
      ],
      createdAt: '2026-08-29T10:00:00Z',
    });

    await act(async () => {
      render(
        <MatchModal
          job={mockJob}
          resumes={mockResumes}
          isOpen={true}
          onClose={vi.fn()}
          onApply={vi.fn()}
        />
      );
    });

    expect(resumeService.matchWithJob).toHaveBeenCalledWith('resume-1', 'job-1');
    expect(screen.getByText('88%')).toBeInTheDocument();
    expect(screen.getByText('EXCELLENT FIT')).toBeInTheDocument();
    expect(screen.getByText('Matched Skills (4)')).toBeInTheDocument();
    expect(screen.getByText('Missing Skills (1)')).toBeInTheDocument();
    expect(screen.getByText('Distributed Systems')).toBeInTheDocument();
    expect(screen.getByText('Kubernetes')).toBeInTheDocument();
    expect(
      screen.getByText(/Highlight experience with Kubernetes orchestration/i)
    ).toBeInTheDocument();
  });
});
