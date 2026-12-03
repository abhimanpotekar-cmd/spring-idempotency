package io.github.idempotency.simulator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
}