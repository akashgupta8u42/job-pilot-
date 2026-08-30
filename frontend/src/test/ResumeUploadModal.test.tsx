import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, act } from '@testing-library/react';
import { ResumeUploadModal } from '../components/resumes/ResumeUploadModal.js';
import { resumeService } from '../services/resumeService.js';

vi.mock('../services/resumeService.js', () => ({
  resumeService: {
    uploadResume: vi.fn(),
  },
}));

describe('ResumeUploadModal', () => {
  const mockOnClose = vi.fn();
  const mockOnSuccess = vi.fn();

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders upload dropzone when open', () => {
    render(
      <ResumeUploadModal
        isOpen={true}
        onClose={mockOnClose}
        onSuccess={mockOnSuccess}
      />
    );

    expect(screen.getByText('Upload Candidate Resume')).toBeInTheDocument();
    expect(
      screen.getByText(/Click to browse or drag and drop your resume here/i)
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Upload & Analyze/i })).toBeDisabled();
  });

  it('rejects invalid file extension with error alert', () => {
    render(
      <ResumeUploadModal
        isOpen={true}
        onClose={mockOnClose}
        onSuccess={mockOnSuccess}
      />
    );

    const fileInput = document.querySelector('input[type="file"]') as HTMLInputElement;
    const invalidFile = new File(['dummy content'], 'document.txt', {
      type: 'text/plain',
    });

    fireEvent.change(fileInput, { target: { files: [invalidFile] } });

    expect(
      screen.getByText('Invalid file format. Only .pdf and .docx documents are supported.')
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Upload & Analyze/i })).toBeDisabled();
  });

  it('uploads valid PDF resume successfully', async () => {
    vi.mocked(resumeService.uploadResume).mockResolvedValueOnce({
      id: 'resume-123',
      fileName: 'alex_rivera_resume.pdf',
      fileSize: 102400,
      fileType: 'application/pdf',
      isPrimary: true,
      rawText: 'Candidate extracted text.',
      createdAt: '2026-08-29T10:00:00Z',
      updatedAt: '2026-08-29T10:00:00Z',
      parsedData: {
        summary: 'Experienced Software Engineer',
        skills: {
          languages: ['Java', 'TypeScript'],
          frameworks: ['Spring Boot', 'React'],
          databases: ['PostgreSQL'],
          toolsAndCloud: ['Docker'],
        },
        strengths: ['Backend APIs'],
        improvementAreas: ['Cloud Certifications'],
        highlights: ['Led backend migration to Java 21'],
      },
    });

    render(
      <ResumeUploadModal
        isOpen={true}
        onClose={mockOnClose}
        onSuccess={mockOnSuccess}
      />
    );

    const fileInput = document.querySelector('input[type="file"]') as HTMLInputElement;
    const validFile = new File(['pdf content'], 'alex_rivera_resume.pdf', {
      type: 'application/pdf',
    });

    fireEvent.change(fileInput, { target: { files: [validFile] } });

    expect(screen.getByText('alex_rivera_resume.pdf')).toBeInTheDocument();
    const uploadBtn = screen.getByRole('button', { name: /Upload & Analyze/i });
    expect(uploadBtn).not.toBeDisabled();

    await act(async () => {
      fireEvent.click(uploadBtn);
    });

    expect(resumeService.uploadResume).toHaveBeenCalledWith(validFile);
    expect(mockOnSuccess).toHaveBeenCalledWith(
      expect.objectContaining({ id: 'resume-123', fileName: 'alex_rivera_resume.pdf' })
    );
    expect(mockOnClose).toHaveBeenCalled();
  });
});
