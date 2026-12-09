package co.jinear.core.repository.reminder;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.reminder.ReminderJob;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/reminder_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/reminder_repository_revert.sql")
class ReminderJobRepositoryTest extends BaseJpaTest {

    @Autowired
    private ReminderJobRepository reminderJobRepository;

    @Test
    void should_find_active_job_by_id_and_convert_its_status() {
        Optional<ReminderJob> job = reminderJobRepository.findByReminderJobIdAndPassiveIdIsNull("jpa-rr-job-b-failed");

        assertThat(job).isPresent();
        assertThat(job.get().getReminderJobStatus()).isEqualTo(ReminderJobStatus.FAILED);
        assertThat(job.get().getReminderId()).isEqualTo("jpa-rr-reminder-b");
    }

    @Test
    void should_not_find_passive_job_by_id() {
        Optional<ReminderJob> job = reminderJobRepository.findByReminderJobIdAndPassiveIdIsNull("jpa-rr-job-a-passive");

        assertThat(job).isEmpty();
    }

    @Test
    void should_find_earliest_active_pending_job_of_reminder() {
        Optional<ReminderJob> job = reminderJobRepository.findFirstByReminderIdAndReminderJobStatusAndPassiveIdIsNullOrderByDateAsc("jpa-rr-reminder-a", ReminderJobStatus.PENDING);

        assertThat(job).isPresent();
        assertThat(job.get().getReminderJobId()).isEqualTo("jpa-rr-job-a-early");
    }

    @Test
    void should_find_no_job_when_reminder_has_none_with_the_status() {
        Optional<ReminderJob> job = reminderJobRepository.findFirstByReminderIdAndReminderJobStatusAndPassiveIdIsNullOrderByDateAsc("jpa-rr-reminder-a", ReminderJobStatus.CANCELLED);

        assertThat(job).isEmpty();
    }

    @Test
    void should_find_active_jobs_with_status_of_given_reminders() {
        List<ReminderJob> jobs = reminderJobRepository.findAllByReminderIdInAndReminderJobStatusAndPassiveIdIsNull(List.of("jpa-rr-reminder-a", "jpa-rr-reminder-b"), ReminderJobStatus.PENDING);

        assertThat(jobs)
                .extracting(ReminderJob::getReminderJobId)
                .containsExactlyInAnyOrder("jpa-rr-job-a-late", "jpa-rr-job-a-early", "jpa-rr-job-b-pending");
    }

    @Test
    void should_find_pending_jobs_strictly_before_date() {
        List<ReminderJob> jobs = reminderJobRepository.findAllByReminderJobStatusAndDateLessThanAndPassiveIdIsNull(ReminderJobStatus.PENDING, localDate("2026-03-02T09:00:00"));

        assertThat(jobs)
                .extracting(ReminderJob::getReminderJobId)
                .containsExactlyInAnyOrder("jpa-rr-job-a-early", "jpa-rr-job-other");
    }

    @Test
    void should_not_find_passive_job_before_date() {
        List<ReminderJob> jobs = reminderJobRepository.findAllByReminderJobStatusAndDateLessThanAndPassiveIdIsNull(ReminderJobStatus.PENDING, localDate("2026-02-20T09:00:00"));

        assertThat(jobs).isEmpty();
    }

    @Test
    void should_update_status_of_all_active_jobs_of_reminder_only() {
        reminderJobRepository.updateAllWithReminderId("jpa-rr-reminder-a", ReminderJobStatus.CANCELLED);

        assertThat(testEntityManager.find(ReminderJob.class, "jpa-rr-job-a-late").getReminderJobStatus()).isEqualTo(ReminderJobStatus.CANCELLED);
        assertThat(testEntityManager.find(ReminderJob.class, "jpa-rr-job-a-early").getReminderJobStatus()).isEqualTo(ReminderJobStatus.CANCELLED);
        assertThat(testEntityManager.find(ReminderJob.class, "jpa-rr-job-a-done").getReminderJobStatus()).isEqualTo(ReminderJobStatus.CANCELLED);
        assertThat(testEntityManager.find(ReminderJob.class, "jpa-rr-job-a-passive").getReminderJobStatus()).isEqualTo(ReminderJobStatus.PENDING);
        assertThat(testEntityManager.find(ReminderJob.class, "jpa-rr-job-b-pending").getReminderJobStatus()).isEqualTo(ReminderJobStatus.PENDING);
        assertThat(testEntityManager.find(ReminderJob.class, "jpa-rr-job-other").getReminderJobStatus()).isEqualTo(ReminderJobStatus.PENDING);
    }

    @Test
    void should_count_active_jobs_of_reminder_at_exact_date() {
        Long count = reminderJobRepository.countAllByReminderIdAndDateAndPassiveIdIsNull("jpa-rr-reminder-a", localDate("2026-03-01T09:00:00"));

        assertThat(count).isEqualTo(1L);
    }

    @Test
    void should_count_zero_when_no_job_at_date_or_job_is_passive() {
        Long otherDate = reminderJobRepository.countAllByReminderIdAndDateAndPassiveIdIsNull("jpa-rr-reminder-a", localDate("2026-03-01T10:00:00"));
        Long passive = reminderJobRepository.countAllByReminderIdAndDateAndPassiveIdIsNull("jpa-rr-reminder-a", localDate("2026-02-15T09:00:00"));

        assertThat(otherDate).isZero();
        assertThat(passive).isZero();
    }

    private ZonedDateTime localDate(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(ZoneId.systemDefault());
    }
}
