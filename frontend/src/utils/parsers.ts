import { ResumeAnalysisResult } from '../types/resume.js';

export function parseResumeData(data: unknown): ResumeAnalysisResult | null {
  if (!data) return null;
  if (typeof data === 'object') {
    return data as ResumeAnalysisResult;
  }
  if (typeof data === 'string') {
    try {
      const parsed = JSON.parse(data);
      if (typeof parsed === 'object' && parsed !== null) {
        return parsed as ResumeAnalysisResult;
      }
    } catch {
      return null;
    }
  }
  return null;
}

export function parseSkills(skills: unknown): string[] {
  if (!skills) return [];
  if (Array.isArray(skills)) {
    return skills.map((s) => String(s).trim()).filter(Boolean);
  }
  if (typeof skills === 'string') {
    try {
      const parsed = JSON.parse(skills);
      if (Array.isArray(parsed)) {
        return parsed.map((s) => String(s).trim()).filter(Boolean);
      }
    } catch {
      // If it's a comma-separated or plain string
      return skills
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
    }
  }
  return [];
}
