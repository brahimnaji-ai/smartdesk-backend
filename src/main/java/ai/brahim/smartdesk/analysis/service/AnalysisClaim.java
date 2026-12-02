package ai.brahim.smartdesk.analysis.service;

public record AnalysisClaim(long analysisId, long ticketId, int attemptCount, String processingToken) { }
