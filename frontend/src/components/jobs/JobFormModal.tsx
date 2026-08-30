import React, { useState, useEffect } from 'react';
import { JobRequest, JobResponse } from '../../types/job.js';
import { Modal, Input, Button, Alert } from '../common/index.js';
import { Briefcase, Building2, MapPin, DollarSign, Link2, Sparkles } from 'lucide-react';
import { jobService } from '../../services/jobService.js';
import { SAMPLE_JOB_TEMPLATES } from '../../data/sampleJobs.js';

export interface JobFormModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess: (savedJob: JobResponse) => void;
  initialJob?: JobResponse | null;
}

export const JobFormModal: React.FC<JobFormModalProps> = ({
  isOpen,
  onClose,
  onSuccess,
  initialJob,
}) => {
  const [selectedTemplateId, setSelectedTemplateId] = useState<string>('');
  const [title, setTitle] = useState('');
  const [company, setCompany] = useState('');
  const [location, setLocation] = useState('');
  const [salaryRange, setSalaryRange] = useState('');
  const [sourceUrl, setSourceUrl] = useState('');
  const [rawDescription, setRawDescription] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (initialJob) {
      setTitle(initialJob.title);
      setCompany(initialJob.company);
      setLocation(initialJob.location || '');
      setSalaryRange(initialJob.salaryRange || '');
      setSourceUrl(initialJob.sourceUrl || '');
      setRawDescription(initialJob.rawDescription || '');
      setSelectedTemplateId('');
    } else {
      setTitle('');
      setCompany('');
      setLocation('');
      setSalaryRange('');
      setSourceUrl('');
      setRawDescription('');
      setSelectedTemplateId('');
    }
    setError(null);
  }, [initialJob, isOpen]);

  const handleApplyTemplate = (templateId: string) => {
    setSelectedTemplateId(templateId);
    if (!templateId) return;

    const template = SAMPLE_JOB_TEMPLATES.find((t) => t.id === templateId);
    if (template) {
      setTitle(template.title);
      setCompany(template.company);
      setLocation(template.location || '');
      setSalaryRange(template.salaryRange || '');
      setSourceUrl(template.sourceUrl || '');
      setRawDescription(template.rawDescription);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!title.trim() || !company.trim() || !rawDescription.trim()) {
      setError('Title, Company, and Job Description are required.');
      return;
    }

    const payload: JobRequest = {
      title: title.trim(),
      company: company.trim(),
      location: location.trim() || undefined,
      salaryRange: salaryRange.trim() || undefined,
      sourceUrl: sourceUrl.trim() || undefined,
      rawDescription: rawDescription.trim(),
    };

    setIsSubmitting(true);
    try {
      let savedJob: JobResponse;
      if (initialJob) {
        savedJob = await jobService.updateJob(initialJob.id, payload);
      } else {
        savedJob = await jobService.createJob(payload);
      }
      onSuccess(savedJob);
      onClose();
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message ||
          'Failed to save job posting. Please check the inputs and try again.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={initialJob ? 'Edit Target Job' : 'Add Target Job Opportunity'}
      subtitle="Job requirements, seniority level, and core skills are automatically extracted via AI"
      maxWidth="xl"
      footer={
        <>
          <Button variant="outline" size="xs" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button
            variant="primary"
            size="xs"
            onClick={handleSubmit}
            disabled={isSubmitting}
            isLoading={isSubmitting}
            leftIcon={<Briefcase className="w-3.5 h-3.5" />}
          >
            {initialJob ? 'Update Job' : 'Save & Extract Skills'}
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

        {/* Quick Job Template Selector (Only on New Job) */}
        {!initialJob && (
          <div className="p-3 bg-zinc-50 rounded-lg border border-zinc-200/80 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-2.5">
            <div className="flex items-center space-x-1.5 text-xs font-semibold text-zinc-800">
              <Sparkles className="w-3.5 h-3.5 text-zinc-600 shrink-0" />
              <span>Load Pre-Configured Template:</span>
            </div>
            <select
              value={selectedTemplateId}
              onChange={(e) => handleApplyTemplate(e.target.value)}
              className="w-full sm:w-auto text-xs bg-white border border-zinc-200 rounded-md px-2.5 py-1 text-zinc-800 font-medium focus:outline-none focus:ring-1 focus:ring-zinc-900 shadow-subtle cursor-pointer font-mono"
            >
              <option value="">-- Choose a Preset Role --</option>
              {SAMPLE_JOB_TEMPLATES.map((tpl) => (
                <option key={tpl.id} value={tpl.id}>
                  {tpl.title} ({tpl.company})
                </option>
              ))}
            </select>
          </div>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <Input
            label="Job Title"
            required
            placeholder="e.g. Senior Backend Engineer"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            leftIcon={<Briefcase className="w-3.5 h-3.5 text-zinc-400" />}
          />
          <Input
            label="Company Name"
            required
            placeholder="e.g. Stripe, Netflix, Datadog"
            value={company}
            onChange={(e) => setCompany(e.target.value)}
            leftIcon={<Building2 className="w-3.5 h-3.5 text-zinc-400" />}
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <Input
            label="Location / Work Mode"
            placeholder="e.g. San Francisco, CA (Remote)"
            value={location}
            onChange={(e) => setLocation(e.target.value)}
            leftIcon={<MapPin className="w-3.5 h-3.5 text-zinc-400" />}
          />
          <Input
            label="Salary Range"
            placeholder="e.g. $160,000 - $210,000"
            value={salaryRange}
            onChange={(e) => setSalaryRange(e.target.value)}
            leftIcon={<DollarSign className="w-3.5 h-3.5 text-zinc-400" />}
          />
        </div>

        <Input
          label="Job URL / Source Link"
          placeholder="https://company.com/careers/job-id..."
          value={sourceUrl}
          onChange={(e) => setSourceUrl(e.target.value)}
          leftIcon={<Link2 className="w-3.5 h-3.5 text-zinc-400" />}
        />

        <div className="flex flex-col space-y-1">
          <div className="flex items-center justify-between">
            <label className="block text-xs font-medium text-zinc-700">
              Raw Job Description <span className="text-rose-500 font-bold">*</span>
            </label>
            <span className="text-[10px] font-mono text-zinc-400">
              {rawDescription.length} characters
            </span>
          </div>
          <textarea
            rows={6}
            required
            placeholder="Paste the full job posting description here for AI skill requirement extraction..."
            value={rawDescription}
            onChange={(e) => setRawDescription(e.target.value)}
            className="block w-full rounded-md text-xs border border-zinc-200 p-3 text-zinc-900 bg-white placeholder:text-zinc-400 focus:border-zinc-900 focus:ring-2 focus:ring-zinc-900/10 focus:outline-none leading-relaxed font-mono shadow-subtle"
          />
        </div>
      </form>
    </Modal>
  );
};
