import React, { useState, useEffect } from 'react';
import { ApplicationRequest, ApplicationResponse, ApplicationStatus } from '../../types/application.js';
import { JobResponse } from '../../types/job.js';
import { ResumeResponse } from '../../types/resume.js';
import { applicationService } from '../../services/applicationService.js';
import { Modal, Button, Alert } from '../common/index.js';
import { KanbanSquare, AlertCircle } from 'lucide-react';
import { Link } from 'react-router-dom';

export interface NewApplicationModalProps {
  jobs: JobResponse[];
  resumes: ResumeResponse[];
  isOpen: boolean;
  onClose: () => void;
  onSuccess: (app: ApplicationResponse) => void;
  defaultJobId?: string;
  defaultResumeId?: string;
}

export const NewApplicationModal: React.FC<NewApplicationModalProps> = ({
  jobs,
  resumes,
  isOpen,
  onClose,
  onSuccess,
  defaultJobId,
  defaultResumeId,
}) => {
  const [jobId, setJobId] = useState('');
  const [resumeId, setResumeId] = useState('');
  const [status, setStatus] = useState<ApplicationStatus>('APPLIED');
  const [notes, setNotes] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (isOpen) {
      setJobId(defaultJobId || (jobs.length > 0 ? jobs[0].id : ''));
      const primary = resumes.find((r) => r.isPrimary) || resumes[0];
      setResumeId(defaultResumeId || (primary ? primary.id : ''));
      setStatus('APPLIED');
      setNotes('');
      setError(null);
    }
  }, [isOpen, defaultJobId, defaultResumeId, jobs, resumes]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!jobId) {
      setError('Please select a target job opportunity.');
      return;
    }

    const payload: ApplicationRequest = {
      jobId,
      resumeId: resumeId || undefined,
      status,
      notes: notes.trim() || undefined,
    };

    setIsSubmitting(true);
    try {
      const app = await applicationService.createApplication(payload);
      onSuccess(app);
      onClose();
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message ||
          'Failed to create application. You may already have an active application for this job.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title="Track New Application"
      subtitle="Link a target job opportunity to your candidate pipeline"
      maxWidth="lg"
      footer={
        <>
          <Button variant="outline" size="xs" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button
            variant="primary"
            size="xs"
            onClick={handleSubmit}
            disabled={isSubmitting || !jobId || jobs.length === 0}
            isLoading={isSubmitting}
            leftIcon={<KanbanSquare className="w-3.5 h-3.5" />}
          >
            Create Application
          </Button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate className="space-y-3.5">
        {error && (
          <Alert variant="error" onClose={() => setError(null)}>
            {error}
          </Alert>
        )}

        {jobs.length === 0 ? (
          <div className="p-3.5 bg-amber-50 rounded-lg border border-amber-200 text-xs text-amber-900 space-y-2">
            <div className="flex items-center gap-1.5 font-semibold">
              <AlertCircle className="w-4 h-4 text-amber-600" />
              No Target Jobs in Catalog
            </div>
            <p className="text-amber-800 leading-relaxed font-normal">
              You must add at least one target job opportunity before tracking an application.
            </p>
            <div className="pt-1.5">
              <Link to="/jobs" onClick={onClose}>
                <Button variant="primary" size="xs">
                  Go to Target Jobs & Add Positions
                </Button>
              </Link>
            </div>
          </div>
        ) : (
          <>
            {/* Job Selection */}
            <div className="flex flex-col space-y-1">
              <label className="block text-xs font-medium text-zinc-700">
                Target Job Opportunity <span className="text-rose-500 font-bold">*</span>
              </label>
              <select
                value={jobId}
                onChange={(e) => setJobId(e.target.value)}
                className="block w-full rounded-md text-xs font-medium border border-zinc-200 py-1.5 px-2.5 text-zinc-900 bg-white focus:border-zinc-900 focus:ring-1 focus:ring-zinc-900 focus:outline-none shadow-subtle cursor-pointer"
              >
                {jobs.map((j) => (
                  <option key={j.id} value={j.id}>
                    {j.title} — {j.company}
                  </option>
                ))}
              </select>
            </div>

            {/* Resume Selection */}
            <div className="flex flex-col space-y-1">
              <label className="block text-xs font-medium text-zinc-700">
                Submitted Resume
              </label>
              <select
                value={resumeId}
                onChange={(e) => setResumeId(e.target.value)}
                className="block w-full rounded-md text-xs font-medium border border-zinc-200 py-1.5 px-2.5 text-zinc-900 bg-white focus:border-zinc-900 focus:ring-1 focus:ring-zinc-900 focus:outline-none shadow-subtle cursor-pointer"
              >
                <option value="">None (Custom / Manual Application)</option>
                {resumes.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.fileName} {r.isPrimary ? '(Primary Profile)' : ''}
                  </option>
                ))}
              </select>
            </div>

            {/* Initial Status */}
            <div className="flex flex-col space-y-1">
              <label className="block text-xs font-medium text-zinc-700">
                Initial Pipeline Stage
              </label>
              <select
                value={status}
                onChange={(e) => setStatus(e.target.value as ApplicationStatus)}
                className="block w-full rounded-md text-xs font-medium border border-zinc-200 py-1.5 px-2.5 text-zinc-900 bg-white focus:border-zinc-900 focus:ring-1 focus:ring-zinc-900 focus:outline-none shadow-subtle cursor-pointer"
              >
                <option value="WISHLIST">Wishlist (Saved to apply later)</option>
                <option value="APPLIED">Applied (Application submitted)</option>
                <option value="SCREENING">Screening (Recruiter phone screen)</option>
                <option value="INTERVIEWING">Interviewing (Technical rounds ongoing)</option>
                <option value="OFFER">Offer (Offer received)</option>
              </select>
            </div>

            {/* Notes */}
            <div className="flex flex-col space-y-1">
              <label className="block text-xs font-medium text-zinc-700">
                Application Notes
              </label>
              <textarea
                rows={3}
                placeholder="Referral name, recruiter contact, expected compensation notes..."
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                className="block w-full rounded-md text-xs border border-zinc-200 p-2.5 text-zinc-900 bg-white placeholder:text-zinc-400 focus:border-zinc-900 focus:ring-1 focus:ring-zinc-900 focus:outline-none shadow-subtle leading-relaxed font-sans"
              />
            </div>
          </>
        )}
      </form>
    </Modal>
  );
};
