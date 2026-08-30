import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, act } from '@testing-library/react';
import { KanbanBoard } from '../components/applications/KanbanBoard.js';
import { ApplicationResponse } from '../types/application.js';

describe('KanbanBoard', () => {
  const mockApplications: ApplicationResponse[] = [
    {
      id: 'app-1',
      jobId: 'job-1',
      jobTitle: 'Senior Backend Engineer',
      company: 'Datadog',
      status: 'APPLIED',
      appliedDate: '2026-08-29T10:00:00Z',
      createdAt: '2026-08-29T10:00:00Z',
      updatedAt: '2026-08-29T10:00:00Z',
    },
    {
      id: 'app-2',
      jobId: 'job-2',
      jobTitle: 'Fullstack Lead',
      company: 'Linear',
      status: 'INTERVIEWING',
      appliedDate: '2026-08-29T10:00:00Z',
      createdAt: '2026-08-29T10:00:00Z',
      updatedAt: '2026-08-29T10:00:00Z',
    },
  ];

  it('renders all Kanban columns and application cards', () => {
    const handleStatusChange = vi.fn();
    const handleViewDetails = vi.fn();

    render(
      <KanbanBoard
        applications={mockApplications}
        onStatusChange={handleStatusChange}
        onViewDetails={handleViewDetails}
      />
    );

    expect(screen.getByText('Wishlist')).toBeInTheDocument();
    expect(screen.getByText('Applied')).toBeInTheDocument();
    expect(screen.getByText('Interviewing')).toBeInTheDocument();
    expect(screen.getByText('Offer')).toBeInTheDocument();
    expect(screen.getByText('Senior Backend Engineer')).toBeInTheDocument();
    expect(screen.getByText('Fullstack Lead')).toBeInTheDocument();
  });

  it('triggers status change callback on card selector update', async () => {
    const handleStatusChange = vi.fn().mockResolvedValue(undefined);
    const handleViewDetails = vi.fn();

    render(
      <KanbanBoard
        applications={mockApplications}
        onStatusChange={handleStatusChange}
        onViewDetails={handleViewDetails}
      />
    );

    const selectElements = screen.getAllByRole('combobox');
    await act(async () => {
      fireEvent.change(selectElements[0], { target: { value: 'SCREENING' } });
    });

    expect(handleStatusChange).toHaveBeenCalledWith('app-1', 'SCREENING');
  });
});
