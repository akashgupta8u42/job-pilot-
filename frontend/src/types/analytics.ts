import { ApplicationStatus } from './application.js';
import { InterviewType } from './interview.js';

export interface UpcomingInterviewDto {
  id: string;
  applicationId: string;
  jobTitle: string;
  company: string;
  roundName: string;
  interviewType: InterviewType;
  scheduledAt: string;
  durationMinutes: number;
  meetingLink?: string;
}

export interface RecentActivityDto {
  id: string;
  applicationId: string;
  jobTitle: string;
  company: string;
  previousStatus?: ApplicationStatus;
  newStatus: ApplicationStatus;
  note?: string;
  eventDate: string;
}

export interface DashboardSummaryResponse {
  totalApplications: number;
  activeApplications: number;
  activeInterviews: number;
  offersReceived: number;
  averageMatchScore: number;
  upcomingInterviews: UpcomingInterviewDto[];
  recentActivity: RecentActivityDto[];
}

export interface FunnelStatsResponse {
  totalApplications: number;
  appliedCount: number;
  screeningCount: number;
  interviewingCount: number;
  offerCount: number;
  acceptedCount: number;
  rejectedCount: number;
  withdrawnCount: number;
  screeningRate: number;
  interviewRate: number;
  offerRate: number;
  acceptanceRate: number;
  stageBreakdown: Record<ApplicationStatus, number>;
}

export interface SkillDemandDto {
  skillName: string;
  jobCount: number;
  demandPercentage: number;
  inPrimaryResume: boolean;
}

export interface SkillAnalyticsResponse {
  totalJobsAnalyzed: number;
  totalUniqueSkills: number;
  matchedSkillsCount: number;
  missingSkillsCount: number;
  topDemandedSkills: SkillDemandDto[];
}

export interface VelocityPointDto {
  period: string;
  label: string;
  applicationCount: number;
  startDate: string;
  endDate: string;
}

export interface VelocityResponse {
  timeframe: 'weekly' | 'monthly';
  totalSubmitted: number;
  averagePerPeriod: number;
  averageResponseTimeDays: number;
  velocityPoints: VelocityPointDto[];
}
