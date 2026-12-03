package io.github.idempotency.simulator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class SimulatorStatsUnitTest {

    @Test
    @DisplayName("UT summary() when nothing was recorded should format a zero summary")
    void summary_whenNothingRecorded_shouldFormatZeroSummary() {
        // given
        SimulatorStats tested = new SimulatorStats();

        // when
        String summary = tested.summary();

        // then
        assertThat(summary).isEqualTo("Simulated 0 bookings, 0 lost their first answer, 0 attempts: "
                + "no definitive answer x 0");
    }

    @Test
    @DisplayName("UT summary() when outcomes were recorded should add them up and order statuses ascending")
    void summary_whenOutcomesRecorded_shouldAddThemUpAndOrderStatusesAscending() {
        // given
        SimulatorStats tested = new SimulatorStats();
        tested.recordBooking();
        tested.recordAttempt();
        tested.recordDefinitiveAnswer(402);

        tested.recordBooking();
        tested.recordFirstAnswerLost();
        tested.recordAttempt();
        tested.recordAttempt();
        tested.recordDefinitiveAnswer(201);

        tested.recordBooking();
        tested.recordAttempt();
        tested.recordNoDefinitiveAnswer();

        // when
        String summary = tested.summary();

        // then
        assertThat(tested.bookings()).isEqualTo(3);
        assertThat(tested.firstAnswersLost()).isEqualTo(1);
        assertThat(tested.attempts()).isEqualTo(4);
        assertThat(tested.definitiveAnswers(201)).isEqualTo(1);
        assertThat(tested.definitiveAnswers(402)).isEqualTo(1);
        assertThat(tested.definitiveAnswers(500)).isZero();
        assertThat(tested.noDefinitiveAnswer()).isEqualTo(1);
        assertThat(summary).isEqualTo("Simulated 3 bookings, 1 lost their first answer, 4 attempts: "
                + "201 x 1, 402 x 1, no definitive answer x 1");
    }

    @Test
    @DisplayName("UT record methods when updated from several threads should keep every update")
    void record_whenUpdatedFromSeveralThreads_shouldKeepEveryUpdate() throws Exception {
        // given
        SimulatorStats tested = new SimulatorStats();
        int threads = 8;
        int perThread = 250;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        // when
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    for (int i = 0; i < perThread; i++) {
                        tested.recordBooking();
                        tested.recordFirstAnswerLost();
                        tested.recordAttempt();
                        tested.recordDefinitiveAnswer(201);
                        tested.recordNoDefinitiveAnswer();
                    }
                    return null;
                }));
            }
            ready.await();
            go.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        }

        // then
        long total = (long) threads * perThread;
        assertThat(tested.bookings()).isEqualTo(total);
        assertThat(tested.firstAnswersLost()).isEqualTo(total);
        assertThat(tested.attempts()).isEqualTo(total);
        assertThat(tested.definitiveAnswers(201)).isEqualTo(total);
        assertThat(tested.noDefinitiveAnswer()).isEqualTo(total);
    }
}

