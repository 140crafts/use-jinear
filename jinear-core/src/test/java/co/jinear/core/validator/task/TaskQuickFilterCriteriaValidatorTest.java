package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskQuickFilterRelativeTimespan;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class TaskQuickFilterCriteriaValidatorTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String CURRENT_ACCOUNT_ID = "account-current";
    private static final ZonedDateTime START = ZonedDateTime.parse("2026-12-01T00:00:00Z");

    @Mock
    private TaskQuickFilterProjectValuesValidator taskQuickFilterProjectValuesValidator;

    private TaskQuickFilterCriteriaValidator taskQuickFilterCriteriaValidator;

    @BeforeEach
    void setUp() {
        taskQuickFilterCriteriaValidator = new TaskQuickFilterCriteriaValidator(taskQuickFilterProjectValuesValidator);
    }

    @Test
    void should_refuse_criteria_without_any_filter() {
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setTopicIds(List.of());
        criteria.setAssigneesIncludeCurrentAccount(false);

        assertRefusedWith(criteria, "task.quick-filter.criteria-missing");
        verifyNoInteractions(taskQuickFilterProjectValuesValidator);
    }

    @Test
    void should_accept_criteria_with_a_single_filter() {
        TaskQuickFilterCriteriaVo assignedToCurrentAccount = new TaskQuickFilterCriteriaVo();
        assignedToCurrentAccount.setAssigneesIncludeCurrentAccount(true);
        TaskQuickFilterCriteriaVo thisWeek = new TaskQuickFilterCriteriaVo();
        thisWeek.setRelativeTimespan(TaskQuickFilterRelativeTimespan.THIS_WEEK);
        TaskQuickFilterCriteriaVo fromDate = new TaskQuickFilterCriteriaVo();
        fromDate.setTimespanStart(START);
        TaskQuickFilterCriteriaVo backlog = new TaskQuickFilterCriteriaVo();
        backlog.setWorkflowStateGroups(List.of(ProjectWorkflowStateGroup.BACKLOG));

        assertThatCode(() -> validate(assignedToCurrentAccount)).doesNotThrowAnyException();
        assertThatCode(() -> validate(thisWeek)).doesNotThrowAnyException();
        assertThatCode(() -> validate(fromDate)).doesNotThrowAnyException();
        assertThatCode(() -> validate(backlog)).doesNotThrowAnyException();
        verify(taskQuickFilterProjectValuesValidator).validateValuesAreInProject(backlog, WORKSPACE_ID, PROJECT_ID, CURRENT_ACCOUNT_ID);
    }

    @Test
    void should_refuse_relative_period_together_with_a_date() {
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setRelativeTimespan(TaskQuickFilterRelativeTimespan.THIS_MONTH);
        criteria.setTimespanEnd(START);

        assertRefusedWith(criteria, "task.quick-filter.relative-timespan-or-dates");
    }

    @Test
    void should_refuse_start_date_after_end_date() {
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setTimespanStart(START);
        criteria.setTimespanEnd(START.minusDays(1));

        assertRefusedWith(criteria, "task.quick-filter.timespan-start-after-end");
    }

    private void validate(TaskQuickFilterCriteriaVo criteria) {
        taskQuickFilterCriteriaValidator.validateCriteriaForProject(criteria, WORKSPACE_ID, PROJECT_ID, CURRENT_ACCOUNT_ID);
    }

    private void assertRefusedWith(TaskQuickFilterCriteriaVo criteria, String messageKey) {
        assertThatThrownBy(() -> validate(criteria))
                .isInstanceOf(BusinessException.class)
                .hasMessage(messageKey);
    }
}
