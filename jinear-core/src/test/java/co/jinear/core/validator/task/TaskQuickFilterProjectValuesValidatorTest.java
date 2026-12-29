package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCustomFieldFilterVo;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskQuickFilterProjectValuesValidatorTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String CURRENT_ACCOUNT_ID = "account-current";
    private static final String FIELD_ID = "field-1";
    private static final String OPTION_ID = "option-1";
    private static final String VALUE_NOT_IN_PROJECT = "task.quick-filter.value-not-in-project";

    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    @Mock
    private TaskCustomFieldFilterValidator taskCustomFieldFilterValidator;
    @Captor
    private ArgumentCaptor<List<TaskCustomFieldFilterVo>> customFieldFiltersCaptor;

    private TaskQuickFilterProjectValuesValidator taskQuickFilterProjectValuesValidator;

    @BeforeEach
    void setUp() {
        taskQuickFilterProjectValuesValidator = new TaskQuickFilterProjectValuesValidator(
                topicRetrieveService,
                projectWorkflowStatusRetrieveService,
                projectMemberRetrieveService,
                taskCustomFieldRetrieveService,
                taskCustomFieldFilterValidator,
                Mappers.getMapper(TaskQuickFilterVoConverter.class)
        );
    }

    @Test
    void should_refuse_topic_of_another_project() {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId("topic-1");
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setTopicIds(List.of("topic-1", "topic-of-another-project"));
        when(topicRetrieveService.retrieveProjectTopics(PROJECT_ID, criteria.getTopicIds())).thenReturn(List.of(topicDto));

        assertRefusedWith(criteria, VALUE_NOT_IN_PROJECT);
    }

    @Test
    void should_refuse_workflow_status_of_another_project() {
        ProjectWorkflowStatusDto workflowStatusDto = new ProjectWorkflowStatusDto();
        workflowStatusDto.setProjectWorkflowStatusId("status-1");
        when(projectWorkflowStatusRetrieveService.retrieveAll(PROJECT_ID)).thenReturn(List.of(workflowStatusDto));
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setWorkflowStatusIds(List.of("status-of-another-project"));

        assertRefusedWith(criteria, VALUE_NOT_IN_PROJECT);
    }

    @Test
    void should_check_every_person_once_and_refuse_when_one_is_not_a_project_member() {
        TaskQuickFilterCustomFieldFilterVo memberFieldFilter = customFieldFilter();
        memberFieldFilter.setAccountIds(List.of("account-4", "account-1"));
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setOwnerIds(List.of("account-1"));
        criteria.setAssigneeIds(List.of("account-1", "account-2"));
        criteria.setCollaboratorIds(List.of("account-3"));
        criteria.setCustomFieldFilters(List.of(memberFieldFilter));
        List<String> distinctAccountIds = List.of("account-1", "account-2", "account-3", "account-4");
        when(projectMemberRetrieveService.isAllProjectMember(distinctAccountIds, PROJECT_ID)).thenReturn(false);

        assertRefusedWith(criteria, VALUE_NOT_IN_PROJECT);

        verify(projectMemberRetrieveService).isAllProjectMember(distinctAccountIds, PROJECT_ID);
    }

    @Test
    void should_check_custom_field_filter_that_only_has_the_current_account_as_a_member_filter() {
        TaskQuickFilterCustomFieldFilterVo customFieldFilter = customFieldFilter();
        customFieldFilter.setAccountsIncludeCurrentAccount(true);
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setCustomFieldFilters(List.of(customFieldFilter));

        validate(criteria);

        verify(taskCustomFieldFilterValidator).validateFieldsAreAvailableAndFiltersMatchFieldTypes(customFieldFiltersCaptor.capture(), eq(WORKSPACE_ID), eq(PROJECT_ID));
        TaskCustomFieldFilterVo checkedFilter = customFieldFiltersCaptor.getValue().getFirst();
        assertThat(checkedFilter.getTaskCustomFieldId()).isEqualTo(FIELD_ID);
        assertThat(checkedFilter.getAccountIds()).containsExactly(CURRENT_ACCOUNT_ID);
        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_accept_active_option_and_refuse_removed_option_of_custom_field() {
        TaskCustomFieldOptionDto optionDto = new TaskCustomFieldOptionDto();
        optionDto.setTaskCustomFieldOptionId(OPTION_ID);
        TaskCustomFieldDto fieldDto = new TaskCustomFieldDto();
        fieldDto.setTaskCustomFieldId(FIELD_ID);
        fieldDto.setActiveOptions(List.of(optionDto));
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID)).thenReturn(List.of(fieldDto));
        TaskQuickFilterCustomFieldFilterVo activeOptionFilter = customFieldFilter();
        activeOptionFilter.setOptionIds(List.of(OPTION_ID));
        TaskQuickFilterCriteriaVo criteriaWithActiveOption = new TaskQuickFilterCriteriaVo();
        criteriaWithActiveOption.setCustomFieldFilters(List.of(activeOptionFilter));
        TaskQuickFilterCustomFieldFilterVo removedOptionFilter = customFieldFilter();
        removedOptionFilter.setOptionIds(List.of(OPTION_ID, "option-removed"));
        TaskQuickFilterCriteriaVo criteriaWithRemovedOption = new TaskQuickFilterCriteriaVo();
        criteriaWithRemovedOption.setCustomFieldFilters(List.of(removedOptionFilter));

        assertThatCode(() -> validate(criteriaWithActiveOption)).doesNotThrowAnyException();
        assertRefusedWith(criteriaWithRemovedOption, VALUE_NOT_IN_PROJECT);
    }

    private TaskQuickFilterCustomFieldFilterVo customFieldFilter() {
        TaskQuickFilterCustomFieldFilterVo customFieldFilter = new TaskQuickFilterCustomFieldFilterVo();
        customFieldFilter.setTaskCustomFieldId(FIELD_ID);
        return customFieldFilter;
    }

    private void validate(TaskQuickFilterCriteriaVo criteria) {
        taskQuickFilterProjectValuesValidator.validateValuesAreInProject(criteria, WORKSPACE_ID, PROJECT_ID, CURRENT_ACCOUNT_ID);
    }

    private void assertRefusedWith(TaskQuickFilterCriteriaVo criteria, String messageKey) {
        assertThatThrownBy(() -> validate(criteria))
                .isInstanceOf(BusinessException.class)
                .hasMessage(messageKey);
    }
}
