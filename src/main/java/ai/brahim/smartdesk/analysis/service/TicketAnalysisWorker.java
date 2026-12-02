package ai.brahim.smartdesk.analysis.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "smartdesk.ai.enabled", havingValue = "true")
public class TicketAnalysisWorker {
    private static final Logger log = LoggerFactory.getLogger(TicketAnalysisWorker.class);
    private final TicketAnalysisFacade analysisFacade;

    public TicketAnalysisWorker(TicketAnalysisFacade analysisFacade) {
        this.analysisFacade = analysisFacade;
    }

    @Scheduled(fixedDelayString = "${smartdesk.ai.poll-delay-ms:5000}")
    public void processOneQueuedAnalysis() {
        try {
            analysisFacade.processNext();
        } catch (RuntimeException exception) {
            // Leave uncompleted claims to their database lease; no provider or ticket text is logged.
            log.error("AI analysis worker iteration failed: {}", exception.getClass().getSimpleName());
        }
    }
}
