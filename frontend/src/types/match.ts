export interface JobMatchResult {
  matchScore: number;
  matchGrade: 'EXCELLENT' | 'STRONG' | 'MODERATE' | 'WEAK';
  matchedSkills: string[];
  missingSkills: string[];
  contextScore: number;
  overlapScore: number;
  tailoringSuggestions: string[];
}

export interface MatchResponse {
  id: string;
  resumeId: string;
  jobId: string;
  matchScore: number;
  matchedSkills: string[];
  missingSkills: string[];
  suggestions: string[];
  createdAt: string;
}
