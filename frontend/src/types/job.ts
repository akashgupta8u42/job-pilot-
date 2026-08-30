export interface JobRequirementsResult {
  title: string;
  requiredSkills: string[];
  niceToHaveSkills: string[];
  experienceLevel: string;
  keyResponsibilities: string[];
  qualifications: string[];
}

export interface JobRequest {
  title: string;
  company: string;
  location?: string;
  sourceUrl?: string;
  salaryRange?: string;
  rawDescription: string;
}

export interface JobResponse {
  id: string;
  title: string;
  company: string;
  location?: string;
  sourceUrl?: string;
  salaryRange?: string;
  rawDescription: string;
  parsedSkills: string[];
  requirements?: JobRequirementsResult | null;
  createdAt: string;
  updatedAt: string;
}
