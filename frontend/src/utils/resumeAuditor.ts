/**
 * Advanced Resume Intelligence Auditor
 * Computes dynamic ATS readability metrics, actionable growth areas, and strength profiles
 * based on actual resume text and detected technical taxonomy.
 */

export interface AtsAuditResult {
  atsScore: number;
  metricsRatio: number; // Percentage of lines with numbers/metrics
  strongVerbsCount: number;
  detectedVerbs: string[];
  dynamicStrengths: string[];
  dynamicGrowthAreas: string[];
}

const STRONG_ACTION_VERBS = [
  'architected',
  'engineered',
  'spearheaded',
  'designed',
  'optimized',
  'automated',
  'developed',
  'implemented',
  'orchestrated',
  'scaled',
  'refactored',
  'deployed',
  'mentored',
  'streamlined',
  'led',
  'built',
];

export function auditResumeContent(
  rawText: string,
  parsedStrengths?: string[],
  parsedImprovementAreas?: string[],
  skills?: {
    languages?: string[];
    frameworks?: string[];
    databases?: string[];
    toolsAndCloud?: string[];
  }
): AtsAuditResult {
  if (!rawText || rawText.trim().length === 0) {
    return {
      atsScore: 50,
      metricsRatio: 0,
      strongVerbsCount: 0,
      detectedVerbs: [],
      dynamicStrengths: parsedStrengths || ['Uploaded resume document.'],
      dynamicGrowthAreas: parsedImprovementAreas || ['Upload a complete resume with detailed work history.'],
    };
  }

  const lines = rawText.split('\n').map((l) => l.trim()).filter((l) => l.length > 20);
  const totalBullets = Math.max(lines.length, 1);

  // 1. Detect quantifiable metrics (% , numbers, ms, X, users, dollars)
  const metricRegex = /\b(\d+[\d,.]*(\%|\+?k|\+?m|ms|s|x|\$)?)\b/i;
  const linesWithMetrics = lines.filter((l) => metricRegex.test(l));
  const metricsRatio = Math.min(100, Math.round((linesWithMetrics.length / totalBullets) * 100));

  // 2. Detect strong action verbs
  const lowerText = rawText.toLowerCase();
  const detectedVerbs = STRONG_ACTION_VERBS.filter((verb) =>
    new RegExp(`\\b${verb}\\b`, 'i').test(lowerText)
  );

  // 3. Compute dynamic tailored strengths
  const dynamicStrengths: string[] = [];
  const langs = skills?.languages || [];
  const frameworks = skills?.frameworks || [];
  const dbs = skills?.databases || [];
  const tools = skills?.toolsAndCloud || [];

  if (langs.length > 0 && frameworks.length > 0) {
    dynamicStrengths.push(
      `Full-stack technical foundation combining ${langs.slice(0, 2).join(', ')} with ${frameworks.slice(0, 2).join(', ')}.`
    );
  } else if (langs.length > 0) {
    dynamicStrengths.push(`Core language proficiency in ${langs.join(', ')}.`);
  }

  if (dbs.length > 0) {
    dynamicStrengths.push(
      `Hands-on data architecture and persistence experience with ${dbs.join(', ')}.`
    );
  }

  if (tools.some((t) => /docker|kubernetes|aws|cloud|ci\/cd|terraform/i.test(t))) {
    const cloudTools = tools.filter((t) => /docker|kubernetes|aws|cloud|ci\/cd|terraform/i.test(t));
    dynamicStrengths.push(
      `Modern DevOps & Cloud infrastructure fluency (${cloudTools.slice(0, 3).join(', ')}).`
    );
  }

  if (detectedVerbs.length >= 3) {
    dynamicStrengths.push(
      `Strong leadership tone using high-impact action verbs (${detectedVerbs.slice(0, 3).join(', ')}).`
    );
  }

  if (metricsRatio >= 40) {
    dynamicStrengths.push(
      `High measurable impact ratio (${metricsRatio}% of experience lines contain quantifiable results).`
    );
  }

  // Fallback to parsed if few
  if (dynamicStrengths.length < 2 && parsedStrengths && parsedStrengths.length > 0) {
    parsedStrengths.forEach((st) => {
      if (!dynamicStrengths.includes(st)) dynamicStrengths.push(st);
    });
  }

  if (dynamicStrengths.length === 0) {
    dynamicStrengths.push('Demonstrated versatility across foundational software engineering competencies.');
  }

  // 4. Compute dynamic tailored growth areas
  const dynamicGrowthAreas: string[] = [];

  if (metricsRatio < 35) {
    dynamicGrowthAreas.push(
      `Low metric density (${metricsRatio}%): Quantify bullet points with latency reductions, throughput scaling, or user milestones.`
    );
  }

  if (!tools.some((t) => /docker|kubernetes|container/i.test(t))) {
    dynamicGrowthAreas.push(
      'Explicitly highlight containerization and orchestration workflows (e.g., Docker, Kubernetes).'
    );
  }

  if (!lowerText.includes('junit') && !lowerText.includes('test') && !lowerText.includes('jest') && !lowerText.includes('mock')) {
    dynamicGrowthAreas.push(
      'Demonstrate code quality rigor by citing automated testing frameworks (JUnit, Mockito, Integration Tests).'
    );
  }

  if (!lowerText.includes('kafka') && !lowerText.includes('rabbit') && !lowerText.includes('event') && !lowerText.includes('stream')) {
    dynamicGrowthAreas.push(
      'Consider showcasing asynchronous messaging or event-driven patterns (Kafka, RabbitMQ, Event Sourcing).'
    );
  }

  if (detectedVerbs.length < 2) {
    dynamicGrowthAreas.push(
      'Replace passive phrases ("worked on", "assisted with") with strong action verbs ("architected", "spearheaded").'
    );
  }

  // Fallback to parsed if needed
  if (dynamicGrowthAreas.length < 2 && parsedImprovementAreas && parsedImprovementAreas.length > 0) {
    parsedImprovementAreas.forEach((imp) => {
      if (!dynamicGrowthAreas.includes(imp)) dynamicGrowthAreas.push(imp);
    });
  }

  if (dynamicGrowthAreas.length === 0) {
    dynamicGrowthAreas.push(
      'Ensure recent role descriptions highlight modern system design principles and cross-functional leadership.'
    );
  }

  // 5. Calculate ATS Score (0-100)
  const baseScore = 60;
  const metricBonus = Math.min(20, Math.round(metricsRatio * 0.25));
  const verbsBonus = Math.min(10, detectedVerbs.length * 2);
  const skillsBonus = Math.min(10, (langs.length + frameworks.length + dbs.length + tools.length) * 0.8);
  const atsScore = Math.min(98, Math.max(50, Math.round(baseScore + metricBonus + verbsBonus + skillsBonus)));

  return {
    atsScore,
    metricsRatio,
    strongVerbsCount: detectedVerbs.length,
    detectedVerbs,
    dynamicStrengths,
    dynamicGrowthAreas,
  };
}
