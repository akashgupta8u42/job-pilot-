export interface SkillsDto {
  languages: string[];
  frameworks: string[];
  databases: string[];
  toolsAndCloud: string[];
}

export interface ResumeAnalysisResult {
  summary: string;
  skills: SkillsDto;
  highlights: string[];
  strengths: string[];
  improvementAreas: string[];
}

export interface ResumeResponse {
  id: string;
  fileName: string;
  fileType: string;
  fileSize: number;
  rawText: string;
  parsedData: ResumeAnalysisResult | null;
  isPrimary: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface PageResponse<T> {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  isLast: boolean;
}
