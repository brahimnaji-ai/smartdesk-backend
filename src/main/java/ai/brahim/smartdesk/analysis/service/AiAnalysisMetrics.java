package ai.brahim.smartdesk.analysis.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

/** Low-cardinality operational metrics for the persisted Gemini worker. */
@Component
public class AiAnalysisMetrics {
    private final MeterRegistry registry;
    private final Counter attempts;
    private final Counter errors;
    private final Timer duration;

    public AiAnalysisMetrics(MeterRegistry registry) {
        this.registry = registry;
        this.attempts = Counter.builder("smartdesk.ai.analysis.attempts")
                .description("Number of persisted AI analysis attempts processed")
                .register(registry);
        this.errors = Counter.builder("smartdesk.ai.analysis.errors")
                .description("Number of AI analysis attempts that failed")
                .register(registry);
        this.duration = Timer.builder("smartdesk.ai.analysis.duration")
                .description("Time spent waiting for the AI analysis provider")
                .register(registry);
    }

    public void recordAttempt() { attempts.increment(); }
    public void recordError() { errors.increment(); }
    public Timer.Sample startProviderCall() { return Timer.start(registry); }
    public void stopProviderCall(Timer.Sample sample) { sample.stop(duration); }
}

