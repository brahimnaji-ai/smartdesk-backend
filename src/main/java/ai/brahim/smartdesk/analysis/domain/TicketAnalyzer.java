package ai.brahim.smartdesk.analysis.domain;

public interface TicketAnalyzer {
    TicketAnalysisRecommendation analyze(TicketAnalysisRequest request);
}
