import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, act } from '@testing-library/react';
import { JobFormModal } from '../components/jobs/JobFormModal.js';
import { jobService } from '../services/jobService.js';

vi.mock('../services/jobService.js', () => ({
  jobService: {
    createJob: vi.fn(),
    updateJob: vi.fn(),
  },
}));

describe('JobFormModal', () => {
  const mockOnClose = vi.fn();
  const mockOnSuccess = vi.fn();

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders form inputs when open', () => {
    render(
      <JobFormModal
        isOpen={true}
        onClose={mockOnClose}
        onSuccess={mockOnSuccess}
      />
    );

    expect(screen.getByText('Add Target Job Opportunity')).toBeInTheDocument();
    expect(screen.getByLabelText(/Job Title/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/Company Name/i)).toBeInTheDocument();
    expect(screen.getByPlaceholderText(/Paste the full job posting description/i)).toBeInTheDocument();
  });

  it('validates required fields on submission', async () => {
    render(
      <JobFormModal
        isOpen={true}
        onClose={mockOnClose}
        onSuccess={mockOnSuccess}
      />
    );

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /Save & Extract Skills/i }));
    });

    expect(jobService.createJob).not.toHaveBeenCalled();
    expect(
      screen.getByText('Title, Company, and Job Description are required.')
    ).toBeInTheDocument();
  });

  it('creates job successfully on valid inputs', async () => {
    vi.mocked(jobService.createJob).mockResolvedValueOnce({
      id: 'job-1',
      title: 'Senior Backend Engineer',
      company: 'TechCorp',
      location: 'San Francisco, CA',
      salaryRange: '$160,000 - $190,000',
      sourceUrl: 'https://example.com/job/1',
      rawDescription: 'Building resilient microservices using Java 21 and Spring Boot.',
      parsedSkills: ['Java', 'Spring Boot', 'PostgreSQL'],
      createdAt: '2026-08-29T10:00:00Z',
      updatedAt: '2026-08-29T10:00:00Z',
    });

    render(
      <JobFormModal
        isOpen={true}
        onClose={mockOnClose}
        onSuccess={mockOnSuccess}
      />
    );

    fireEvent.change(screen.getByLabelText(/Job Title/i), {
      target: { value: 'Senior Backend Engineer' },
    });
    fireEvent.change(screen.getByLabelText(/Company Name/i), {
      target: { value: 'TechCorp' },
    });
    fireEvent.change(
      screen.getByPlaceholderText(/Paste the full job posting description/i),
      {
        target: {
          value: 'Building resilient microservices using Java 21 and Spring Boot.',
        },
      }
    );

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /Save & Extract Skills/i }));
    });

    expect(jobService.createJob).toHaveBeenCalledWith(
      expect.objectContaining({
        title: 'Senior Backend Engineer',
        company: 'TechCorp',
        rawDescription:
          'Building resilient microservices using Java 21 and Spring Boot.',
      })
    );
    expect(mockOnSuccess).toHaveBeenCalled();
  });
});
