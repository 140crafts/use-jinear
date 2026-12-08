package co.jinear.core.model.request.task;

import co.jinear.core.configuration.BaseTest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TaskFilterRequestTest extends BaseTest {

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
    void should_accept_valid_task_tags() {
        Set<ConstraintViolation<TaskFilterRequest>> violations = validate(List.of("jin-585", "ds-ticaret-12", "JIN-1"));

        assertThat(violations).isEmpty();
    }

    @Test
    void should_accept_missing_task_tags() {
        Set<ConstraintViolation<TaskFilterRequest>> violations = validate(null);

        assertThat(violations).isEmpty();
    }

    @Test
    void should_refuse_task_tag_without_number() {
        Set<ConstraintViolation<TaskFilterRequest>> violations = validate(List.of("jin"));

        assertThat(violations).isNotEmpty();
    }

    @Test
    void should_refuse_task_tag_with_number_too_long_for_an_integer() {
        Set<ConstraintViolation<TaskFilterRequest>> violations = validate(List.of("jin-12345678901"));

        assertThat(violations).isNotEmpty();
    }

    @Test
    void should_refuse_null_task_tag() {
        List<String> taskTags = new ArrayList<>();
        taskTags.add(null);

        Set<ConstraintViolation<TaskFilterRequest>> violations = validate(taskTags);

        assertThat(violations).isNotEmpty();
    }

    @Test
    void should_refuse_more_than_250_task_tags() {
        List<String> taskTags = Collections.nCopies(251, "jin-1");

        Set<ConstraintViolation<TaskFilterRequest>> violations = validate(taskTags);

        assertThat(violations).isNotEmpty();
    }

    private Set<ConstraintViolation<TaskFilterRequest>> validate(List<String> taskTags) {
        TaskFilterRequest request = new TaskFilterRequest();
        request.setWorkspaceId("workspace-1");
        request.setTaskTags(taskTags);
        return validator.validate(request);
    }
}
