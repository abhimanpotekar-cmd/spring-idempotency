package io.github.idempotency.simulator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class SimulatorStatsMultiThreadTest {

    @Test
    @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    @DisplayName("MT record methods when updated from several threads should keep every update")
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
                    assertThat(go.await(15, TimeUnit.SECONDS)).as("start gate opened").isTrue();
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
            assertThat(ready.await(15, TimeUnit.SECONDS)).as("every thread reached the gate").isTrue();
            go.countDown();
            for (Future<?> future : futures) {
                future.get(15, TimeUnit.SECONDS);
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