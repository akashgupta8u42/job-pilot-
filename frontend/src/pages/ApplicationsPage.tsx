import React, { useEffect, useState, useCallback } from 'react';
import { applicationService } from '../services/applicationService.js';
import { jobService } from '../services/jobService.js';
import { resumeService } from '../services/resumeService.js';
import { ApplicationResponse, ApplicationStatus } from '../types/application.js';
import { JobResponse } from '../types/job.js';
import { ResumeResponse } from '../types/resume.js';
import { PageHeader } from '../components/layout/PageHeader.js';
import { Button, Alert, EmptyState } from '../components/common/index.js';
import {
  KanbanBoard,
  NewApplicationModal,
  ApplicationDetailModal,
} from '../components/applications/index.js';
import { Plus, KanbanSquare, Sparkles } from 'lucide-react';
import { SAMPLE_JOB_TEMPLATES } from '../data/sampleJobs.js';

export const ApplicationsPage: React.FC = () => {
  const [applications, setApplications] = useState<ApplicationResponse[]>([]);
  const [jobs, setJobs] = useState<JobResponse[]>([]);
  const [resumes, setResumes] = useState<ResumeResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [isSeeding, setIsSeeding] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  // Modals
  const [isNewOpen, setIsNewOpen] = useState(false);
  const [selectedAppId, setSelectedAppId] = useState<string | null>(null);
  const [isDetailOpen, setIsDetailOpen] = useState(false);

  const loadData = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const [appsData, jobsData, resumesData] = await Promise.all([
        applicationService.getApplications(),
        jobService.getJobs(0, 100),
        resumeService.getResumes(0, 50),
      ]);
      setApplications(Array.isArray(appsData) ? appsData : []);
      setJobs(jobsData?.content || []);
      setResumes(resumesData?.content || []);
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message || 'Failed to load candidate applications pipeline.'
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleSeedDemoApplications = async () => {
    setIsSeeding(true);
    setError(null);
    setSuccessMessage(null);
    try {
      let currentJobs = [...jobs];
      // If no jobs exist, seed sample jobs first
      if (currentJobs.length === 0) {
        for (const tpl of SAMPLE_JOB_TEMPLATES.slice(0, 3)) {
          const createdJob = await jobService.createJob({
            title: tpl.title,
            company: tpl.company,
            location: tpl.location,
            salaryRange: tpl.salaryRange,
            sourceUrl: tpl.sourceUrl,
            rawDescription: tpl.rawDescription,
          });
          currentJobs.push(createdJob);
        }
        setJobs(currentJobs);
      }

      const primaryResume = resumes.find((r) => r.isPrimary) || resumes[0];
      const stages: ApplicationStatus[] = ['APPLIED', 'SCREENING', 'INTERVIEWING', 'OFFER'];
      const newApps: ApplicationResponse[] = [];

      for (let i = 0; i < Math.min(currentJobs.length, stages.length); i++) {
        const targetJob = currentJobs[i];
        const alreadyExists = applications.some((a) => a.jobId === targetJob.id);
        if (!alreadyExists) {
          const app = await applicationService.createApplication({
            jobId: targetJob.id,
            resumeId: primaryResume?.id,
            status: stages[i],
            notes: `Candidate pipeline tracked for ${targetJob.title} at ${targetJob.company}.`,
          });
          newApps.push(app);
        }
      }

      if (newApps.length > 0) {
        setApplications((prev) => [...newApps, ...prev]);
        setSuccessMessage(`Successfully seeded ${newApps.length} active applications into your Kanban pipeline.`);
      } else {
        setSuccessMessage('Applications for all available target jobs already exist in your pipeline.');
      }
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(axiosError.response?.data?.message || 'Failed to seed sample applications.');
    } finally {
      setIsSeeding(false);
    }
  };

  const handleStatusChange = async (id: string, newStatus: ApplicationStatus) => {
    const original = [...applications];
    // Optimistic update
    setApplications((prev) =>
      prev.map((app) => (app.id === id ? { ...app, status: newStatus } : app))
    );

    try {
      const updated = await applicationService.updateStatus(id, { status: newStatus });
      setApplications((prev) =>
        prev.map((app) => (app.id === updated.id ? updated : app))
      );
    } catch (err: unknown) {
      // Rollback on failure
      setApplications(original);
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message ||
          'Failed to update application stage. Transition may not be permitted.'
      );
    }
  };

  const handleViewDetails = (app: ApplicationResponse) => {
    setSelectedAppId(app.id);
    setIsDetailOpen(true);
  };

  return (
    <div className="space-y-6 animate-fade-in pb-8">
      <PageHeader
        title="Application Pipeline"
        subtitle="Manage candidate recruitment lifecycle stages, transition events, interview rounds, and status timelines"
        breadcrumbs={[{ label: 'Workspace', href: '/dashboard' }, { label: 'Applications' }]}
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <Button
              variant="outline"
              size="sm"
              onClick={handleSeedDemoApplications}
              isLoading={isSeeding}
              disabled={isSeeding}
              leftIcon={<Sparkles className="w-4 h-4 text-amber-500" />}
            >
              Seed Demo Pipeline
            </Button>
            <Button
              variant="primary"
              size="sm"
              onClick={() => setIsNewOpen(true)}
              leftIcon={<Plus className="w-4 h-4" />}
            >
              Track Application
            </Button>
          </div>
        }
      />

      {error && (
        <Alert variant="error" onClose={() => setError(null)}>
          {error}
        </Alert>
      )}

      {successMessage && (
        <Alert variant="success" onClose={() => setSuccessMessage(null)}>
          {successMessage}
        </Alert>
      )}

      {isLoading ? (
        <div className="flex gap-4 overflow-x-auto pb-6 pt-1">
          {Array.from({ length: 5 }).map((_, i) => (
            <div key={i} className="w-72 shrink-0 bg-slate-100/60 rounded-2xl p-3 border border-slate-200/80 min-h-[480px] space-y-3 animate-pulse">
              <div className="h-5 bg-slate-200 rounded w-24 mb-4" />
              <div className="h-28 bg-white rounded-xl border border-slate-200" />
              <div className="h-28 bg-white rounded-xl border border-slate-200" />
            </div>
          ))}
        </div>
      ) : applications.length > 0 ? (
        <KanbanBoard
          applications={applications}
          onStatusChange={handleStatusChange}
          onViewDetails={handleViewDetails}
        />
      ) : (
        <EmptyState
          icon={<KanbanSquare className="w-8 h-8 text-brand-600" />}
          title="Your application pipeline is empty"
          description="Track recruitment stages, interview rounds, and status timelines for target opportunities."
          action={
            <div className="flex flex-wrap items-center gap-3">
              <Button
                variant="outline"
                size="sm"
                onClick={handleSeedDemoApplications}
                isLoading={isSeeding}
                leftIcon={<Sparkles className="w-4 h-4 text-amber-500" />}
              >
                Seed Demo Pipeline
              </Button>
              <Button
                variant="primary"
                size="sm"
                onClick={() => setIsNewOpen(true)}
                leftIcon={<Plus className="w-4 h-4" />}
              >
                Track First Application
              </Button>
            </div>
          }
        />
      )}

      {/* New Application Modal */}
      <NewApplicationModal
        jobs={jobs}
        resumes={resumes}
        isOpen={isNewOpen}
        onClose={() => setIsNewOpen(false)}
        onSuccess={(newApp) => {
          setApplications((prev) => [newApp, ...prev]);
        }}
      />

      {/* Detail & Timeline Modal */}
      <ApplicationDetailModal
        applicationId={selectedAppId}
        isOpen={isDetailOpen}
        onClose={() => {
          setIsDetailOpen(false);
          setSelectedAppId(null);
        }}
        onApplicationUpdated={(updated) => {
          setApplications((prev) =>
            prev.map((a) => (a.id === updated.id ? updated : a))
          );
        }}
        onApplicationDeleted={(id) => {
          setApplications((prev) => prev.filter((a) => a.id !== id));
        }}
      />
    </div>
  );
};
