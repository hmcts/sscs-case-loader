package uk.gov.hmcts.reform.sscs.job;

import static java.sql.Timestamp.valueOf;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Date;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.scheduling.TriggerContext;
import org.springframework.scheduling.support.CronTrigger;

class CronExpressionProductionTest {

    private static final String PRODUCTION_CRON_EXPRESSION = "0 0 09-16/1 * * MON-FRI";

    @ParameterizedTest
    @CsvSource({"MONDAY, 9, 0", "TUESDAY, 7, 30", "WEDNESDAY, 16, 0", "THURSDAY, 9, 0", "FRIDAY, 8, 59",
        "SATURDAY, 8, 0", "SUNDAY, 14, 0"})
    void givenCronExpressionForProduction_shouldRunOnlyFromMondayToFridayFrom9To16(
        DayOfWeek dayOfWeek, int hour, int min) {
        CronTrigger trigger = new CronTrigger(PRODUCTION_CRON_EXPRESSION);
        final Date today = valueOf(LocalDateTime.of(LocalDate.now(), LocalTime.of(hour, min))
            .with(TemporalAdjusters.previousOrSame(dayOfWeek)));

        TriggerContext triggerContext = new TriggerContext() {

            public Instant lastScheduledExecution() {
                return today.toInstant();
            }

            public Instant lastActualExecution() {
                return today.toInstant();
            }

            public Instant lastCompletion() {
                return today.toInstant();
            }
        };
        Instant nextExecutionTime = trigger.nextExecution(triggerContext);

        LocalDateTime nextExecution =
            LocalDateTime.ofInstant(nextExecutionTime, ZoneId.systemDefault());
        assertThat(nextExecution.getDayOfWeek()).as("cannot run in Saturday").isNotEqualTo(DayOfWeek.SATURDAY);
        assertThat(nextExecution.getDayOfWeek()).as("cannot run in Sunday").isNotEqualTo(DayOfWeek.SUNDAY);

        assertThat(nextExecution.toLocalTime()).as("has to run at 9 o'clock or after")
            .isAfter(LocalTime.of(8, 59));
        assertThat(nextExecution.toLocalTime()).as("has to run at 16 o'clock or earlier")
            .isBefore(LocalTime.of(16, 1));
    }
}
