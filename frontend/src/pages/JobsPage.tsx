import React, { useEffect, useState, useCallback } from 'react';
import { jobService } from '../services/jobService.js';
import { resumeService } from '../services/resumeService.js';
import { JobResponse } from '../types/job.js';
import { ResumeResponse } from '../types/resume.js';
import { PageHeader } from '../components/layout/PageHeader.js';
import { Button, Alert, EmptyState } from '../components/common/index.js';
import {
  JobCard,
  JobFormModal,
  JobDetailModal,
  JobFilterBar,
} from '../components/jobs/index.js';
import { MatchModal, AiStudioModal } from '../components/matching/index.js';
import { NewApplicationModal } from '../components/applications/index.js';
import { Plus, Briefcase, Sparkles } from 'lucide-react';
import { parseSkills } from '../utils/parsers.js';
import { SAMPLE_JOB_TEMPLATES } from '../data/sampleJobs.js';

export const JobsPage: React.FC = () => {
  const [jobs, setJobs] = useState<JobResponse[]>([]);
  const [resumes, setResumes] = useState<ResumeResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [isSeeding, setIsSeeding] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState('');

  // Modals state
  const [isFormOpen, setIsFormOpen] = useState(false);
  const [editingJob, setEditingJob] = useState<JobResponse | null>(null);
  const [selectedJob, setSelectedJob] = useState<JobResponse | null>(null);
  const [isDetailOpen, setIsDetailOpen] = useState(false);
  const [matchingJob, setMatchingJob] = useState<JobResponse | null>(null);
  const [isMatchOpen, setIsMatchOpen] = useState(false);
  const [applyingJob, setApplyingJob] = useState<JobResponse | null>(null);
  const [isApplyOpen, setIsApplyOpen] = useState(false);
  const [aiStudioJob, setAiStudioJob] = useState<JobResponse | null>(null);
  const [isAiStudioOpen, setIsAiStudioOpen] = useState(false);

  const loadData = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const [jobsData, resumesData] = await Promise.all([
        jobService.getJobs(0, 50),
        resumeService.getResumes(0, 50),
      ]);
      setJobs(jobsData.content);
      setResumes(resumesData.content);
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message || 'Failed to load jobs and resumes.'
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleSeedSampleJobs = async () => {
    setIsSeeding(true);
    setError(null);
    setSuccessMessage(null);
    try {
      const templatesToSeed = SAMPLE_JOB_TEMPLATES.slice(0, 3);
      const created: JobResponse[] = [];
      for (const tpl of templatesToSeed) {
        const existing = jobs.find(
          (j) => j.title === tpl.title && j.company === tpl.company
        );
        if (!existing) {
          const res = await jobService.createJob({
            title: tpl.title,
            company: tpl.company,
            location: tpl.location,
            salaryRange: tpl.salaryRange,
            sourceUrl: tpl.sourceUrl,
            rawDescription: tpl.rawDescription,
          });
          created.push(res);
        }
      }
      if (created.length > 0) {
        setJobs((prev) => [...created, ...prev]);
        setSuccessMessage(`Successfully added ${created.length} sample target job opportunities with automated skill extraction.`);
      } else {
        setSuccessMessage('Sample jobs are already present in your target opportunities catalog.');
      }
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(axiosError.response?.data?.message || 'Failed to seed sample jobs.');
    } finally {
      setIsSeeding(false);
    }
  };

  const handleDeleteJob = async (id: string) => {
    try {
      await jobService.deleteJob(id);
      setJobs((prev) => prev.filter((j) => j.id !== id));
      if (selectedJob?.id === id) {
        setIsDetailOpen(false);
        setSelectedJob(null);
      }
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(axiosError.response?.data?.message || 'Failed to delete job.');
    }
  };

  const handleMatch = (job: JobResponse) => {
    setMatchingJob(job);
    setIsMatchOpen(true);
  };

  const handleApply = (job: JobResponse) => {
    setApplyingJob(job);
    setIsApplyOpen(true);
  };

  const filteredJobs = jobs.filter((j) => {
    if (!searchQuery.trim()) return true;
    const q = searchQuery.toLowerCase();
    const skills = parseSkills(j.requirements?.requiredSkills || j.parsedSkills);
    return (
      j.title.toLowerCase().includes(q) ||
      j.company.toLowerCase().includes(q) ||
      (j.location && j.location.toLowerCase().includes(q)) ||
      skills.some((s) => s.toLowerCase().includes(q))
    );
  });

  return (
    <div className="space-y-6 animate-fade-in pb-8">
      <PageHeader
        title="Target Job Opportunities"
        subtitle="Manage target positions, auto-extract required technical competencies, and evaluate candidate match fit"
        breadcrumbs={[{ label: 'Workspace', href: '/dashboard' }, { label: 'Target Jobs' }]}
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <Button
              variant="outline"
              size="sm"
              onClick={handleSeedSampleJobs}
              isLoading={isSeeding}
              disabled={isSeeding}
              leftIcon={<Sparkles className="w-4 h-4 text-amber-500" />}
            >
              Add Sample Jobs Pack
            </Button>
            <Button
              variant="primary"
              size="sm"
              onClick={() => {
                setEditingJob(null);
                setIsFormOpen(true);
              }}
              leftIcon={<Plus className="w-4 h-4" />}
            >
              Add Custom Job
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

      {/* Filter Command Bar */}
      <JobFilterBar
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
        totalJobs={filteredJobs.length}
      />

      {isLoading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {Array.from({ length: 3 }).map((_, i) => (
            <div key={i} className="p-6 bg-white rounded-2xl border border-slate-200/80 shadow-card space-y-4 animate-pulse">
              <div className="flex items-center space-x-3">
                <div className="w-10 h-10 rounded-xl bg-slate-200" />
                <div className="space-y-2 flex-1">
                  <div className="h-4 w-36 bg-slate-200 rounded" />
                  <div className="h-3 w-24 bg-slate-200 rounded" />
                </div>
              </div>
              <div className="h-10 bg-slate-100 rounded-lg" />
              <div className="flex gap-2 pt-2">
                <div className="h-8 flex-1 bg-slate-200 rounded-lg" />
                <div className="h-8 flex-1 bg-slate-200 rounded-lg" />
              </div>
            </div>
          ))}
        </div>
      ) : filteredJobs.length > 0 ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {filteredJobs.map((job) => (
            <JobCard
              key={job.id}
              job={job}
              onMatch={handleMatch}
              onApply={handleApply}
              onEdit={(j) => {
                setEditingJob(j);
                setIsFormOpen(true);
              }}
              onDelete={handleDeleteJob}
              onViewDetails={(j) => {
                setSelectedJob(j);
                setIsDetailOpen(true);
              }}
            />
          ))}
        </div>
      ) : (
        <EmptyState
          icon={<Briefcase className="w-8 h-8 text-brand-600" />}
          title={searchQuery ? 'No matching job postings found' : 'No target jobs in your catalog'}
          description={
            searchQuery
              ? 'Try searching with different keywords, company names, or required competencies.'
              : 'Add custom job postings or instantly populate pre-configured industry job templates (Backend, Full Stack, DevOps, AI) with automated skill extraction.'
          }
          action={
            searchQuery ? (
              <Button variant="outline" size="sm" onClick={() => setSearchQuery('')}>
                Clear Search Filter
              </Button>
            ) : (
              <div className="flex flex-wrap items-center gap-3">
                <Button
                  variant="outline"
                  size="sm"
                  onClick={handleSeedSampleJobs}
                  isLoading={isSeeding}
                  leftIcon={<Sparkles className="w-4 h-4 text-amber-500" />}
                >
                  Populate Sample Jobs Pack
                </Button>
                <Button
                  variant="primary"
                  size="sm"
                  onClick={() => {
                    setEditingJob(null);
                    setIsFormOpen(true);
                  }}
                  leftIcon={<Plus className="w-4 h-4" />}
                >
                  Add Custom Job Posting
                </Button>
              </div>
            )
          }
        />
      )}

      {/* Add/Edit Job Modal */}
      <JobFormModal
        isOpen={isFormOpen}
        onClose={() => {
          setIsFormOpen(false);
          setEditingJob(null);
        }}
        onSuccess={(savedJob) => {
          setJobs((prev) => {
            const idx = prev.findIndex((j) => j.id === savedJob.id);
            if (idx >= 0) {
              const updated = [...prev];
              updated[idx] = savedJob;
              return updated;
            }
            return [savedJob, ...prev];
          });
        }}
        initialJob={editingJob}
      />

      {/* Job Detail Modal */}
      <JobDetailModal
        job={selectedJob}
        isOpen={isDetailOpen}
        onClose={() => {
          setIsDetailOpen(false);
          setSelectedJob(null);
        }}
        onMatch={(j) => {
          setIsDetailOpen(false);
          handleMatch(j);
        }}
        onApply={(j) => {
          setIsDetailOpen(false);
          handleApply(j);
        }}
        onOpenAiStudio={(j) => {
          setAiStudioJob(j);
          setIsAiStudioOpen(true);
        }}
      />

      {/* Match Modal */}
      <MatchModal
        job={matchingJob}
        resumes={resumes}
        isOpen={isMatchOpen}
        onClose={() => {
          setIsMatchOpen(false);
          setMatchingJob(null);
        }}
        onApply={(j) => {
          setIsMatchOpen(false);
          handleApply(j);
        }}
      />

      {/* New Application Modal */}
      {applyingJob && (
        <NewApplicationModal
          jobs={jobs}
          resumes={resumes}
          isOpen={isApplyOpen}
          onClose={() => {
            setIsApplyOpen(false);
            setApplyingJob(null);
          }}
          onSuccess={() => {
            setIsApplyOpen(false);
            setApplyingJob(null);
          }}
          defaultJobId={applyingJob.id}
        />
      )}

      {/* AI Career Studio Modal */}
      {aiStudioJob && (
        <AiStudioModal
          isOpen={isAiStudioOpen}
          onClose={() => {
            setIsAiStudioOpen(false);
            setAiStudioJob(null);
          }}
          jobTitle={aiStudioJob.title}
          companyName={aiStudioJob.company}
          jobDescription={aiStudioJob.rawDescription}
          matchedSkills={parseSkills(aiStudioJob.requirements?.requiredSkills || aiStudioJob.parsedSkills)}
          initialTab="coverLetter"
        />
      )}
    </div>
  );
};
