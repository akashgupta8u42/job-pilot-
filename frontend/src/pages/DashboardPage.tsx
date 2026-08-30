import React, { useEffect, useState, useCallback } from 'react';
import { dashboardService } from '../services/dashboardService.js';
import { resumeService } from '../services/resumeService.js';
import { jobService } from '../services/jobService.js';
import { DashboardSummaryResponse } from '../types/analytics.js';
import { ResumeResponse } from '../types/resume.js';
import { JobResponse } from '../types/job.js';
import { PageHeader } from '../components/layout/PageHeader.js';
import {
  Card,
  Badge,
  Button,
  Alert,
  EmptyState,
} from '../components/common/index.js';
import { ResumeUploadModal } from '../components/resumes/index.js';
import { JobFormModal } from '../components/jobs/index.js';
import { NewApplicationModal } from '../components/applications/index.js';
import {
  Briefcase,
  Calendar,
  Sparkles,
  Trophy,
  Activity,
  Plus,
  ArrowUpRight,
  Video,
  Clock,
  Building2,
  FileText,
  ArrowRight,
  Target,
  Zap,
} from 'lucide-react';
import { Link } from 'react-router-dom';

export const DashboardPage: React.FC = () => {
  const [summary, setSummary] = useState<DashboardSummaryResponse | null>(null);
  const [resumes, setResumes] = useState<ResumeResponse[]>([]);
  const [jobs, setJobs] = useState<JobResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Quick Action Modals
  const [isResumeUploadOpen, setIsResumeUploadOpen] = useState(false);
  const [isJobFormOpen, setIsJobFormOpen] = useState(false);
  const [isNewAppOpen, setIsNewAppOpen] = useState(false);

  const fetchDashboardData = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const [sumData, resData, jobData] = await Promise.all([
        dashboardService.getSummary(),
        resumeService.getResumes(0, 50),
        jobService.getJobs(0, 50),
      ]);
      setSummary(sumData);
      setResumes(resData.content);
      setJobs(jobData.content);
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message || 'Failed to load dashboard telemetry.'
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchDashboardData();
  }, [fetchDashboardData]);

  return (
    <div className="space-y-5 animate-fade-in pb-8">
      {/* Command Header */}
      <PageHeader
        title="Candidate Placement Dashboard"
        subtitle="Autonomous career operating system &bull; Pipeline metrics, scheduled interviews, and real-time recruitment telemetry"
        breadcrumbs={[{ label: 'Workspace', href: '/dashboard' }, { label: 'Command Center' }]}
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <Button
              variant="outline"
              size="sm"
              onClick={() => setIsResumeUploadOpen(true)}
              leftIcon={<FileText className="w-3.5 h-3.5 text-zinc-500" />}
            >
              Upload Resume
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={() => setIsJobFormOpen(true)}
              leftIcon={<Briefcase className="w-3.5 h-3.5 text-zinc-500" />}
            >
              Add Target Job
            </Button>
            <Button
              variant="primary"
              size="sm"
              onClick={() => setIsNewAppOpen(true)}
              leftIcon={<Plus className="w-3.5 h-3.5" />}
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

      {isLoading || !summary ? (
        <div className="space-y-5">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
            <div className="lg:col-span-5 h-44 bg-white rounded-lg border border-zinc-200/80 animate-pulse" />
            <div className="lg:col-span-7 h-44 bg-white rounded-lg border border-zinc-200/80 animate-pulse" />
          </div>
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
            <div className="lg:col-span-7 h-64 bg-white rounded-lg border border-zinc-200/80 animate-pulse" />
            <div className="lg:col-span-5 h-64 bg-white rounded-lg border border-zinc-200/80 animate-pulse" />
          </div>
        </div>
      ) : (
        <div className="space-y-5">
          {/* Asymmetric Hero: Placement Health & Metric Command Grid */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
            {/* Hero Left: Master Placement Fit Gauge */}
            <div className="lg:col-span-5 p-5 bg-zinc-950 text-white rounded-lg border border-zinc-800 shadow-card flex flex-col justify-between relative overflow-hidden">
              <div>
                <div className="flex items-center justify-between">
                  <span className="text-[10px] font-mono uppercase tracking-widest text-zinc-300 font-semibold flex items-center gap-1.5">
                    <Sparkles className="w-3.5 h-3.5 text-white" />
                    AI Placement Fit Index
                  </span>
                  <span className="text-[10px] font-mono text-zinc-400 px-2 py-0.5 rounded bg-zinc-800 border border-zinc-700 font-medium">
                    HYBRID 50/35/15
                  </span>
                </div>

                <div className="mt-3 flex items-baseline gap-2.5">
                  <span className="text-4xl font-bold tracking-tight text-white tabular-nums">
                    {summary.averageMatchScore}%
                  </span>
                  <span className="text-[11px] text-emerald-400 font-medium bg-emerald-950/80 px-2 py-0.5 rounded border border-emerald-800">
                    High Readiness
                  </span>
                </div>

                <p className="mt-1.5 text-xs text-zinc-400 leading-relaxed font-sans">
                  Weighted skill overlap, semantic context match, and seniority alignment calculated across your target opportunities.
                </p>
              </div>

              <div className="mt-4 pt-3.5 border-t border-zinc-800 flex items-center justify-between text-xs">
                <span className="text-zinc-400 font-mono text-[11px]">Primary Campaign Profile</span>
                <Link
                  to="/resumes"
                  className="text-zinc-200 hover:text-white font-medium flex items-center gap-1 text-[11px] transition-colors"
                >
                  Manage Resumes ({resumes.length}) <ArrowRight className="w-3 h-3" />
                </Link>
              </div>
            </div>

            {/* Hero Right: 4 High-Density Pipeline Metric Tiles */}
            <div className="lg:col-span-7 grid grid-cols-2 sm:grid-cols-2 gap-3">
              {/* Tile 1: Total Applications */}
              <div className="p-4 bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)] hover:border-zinc-300 transition-all flex flex-col justify-between">
                <div className="flex items-center justify-between">
                  <span className="text-[10px] font-mono font-medium uppercase tracking-wider text-zinc-500">
                    Total Tracked
                  </span>
                  <div className="w-6 h-6 rounded-md bg-zinc-100 text-zinc-700 flex items-center justify-center">
                    <Briefcase className="w-3.5 h-3.5" />
                  </div>
                </div>
                <div className="mt-1.5">
                  <div className="text-2xl font-bold text-zinc-900 tabular-nums">
                    {summary.totalApplications}
                  </div>
                  <span className="text-[11px] text-zinc-500 font-normal mt-0.5 block">
                    Total positions in pipeline
                  </span>
                </div>
              </div>

              {/* Tile 2: Active Applications */}
              <div className="p-4 bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)] hover:border-zinc-300 transition-all flex flex-col justify-between">
                <div className="flex items-center justify-between">
                  <span className="text-[10px] font-mono font-medium uppercase tracking-wider text-zinc-500">
                    Active In-Progress
                  </span>
                  <div className="w-6 h-6 rounded-md bg-zinc-100 text-zinc-700 flex items-center justify-center">
                    <Activity className="w-3.5 h-3.5" />
                  </div>
                </div>
                <div className="mt-1.5">
                  <div className="text-2xl font-bold text-zinc-900 tabular-nums">
                    {summary.activeApplications}
                  </div>
                  <span className="text-[11px] text-zinc-500 font-normal mt-0.5 block">
                    Under active evaluation
                  </span>
                </div>
              </div>

              {/* Tile 3: Active Interviews */}
              <div className="p-4 bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)] hover:border-zinc-300 transition-all flex flex-col justify-between">
                <div className="flex items-center justify-between">
                  <span className="text-[10px] font-mono font-medium uppercase tracking-wider text-zinc-500">
                    Interview Rounds
                  </span>
                  <div className="w-6 h-6 rounded-md bg-purple-50 text-purple-700 flex items-center justify-center">
                    <Calendar className="w-3.5 h-3.5" />
                  </div>
                </div>
                <div className="mt-1.5">
                  <div className="text-2xl font-bold text-purple-950 tabular-nums">
                    {summary.activeInterviews}
                  </div>
                  <span className="text-[11px] text-zinc-500 font-normal mt-0.5 block">
                    Scheduled & ongoing sessions
                  </span>
                </div>
              </div>

              {/* Tile 4: Offers Received */}
              <div className="p-4 bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)] hover:border-zinc-300 transition-all flex flex-col justify-between">
                <div className="flex items-center justify-between">
                  <span className="text-[10px] font-mono font-medium uppercase tracking-wider text-zinc-500">
                    Offers & Wins
                  </span>
                  <div className="w-6 h-6 rounded-md bg-emerald-50 text-emerald-700 flex items-center justify-center">
                    <Trophy className="w-3.5 h-3.5" />
                  </div>
                </div>
                <div className="mt-1.5">
                  <div className="text-2xl font-bold text-emerald-700 tabular-nums">
                    {summary.offersReceived}
                  </div>
                  <span className="text-[11px] text-zinc-500 font-normal mt-0.5 block">
                    Offers received / accepted
                  </span>
                </div>
              </div>
            </div>
          </div>

          {/* Operational Core Split */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
            {/* Left 7 Columns: Stage Velocity + Strategic Placement Actions */}
            <div className="lg:col-span-7 space-y-4">
              {/* Placement Workflow Progress Strip */}
              <Card
                title="Placement Campaign Strategy"
                subtitle="Lifecycle progression from initial sourcing to job offer conversion"
                action={
                  <Link
                    to="/applications"
                    className="text-xs text-zinc-600 hover:text-zinc-900 font-medium inline-flex items-center gap-1 transition-colors"
                  >
                    Open Kanban <ArrowUpRight className="w-3.5 h-3.5" />
                  </Link>
                }
              >
                <div className="space-y-3.5">
                  {/* Step indicators */}
                  <div className="grid grid-cols-4 gap-2 text-center text-xs">
                    <div className="p-2.5 bg-zinc-50 rounded-md border border-zinc-200/80">
                      <span className="text-[10px] font-mono text-zinc-400 font-medium">STAGE 01</span>
                      <div className="font-semibold text-zinc-800 mt-0.5">Ingest Profile</div>
                      <div className="text-[10px] text-zinc-500 mt-0.5">{resumes.length} parsed</div>
                    </div>
                    <div className="p-2.5 bg-zinc-50 rounded-md border border-zinc-200/80">
                      <span className="text-[10px] font-mono text-zinc-400 font-medium">STAGE 02</span>
                      <div className="font-semibold text-zinc-800 mt-0.5">Target Jobs</div>
                      <div className="text-[10px] text-zinc-500 mt-0.5">{jobs.length} cataloged</div>
                    </div>
                    <div className="p-2.5 bg-zinc-50 rounded-md border border-zinc-200/80">
                      <span className="text-[10px] font-mono text-zinc-700 font-medium">STAGE 03</span>
                      <div className="font-semibold text-zinc-900 mt-0.5">Interviews</div>
                      <div className="text-[10px] text-zinc-600 mt-0.5">{summary.activeInterviews} live</div>
                    </div>
                    <div className="p-2.5 bg-emerald-50/60 rounded-md border border-emerald-200/80">
                      <span className="text-[10px] font-mono text-emerald-700 font-medium">STAGE 04</span>
                      <div className="font-semibold text-emerald-900 mt-0.5">Offers</div>
                      <div className="text-[10px] text-emerald-700 mt-0.5">{summary.offersReceived} final</div>
                    </div>
                  </div>

                  {/* Strategic Action Insights */}
                  <div className="p-3.5 bg-zinc-50/80 rounded-md border border-zinc-200/80 space-y-1.5 text-xs">
                    <div className="flex items-center gap-1.5 font-semibold text-zinc-900 uppercase tracking-wider text-[10px]">
                      <Zap className="w-3.5 h-3.5 text-amber-500" />
                      Recommended Next Actions
                    </div>
                    <ul className="space-y-1 text-zinc-600 font-normal">
                      <li className="flex items-start gap-1.5">
                        <span className="text-zinc-900 font-bold">&bull;</span>
                        <span>Run <strong>Match Fit Analysis</strong> on your top target job opportunities to identify technical skill gaps before applying.</span>
                      </li>
                      <li className="flex items-start gap-1.5">
                        <span className="text-zinc-900 font-bold">&bull;</span>
                        <span>Check interview preparation notes for upcoming rounds and test video meeting links in advance.</span>
                      </li>
                    </ul>
                  </div>
                </div>
              </Card>

              {/* Quick Jump Targets */}
              <div className="grid grid-cols-2 gap-3 text-xs font-medium">
                <Link
                  to="/jobs"
                  className="p-3.5 bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)] hover:border-zinc-300 hover:shadow-sm transition-all flex items-center justify-between group"
                >
                  <div className="flex items-center space-x-2.5">
                    <div className="w-7 h-7 rounded-md bg-zinc-900 text-white flex items-center justify-center">
                      <Target className="w-3.5 h-3.5" />
                    </div>
                    <div>
                      <div className="text-zinc-900 font-semibold">Discover Jobs</div>
                      <span className="text-[11px] text-zinc-500 font-normal">Catalog & requirements</span>
                    </div>
                  </div>
                  <ArrowRight className="w-3.5 h-3.5 text-zinc-400 group-hover:text-zinc-800 transition-transform group-hover:translate-x-0.5" />
                </Link>

                <Link
                  to="/analytics"
                  className="p-3.5 bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)] hover:border-zinc-300 hover:shadow-sm transition-all flex items-center justify-between group"
                >
                  <div className="flex items-center space-x-2.5">
                    <div className="w-7 h-7 rounded-md bg-zinc-900 text-white flex items-center justify-center">
                      <Activity className="w-3.5 h-3.5" />
                    </div>
                    <div>
                      <div className="text-zinc-900 font-semibold">Funnel Analytics</div>
                      <span className="text-[11px] text-zinc-500 font-normal">Skill demand & velocity</span>
                    </div>
                  </div>
                  <ArrowRight className="w-3.5 h-3.5 text-zinc-400 group-hover:text-zinc-800 transition-transform group-hover:translate-x-0.5" />
                </Link>
              </div>
            </div>

            {/* Right 5 Columns: Upcoming Scheduled Interviews & Recent Pipeline Activity */}
            <div className="lg:col-span-5 space-y-4">
              {/* Upcoming Scheduled Interviews Docket */}
              <Card
                title="Upcoming Scheduled Interviews"
                subtitle="Live interviews docket across target employers"
                action={
                  <Link
                    to="/applications"
                    className="text-xs text-zinc-600 hover:text-zinc-900 font-medium inline-flex items-center gap-1"
                  >
                    View Pipeline <ArrowUpRight className="w-3.5 h-3.5" />
                  </Link>
                }
              >
                {summary.upcomingInterviews.length > 0 ? (
                  <div className="space-y-2.5">
                    {summary.upcomingInterviews.map((item) => (
                      <div
                        key={item.id}
                        className="p-3 bg-zinc-50/80 rounded-md border border-zinc-200/80 flex flex-col justify-between gap-2 text-xs shadow-subtle hover:bg-white hover:border-zinc-300 transition-all"
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div>
                            <h4 className="font-semibold text-zinc-900 text-xs">
                              {item.roundName}
                            </h4>
                            <p className="text-[11px] text-zinc-600 flex items-center mt-0.5 font-medium">
                              <Building2 className="w-3 h-3 mr-1 text-zinc-400 shrink-0" />
                              <span>{item.company} • {item.jobTitle}</span>
                            </p>
                          </div>
                          <Badge variant="purple" size="xs">
                            {item.interviewType}
                          </Badge>
                        </div>

                        <div className="flex items-center justify-between pt-1.5 border-t border-zinc-200/60">
                          <span className="text-[11px] text-zinc-500 font-mono flex items-center">
                            <Clock className="w-3 h-3 mr-1 text-zinc-400" />
                            {new Date(item.scheduledAt).toLocaleDateString([], {
                              month: 'short',
                              day: 'numeric',
                            })}{' '}
                            &bull; {new Date(item.scheduledAt).toLocaleTimeString([], {
                              hour: '2-digit',
                              minute: '2-digit',
                            })}
                          </span>

                          {item.meetingLink && (
                            <a
                              href={item.meetingLink}
                              target="_blank"
                              rel="noreferrer"
                              className="shrink-0"
                            >
                              <Button
                                variant="primary"
                                size="xs"
                                leftIcon={<Video className="w-3 h-3" />}
                              >
                                Join Call
                              </Button>
                            </a>
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                ) : (
                  <EmptyState
                    icon={<Calendar className="w-4 h-4 text-zinc-600" />}
                    title="No interviews scheduled"
                    description="Move an application to 'Interviewing' on your Kanban board to schedule upcoming rounds."
                    className="py-6 bg-zinc-50/50 border-none shadow-none"
                  />
                )}
              </Card>

              {/* Recent Status Transition Timeline */}
              <Card
                title="Recent Activity"
                subtitle="Latest status transitions"
              >
                {summary.recentActivity.length > 0 ? (
                  <div className="space-y-2.5 relative pl-3.5 before:absolute before:left-1 before:top-2 before:bottom-2 before:w-0.5 before:bg-zinc-200">
                    {summary.recentActivity.slice(0, 5).map((act) => (
                      <div key={act.id} className="relative text-xs">
                        <div className="absolute -left-3.5 mt-1 w-2 h-2 rounded-full bg-zinc-900 ring-4 ring-white" />
                        <div className="text-[10px] text-zinc-400 font-mono">
                          {new Date(act.eventDate).toLocaleDateString([], { month: 'short', day: 'numeric' })}{' '}
                          &bull; {new Date(act.eventDate).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                        </div>
                        <p className="font-semibold text-zinc-900 mt-0.5">
                          {act.company} &bull; <Badge variant="slate" size="xs">{act.newStatus}</Badge>
                        </p>
                        <p className="text-zinc-500 text-[11px] truncate">{act.jobTitle}</p>
                        {act.note && (
                          <p className="text-zinc-600 text-[11px] italic mt-1 bg-zinc-50 p-1.5 rounded-md border border-zinc-100 leading-relaxed font-sans">
                            &ldquo;{act.note}&rdquo;
                          </p>
                        )}
                      </div>
                    ))}
                  </div>
                ) : (
                  <div className="py-6 text-center text-xs text-zinc-400 font-medium">
                    No recent activity recorded yet.
                  </div>
                )}
              </Card>
            </div>
          </div>
        </div>
      )}

      {/* Quick Action Modals */}
      <ResumeUploadModal
        isOpen={isResumeUploadOpen}
        onClose={() => setIsResumeUploadOpen(false)}
        onSuccess={() => fetchDashboardData()}
      />

      <JobFormModal
        isOpen={isJobFormOpen}
        onClose={() => setIsJobFormOpen(false)}
        onSuccess={() => fetchDashboardData()}
      />

      <NewApplicationModal
        jobs={jobs}
        resumes={resumes}
        isOpen={isNewAppOpen}
        onClose={() => setIsNewAppOpen(false)}
        onSuccess={() => fetchDashboardData()}
      />
    </div>
  );
};
