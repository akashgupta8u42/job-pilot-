import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, act } from '@testing-library/react';
import { InterviewModal } from '../components/interviews/InterviewModal.js';
import { applicationService } from '../services/applicationService.js';

vi.mock('../services/applicationService.js', () => ({
  applicationService: {
    scheduleInterview: vi.fn(),
    updateInterview: vi.fn(),
  },
}));

describe('InterviewModal', () => {
  const mockOnClose = vi.fn();
  const mockOnSuccess = vi.fn();

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders form and schedules interview round successfully', async () => {
    vi.mocked(applicationService.scheduleInterview).mockResolvedValueOnce({
      id: 'intw-1',
      applicationId: 'app-1',
      roundName: 'System Architecture',
      interviewType: 'TECHNICAL',
      scheduledAt: '2026-08-30T10:00:00.000Z',
      durationMinutes: 60,
      interviewerNames: 'Staff Architect',
      meetingLink: 'https://meet.google.com/abc',
      completed: false,
      createdAt: '2026-08-29T10:00:00Z',
      updatedAt: '2026-08-29T10:00:00Z',
    });

    render(
      <InterviewModal
        applicationId="app-1"
        isOpen={true}
        onClose={mockOnClose}
        onSuccess={mockOnSuccess}
      />
    );

    expect(screen.getByText('Schedule Interview Round')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Round Name \/ Title/i), {
      target: { value: 'System Architecture' },
    });

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: /Schedule Round/i }));
    });

    expect(applicationService.scheduleInterview).toHaveBeenCalledWith(
      'app-1',
      expect.objectContaining({
        roundName: 'System Architecture',
        interviewType: 'TECHNICAL',
      })
    );
    expect(mockOnSuccess).toHaveBeenCalled();
  });
});
