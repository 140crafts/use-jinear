package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterCriteriaRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterInitializeRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterNameUpdateRequest;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterActivityService;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterRetrieveService;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskQuickFilterCriteriaValidator;
import co.jinear.core.validator.task.TaskQuickFilterTypeValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskQuickFilterManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String QUICK_FILTER_ID = "quick-filter-1";
    private static final String DEFAULT_CANNOT_BE_CHANGED_MESSAGE_KEY = "task.quick-filter.default-cannot-be-changed";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private TaskQuickFilterCriteriaValidator taskQuickFilterCriteriaValidator;
    @Mock
    private TaskQuickFilterRetrieveService taskQuickFilterRetrieveService;
    @Mock
    private TaskQuickFilterService taskQuickFilterService;
    @Mock
    private TaskQuickFilterVoConverter taskQuickFilterVoConverter;
    @Mock
    private TaskQuickFilterActivityService taskQuickFilterActivityService;

    private TaskQuickFilterDto taskQuickFilterDto;
    private TaskQuickFilterManager taskQuickFilterManager;

    @BeforeEach
    void setUp() {
        taskQuickFilterManager = new TaskQuickFilterManager(
                sessionInfoService,
                projectRetrieveService,
                projectAccessValidator,
                taskQuickFilterCriteriaValidator,
                new TaskQuickFilterTypeValidator(),
                taskQuickFilterRetrieveService,
                taskQuickFilterService,
                taskQuickFilterVoConverter,
                taskQuickFilterActivityService
        );
        taskQuickFilterDto = new TaskQuickFilterDto();
        taskQuickFilterDto.setTaskQuickFilterId(QUICK_FILTER_ID);
        taskQuickFilterDto.setWorkspaceId(WORKSPACE_ID);
        taskQuickFilterDto.setProjectId(PROJECT_ID);
        taskQuickFilterDto.setQuickFilterType(TaskQuickFilterType.USER_DEFINED);
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        lenient().when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        lenient().when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        lenient().when(taskQuickFilterRetrieveService.retrieve(QUICK_FILTER_ID)).thenReturn(taskQuickFilterDto);
    }

    @Test
    void should_list_quick_filters_for_account_with_project_access() {
        when(taskQuickFilterRetrieveService.retrieveQuickFiltersOfProjectInOrder(PROJECT_ID)).thenReturn(List.of(taskQuickFilterDto));

        List<TaskQuickFilterDto> listed = taskQuickFilterManager.retrieveQuickFiltersOfProjectInOrder(PROJECT_ID).getTaskQuickFilterDtoList();

        assertThat(listed).containsExactly(taskQuickFilterDto);
        verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
    }

    @Test
    void should_initialize_quick_filter_and_write_activity() {
        TaskQuickFilterInitializeRequest request = new TaskQuickFilterInitializeRequest();
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        TaskQuickFilterInitializeVo vo = new TaskQuickFilterInitializeVo();
        vo.setCriteria(criteria);
        when(taskQuickFilterVoConverter.map(request, WORKSPACE_ID, PROJECT_ID)).thenReturn(vo);
        when(taskQuickFilterService.initialize(vo)).thenReturn(taskQuickFilterDto);

        TaskQuickFilterDto created = taskQuickFilterManager.initializeQuickFilter(PROJECT_ID, request).getTaskQuickFilterDto();

        assertThat(created).isSameAs(taskQuickFilterDto);
        verify(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
        verify(taskQuickFilterCriteriaValidator).validateCriteriaForProject(criteria, WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID);
        verify(taskQuickFilterActivityService).initializeTaskQuickFilterInitializedActivity(ACCOUNT_ID, SESSION_ID, taskQuickFilterDto);
    }

    @Test
    void should_not_save_criteria_that_are_not_valid() {
        TaskQuickFilterCriteriaRequest request = new TaskQuickFilterCriteriaRequest();
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        when(taskQuickFilterVoConverter.map(request)).thenReturn(criteria);
        doThrow(new BusinessException()).when(taskQuickFilterCriteriaValidator).validateCriteriaForProject(criteria, WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskQuickFilterManager.replaceCriteria(QUICK_FILTER_ID, request)).isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskQuickFilterService, taskQuickFilterActivityService);
    }

    @Test
    void should_replace_criteria_and_write_activity() {
        TaskQuickFilterCriteriaRequest request = new TaskQuickFilterCriteriaRequest();
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        TaskQuickFilterDto updated = new TaskQuickFilterDto();
        when(taskQuickFilterVoConverter.map(request)).thenReturn(criteria);
        when(taskQuickFilterService.replaceCriteria(PROJECT_ID, QUICK_FILTER_ID, criteria, ACCOUNT_ID)).thenReturn(updated);

        TaskQuickFilterDto returned = taskQuickFilterManager.replaceCriteria(QUICK_FILTER_ID, request).getTaskQuickFilterDto();

        assertThat(returned).isSameAs(updated);
        verify(taskQuickFilterActivityService).initializeTaskQuickFilterCriteriaChangedActivity(ACCOUNT_ID, SESSION_ID, updated);
    }

    @Test
    void should_update_name_and_write_activity() {
        TaskQuickFilterNameUpdateRequest request = new TaskQuickFilterNameUpdateRequest();
        request.setName("Urgent");
        TaskQuickFilterDto updated = new TaskQuickFilterDto();
        when(taskQuickFilterService.updateName(PROJECT_ID, QUICK_FILTER_ID, "Urgent")).thenReturn(updated);

        TaskQuickFilterDto returned = taskQuickFilterManager.updateName(QUICK_FILTER_ID, request).getTaskQuickFilterDto();

        assertThat(returned).isSameAs(updated);
        verify(taskQuickFilterActivityService).initializeTaskQuickFilterNameChangedActivity(ACCOUNT_ID, SESSION_ID, taskQuickFilterDto, updated);
    }

    @Test
    void should_change_order_and_remove_and_write_activities() {
        taskQuickFilterManager.changeOrder(QUICK_FILTER_ID, 2);
        taskQuickFilterManager.removeQuickFilter(QUICK_FILTER_ID);

        verify(taskQuickFilterService).changeOrder(PROJECT_ID, QUICK_FILTER_ID, 2);
        verify(taskQuickFilterActivityService).initializeTaskQuickFilterOrderChangedActivity(ACCOUNT_ID, SESSION_ID, taskQuickFilterDto, 2);
        verify(taskQuickFilterService).removeAndCloseGapInOrder(PROJECT_ID, QUICK_FILTER_ID, ACCOUNT_ID);
        verify(taskQuickFilterActivityService).initializeTaskQuickFilterRemovedActivity(ACCOUNT_ID, SESSION_ID, taskQuickFilterDto);
    }

    @Test
    void should_refuse_to_rename_replace_criteria_of_and_remove_default_quick_filter() {
        taskQuickFilterDto.setQuickFilterType(TaskQuickFilterType.ACTIVE);
        TaskQuickFilterNameUpdateRequest nameUpdateRequest = new TaskQuickFilterNameUpdateRequest();
        TaskQuickFilterCriteriaRequest criteriaRequest = new TaskQuickFilterCriteriaRequest();

        assertThatThrownBy(() -> taskQuickFilterManager.updateName(QUICK_FILTER_ID, nameUpdateRequest)).hasMessage(DEFAULT_CANNOT_BE_CHANGED_MESSAGE_KEY);
        assertThatThrownBy(() -> taskQuickFilterManager.replaceCriteria(QUICK_FILTER_ID, criteriaRequest)).hasMessage(DEFAULT_CANNOT_BE_CHANGED_MESSAGE_KEY);
        assertThatThrownBy(() -> taskQuickFilterManager.removeQuickFilter(QUICK_FILTER_ID)).hasMessage(DEFAULT_CANNOT_BE_CHANGED_MESSAGE_KEY);

        verifyNoInteractions(taskQuickFilterService, taskQuickFilterActivityService);
    }

    @Test
    void should_hide_and_reorder_default_quick_filter_and_write_activities() {
        taskQuickFilterDto.setQuickFilterType(TaskQuickFilterType.ACTIVE);
        TaskQuickFilterDto updated = new TaskQuickFilterDto();
        when(taskQuickFilterService.updateIsHidden(PROJECT_ID, QUICK_FILTER_ID, true)).thenReturn(updated);

        TaskQuickFilterDto returned = taskQuickFilterManager.updateIsHidden(QUICK_FILTER_ID, true).getTaskQuickFilterDto();
        taskQuickFilterManager.changeOrder(QUICK_FILTER_ID, 2);

        assertThat(returned).isSameAs(updated);
        verify(taskQuickFilterActivityService).initializeTaskQuickFilterIsHiddenChangedActivity(ACCOUNT_ID, SESSION_ID, taskQuickFilterDto, updated);
        verify(taskQuickFilterService).changeOrder(PROJECT_ID, QUICK_FILTER_ID, 2);
    }

    @Test
    void should_refuse_every_change_of_account_that_is_not_an_admin() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
        TaskQuickFilterInitializeRequest initializeRequest = new TaskQuickFilterInitializeRequest();
        TaskQuickFilterNameUpdateRequest nameUpdateRequest = new TaskQuickFilterNameUpdateRequest();
        TaskQuickFilterCriteriaRequest criteriaRequest = new TaskQuickFilterCriteriaRequest();

        assertThatThrownBy(() -> taskQuickFilterManager.initializeQuickFilter(PROJECT_ID, initializeRequest)).isInstanceOf(NoAccessException.class);
        assertThatThrownBy(() -> taskQuickFilterManager.updateName(QUICK_FILTER_ID, nameUpdateRequest)).isInstanceOf(NoAccessException.class);
        assertThatThrownBy(() -> taskQuickFilterManager.replaceCriteria(QUICK_FILTER_ID, criteriaRequest)).isInstanceOf(NoAccessException.class);
        assertThatThrownBy(() -> taskQuickFilterManager.updateIsHidden(QUICK_FILTER_ID, true)).isInstanceOf(NoAccessException.class);
        assertThatThrownBy(() -> taskQuickFilterManager.changeOrder(QUICK_FILTER_ID, 0)).isInstanceOf(NoAccessException.class);
        assertThatThrownBy(() -> taskQuickFilterManager.removeQuickFilter(QUICK_FILTER_ID)).isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskQuickFilterService, taskQuickFilterActivityService);
    }
}
