package co.jinear.core.model.request.task;

import co.jinear.core.configuration.BaseTest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TaskInitializeRequestTest extends BaseTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void should_refuse_reminder_date_in_the_past() {
        TaskInitializeReminderRequest reminder = new TaskInitializeReminderRequest();
        reminder.setSpecificRemindDate(ZonedDateTime.now().minusHours(1));
        TaskInitializeRequest request = buildRequest();
        request.setReminder(reminder);

        Set<ConstraintViolation<TaskInitializeRequest>> violations = validator.validate(request);

        assertThat(violations)
                .extracting(ConstraintViolation::getMessage)
                .containsExactly("task.reminder.initialize.date-not-future");
    }

    @Test
    void should_accept_reminder_date_in_the_future() {
        TaskInitializeReminderRequest reminder = new TaskInitializeReminderRequest();
        reminder.setSpecificRemindDate(ZonedDateTime.now().plusHours(1));
        TaskInitializeRequest request = buildRequest();
        request.setReminder(reminder);

        Set<ConstraintViolation<TaskInitializeRequest>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    private TaskInitializeRequest buildRequest() {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId("workspace-1");
        request.setProjectId("project-1");
        request.setTitle("Release");
        return request;
    }
}
