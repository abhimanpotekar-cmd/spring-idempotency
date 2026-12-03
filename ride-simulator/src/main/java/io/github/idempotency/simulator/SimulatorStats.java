package io.github.idempotency.simulator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Counts the simulator's bookings and attempts across threads and logs one summary line on shutdown.
 */
@Component
public class SimulatorStats {

    private static final Logger log = LoggerFactory.getLogger(SimulatorStats.class);

    private final LongAdder bookings = new LongAdder();
    private final LongAdder firstAnswersLost = new LongAdder();
    private final LongAdder attempts = new LongAdder();
    private final LongAdder noDefinitiveAnswer = new LongAdder();
    private final ConcurrentMap<Integer, LongAdder> definitiveAnswers = new ConcurrentHashMap<>();

    void recordBooking() {
        bookings.increment();
    }

    void recordFirstAnswerLost() {
        firstAnswersLost.increment();
    }

    void recordAttempt() {
        attempts.increment();
    }

    void recordDefinitiveAnswer(int status) {
        definitiveAnswers.computeIfAbsent(status, ignored -> new LongAdder()).increment();
    }

    void recordNoDefinitiveAnswer() {
        noDefinitiveAnswer.increment();
    }

    long bookings() {
        return bookings.sum();
    }

    long firstAnswersLost() {
        return firstAnswersLost.sum();
    }

    long attempts() {
        return attempts.sum();
    }

    long definitiveAnswers(int status) {
        LongAdder count = definitiveAnswers.get(status);
        return count == null ? 0L : count.sum();
    }

    long noDefinitiveAnswer() {
        return noDefinitiveAnswer.sum();
    }

    /**
     * @return the summary line with definitive statuses ordered ascending
     */
    String summary() {
        List<String> outcomes = new ArrayList<>();
        definitiveAnswers.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> outcomes.add("%d x %d".formatted(entry.getKey(), entry.getValue().sum())));
        outcomes.add("no definitive answer x %d".formatted(noDefinitiveAnswer.sum()));
        return "Simulated %d bookings, %d lost their first answer, %d attempts: %s".formatted(
                bookings.sum(),
                firstAnswersLost.sum(),
                attempts.sum(),
                String.join(", ", outcomes)
        );
    }

    @EventListener(ContextClosedEvent.class)
    void onContextClosed() {
        log.info("{}", summary());
    }
}
