package co.jinear.core.service.project.workflow;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectWorkflowStatusConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.vo.project.workflow.InitializeProjectWorkflowStatusVo;
import co.jinear.core.repository.ProjectWorkflowStatusRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectWorkflowStatusServiceTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String STATUS_ID = "status-1";
    private static final String OTHER_STATUS_ID = "status-2";
    private static final String THIRD_STATUS_ID = "status-3";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String ICON_COLOR = "2863d9";

    @Mock
    private ProjectWorkflowStatusRepository projectWorkflowStatusRepository;
    @Mock
    private ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    @Mock
    private ProjectWorkflowStatusLockService projectWorkflowStatusLockService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private ProjectWorkflowStatusConverter projectWorkflowStatusConverter;

    private ProjectWorkflowStatusService projectWorkflowStatusService;

    @BeforeEach
    void setUp() {
        projectWorkflowStatusService = new ProjectWorkflowStatusService(
                projectWorkflowStatusRepository,
                projectWorkflowStatusRetrieveService,
                projectWorkflowStatusLockService,
                passiveService,
                projectWorkflowStatusConverter
        );
    }

    @Test
    void should_save_new_status_with_next_order_inside_lock() {
        InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo = buildInitializeVo();
        ProjectWorkflowStatus projectWorkflowStatus = new ProjectWorkflowStatus();
        ProjectWorkflowStatus savedStatus = new ProjectWorkflowStatus();
        ProjectWorkflowStatusDto projectWorkflowStatusDto = new ProjectWorkflowStatusDto();
        when(projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(2L);
        when(projectWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(2);
        when(projectWorkflowStatusConverter.map(initializeProjectWorkflowStatusVo)).thenReturn(projectWorkflowStatus);
        when(projectWorkflowStatusRepository.saveAndFlush(projectWorkflowStatus)).thenReturn(savedStatus);
        when(projectWorkflowStatusConverter.map(savedStatus)).thenReturn(projectWorkflowStatusDto);

        ProjectWorkflowStatusDto result = projectWorkflowStatusService.initializeProjectWorkflowStatus(initializeProjectWorkflowStatusVo);

        assertThat(result).isSameAs(projectWorkflowStatusDto);
        assertThat(projectWorkflowStatus.getOrder()).isEqualTo(2);
        InOrder inOrder = Mockito.inOrder(projectWorkflowStatusLockService, projectWorkflowStatusRetrieveService, projectWorkflowStatusRepository);
        inOrder.verify(projectWorkflowStatusLockService).lockProjectWorkflow(PROJECT_ID);
        inOrder.verify(projectWorkflowStatusRetrieveService).retrieveNextAvailableOrderNo(PROJECT_ID, ProjectWorkflowStateGroup.STARTED);
        inOrder.verify(projectWorkflowStatusRepository).saveAndFlush(projectWorkflowStatus);
        inOrder.verify(projectWorkflowStatusLockService).unlockProjectWorkflow(PROJECT_ID);
    }

    @Test
    void should_refuse_new_status_when_state_group_is_over_limit() {
        InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo = buildInitializeVo();
        when(projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(101L);

        assertThatThrownBy(() -> projectWorkflowStatusService.initializeProjectWorkflowStatus(initializeProjectWorkflowStatusVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.workflow-status.max-count-exceeded");

        verifyNoInteractions(projectWorkflowStatusLockService, projectWorkflowStatusRepository);
    }

    @Test
    void should_unlock_when_saving_new_status_fails() {
        InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo = buildInitializeVo();
        ProjectWorkflowStatus projectWorkflowStatus = new ProjectWorkflowStatus();
        when(projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(0L);
        when(projectWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(0);
        when(projectWorkflowStatusConverter.map(initializeProjectWorkflowStatusVo)).thenReturn(projectWorkflowStatus);
        when(projectWorkflowStatusRepository.saveAndFlush(projectWorkflowStatus)).thenThrow(new IllegalStateException("db down"));

        assertThatThrownBy(() -> projectWorkflowStatusService.initializeProjectWorkflowStatus(initializeProjectWorkflowStatusVo))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("db down");

        verify(projectWorkflowStatusLockService).unlockProjectWorkflow(PROJECT_ID);
    }

    @Test
    void should_passivize_status_and_renumber_rest_of_group_inside_lock() {
        ProjectWorkflowStatus removedStatus = buildStatus(STATUS_ID, 1);
        ProjectWorkflowStatus firstRemaining = buildStatus(OTHER_STATUS_ID, 0);
        ProjectWorkflowStatus secondRemaining = buildStatus(THIRD_STATUS_ID, 2);
        List<ProjectWorkflowStatus> remainingStatuses = List.of(firstRemaining, secondRemaining);
        when(projectWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(removedStatus);
        when(projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(3L);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);
        when(projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(remainingStatuses);

        projectWorkflowStatusService.removeProjectWorkflowStatus(STATUS_ID, ACCOUNT_ID);

        assertThat(removedStatus.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(firstRemaining.getOrder()).isZero();
        assertThat(secondRemaining.getOrder()).isEqualTo(1);
        InOrder inOrder = Mockito.inOrder(projectWorkflowStatusLockService, projectWorkflowStatusRepository);
        inOrder.verify(projectWorkflowStatusLockService).lockProjectWorkflow(PROJECT_ID);
        inOrder.verify(projectWorkflowStatusRepository).save(removedStatus);
        inOrder.verify(projectWorkflowStatusRepository).saveAll(remainingStatuses);
        inOrder.verify(projectWorkflowStatusLockService).unlockProjectWorkflow(PROJECT_ID);
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, 1L})
    void should_refuse_removing_last_status_of_group_and_unlock(long countInGroup) {
        ProjectWorkflowStatus removedStatus = buildStatus(STATUS_ID, 0);
        when(projectWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(removedStatus);
        when(projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(countInGroup);

        assertThatThrownBy(() -> projectWorkflowStatusService.removeProjectWorkflowStatus(STATUS_ID, ACCOUNT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.workflow-status.cannot-remove-last");

        assertThat(removedStatus.getPassiveId()).isNull();
        verify(projectWorkflowStatusLockService).unlockProjectWorkflow(PROJECT_ID);
        verifyNoInteractions(passiveService, projectWorkflowStatusRepository);
    }

    @Test
    void should_swap_orders_of_two_statuses() {
        ProjectWorkflowStatus projectWorkflowStatus = buildStatus(STATUS_ID, 0);
        ProjectWorkflowStatus replaceWithStatus = buildStatus(OTHER_STATUS_ID, 3);
        when(projectWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(projectWorkflowStatus);
        when(projectWorkflowStatusRetrieveService.retrieveEntity(OTHER_STATUS_ID)).thenReturn(replaceWithStatus);

        projectWorkflowStatusService.changeProjectWorkflowStatusOrder(STATUS_ID, OTHER_STATUS_ID);

        assertThat(projectWorkflowStatus.getOrder()).isEqualTo(3);
        assertThat(replaceWithStatus.getOrder()).isZero();
        verify(projectWorkflowStatusRepository).save(projectWorkflowStatus);
        verify(projectWorkflowStatusRepository).save(replaceWithStatus);
    }

    @Test
    void should_set_order_from_position_in_submitted_list_inside_lock() {
        ProjectWorkflowStatus firstStatus = buildStatus(STATUS_ID, 0);
        ProjectWorkflowStatus secondStatus = buildStatus(OTHER_STATUS_ID, 1);
        ProjectWorkflowStatus thirdStatus = buildStatus(THIRD_STATUS_ID, 2);
        List<ProjectWorkflowStatus> statuses = List.of(firstStatus, secondStatus, thirdStatus);
        when(projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(statuses);

        projectWorkflowStatusService.reorderProjectWorkflowStatuses(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED, List.of(THIRD_STATUS_ID, STATUS_ID, OTHER_STATUS_ID));

        assertThat(thirdStatus.getOrder()).isZero();
        assertThat(firstStatus.getOrder()).isEqualTo(1);
        assertThat(secondStatus.getOrder()).isEqualTo(2);
        InOrder inOrder = Mockito.inOrder(projectWorkflowStatusLockService, projectWorkflowStatusRepository);
        inOrder.verify(projectWorkflowStatusLockService).lockProjectWorkflow(PROJECT_ID);
        inOrder.verify(projectWorkflowStatusRepository).saveAll(statuses);
        inOrder.verify(projectWorkflowStatusLockService).unlockProjectWorkflow(PROJECT_ID);
    }

    @Test
    void should_refuse_reorder_when_submitted_list_misses_a_status() {
        List<ProjectWorkflowStatus> statuses = List.of(buildStatus(STATUS_ID, 0), buildStatus(OTHER_STATUS_ID, 1));
        when(projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(statuses);

        assertThatThrownBy(() -> projectWorkflowStatusService.reorderProjectWorkflowStatuses(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED, List.of(STATUS_ID)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.workflow-status.reorder-list-mismatch");

        verify(projectWorkflowStatusLockService).unlockProjectWorkflow(PROJECT_ID);
        verify(projectWorkflowStatusRepository, never()).saveAll(anyList());
    }

    @Test
    void should_refuse_reorder_when_submitted_list_has_duplicate_ids() {
        List<ProjectWorkflowStatus> statuses = List.of(buildStatus(STATUS_ID, 0), buildStatus(OTHER_STATUS_ID, 1));
        when(projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(statuses);

        assertThatThrownBy(() -> projectWorkflowStatusService.reorderProjectWorkflowStatuses(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED, List.of(STATUS_ID, OTHER_STATUS_ID, STATUS_ID)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.workflow-status.reorder-list-mismatch");

        verify(projectWorkflowStatusRepository, never()).saveAll(anyList());
    }

    @Test
    void should_refuse_reorder_when_submitted_list_has_status_of_another_group() {
        List<ProjectWorkflowStatus> statuses = List.of(buildStatus(STATUS_ID, 0), buildStatus(OTHER_STATUS_ID, 1));
        when(projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(statuses);

        assertThatThrownBy(() -> projectWorkflowStatusService.reorderProjectWorkflowStatuses(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED, List.of(STATUS_ID, THIRD_STATUS_ID)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.workflow-status.reorder-list-mismatch");

        verify(projectWorkflowStatusRepository, never()).saveAll(anyList());
    }

    @Test
    void should_save_new_status_name_and_return_changed_status() {
        ProjectWorkflowStatus projectWorkflowStatus = buildStatus(STATUS_ID, 0);
        ProjectWorkflowStatusDto projectWorkflowStatusDto = new ProjectWorkflowStatusDto();
        when(projectWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(projectWorkflowStatus);
        when(projectWorkflowStatusConverter.map(projectWorkflowStatus)).thenReturn(projectWorkflowStatusDto);

        ProjectWorkflowStatusDto result = projectWorkflowStatusService.changeProjectWorkflowStatusName(STATUS_ID, "In Review");

        assertThat(result).isSameAs(projectWorkflowStatusDto);
        assertThat(projectWorkflowStatus.getName()).isEqualTo("In Review");
        verify(projectWorkflowStatusRepository).save(projectWorkflowStatus);
        verify(projectWorkflowStatusRepository, never()).saveAndFlush(any(ProjectWorkflowStatus.class));
    }

    @Test
    void should_save_new_icon_and_icon_color_and_return_changed_status() {
        ProjectWorkflowStatus projectWorkflowStatus = buildStatus(STATUS_ID, 0);
        ProjectWorkflowStatusDto projectWorkflowStatusDto = new ProjectWorkflowStatusDto();
        when(projectWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(projectWorkflowStatus);
        when(projectWorkflowStatusConverter.map(projectWorkflowStatus)).thenReturn(projectWorkflowStatusDto);

        ProjectWorkflowStatusDto result = projectWorkflowStatusService.changeProjectWorkflowStatusIconAndIconColor(STATUS_ID, AppIconEnumType.ROCKET, ICON_COLOR);

        assertThat(result).isSameAs(projectWorkflowStatusDto);
        assertThat(projectWorkflowStatus.getIcon()).isEqualTo(AppIconEnumType.ROCKET);
        assertThat(projectWorkflowStatus.getIconColor()).isEqualTo(ICON_COLOR);
        verify(projectWorkflowStatusRepository).save(projectWorkflowStatus);
    }

    @Test
    void should_clear_icon_and_icon_color_when_both_are_null() {
        ProjectWorkflowStatus projectWorkflowStatus = buildStatus(STATUS_ID, 0);
        projectWorkflowStatus.setIcon(AppIconEnumType.ROCKET);
        projectWorkflowStatus.setIconColor(ICON_COLOR);
        when(projectWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(projectWorkflowStatus);

        projectWorkflowStatusService.changeProjectWorkflowStatusIconAndIconColor(STATUS_ID, null, null);

        assertThat(projectWorkflowStatus.getIcon()).isNull();
        assertThat(projectWorkflowStatus.getIconColor()).isNull();
        verify(projectWorkflowStatusRepository).save(projectWorkflowStatus);
    }

    @Test
    void should_save_empty_icon_color_as_null() {
        ProjectWorkflowStatus projectWorkflowStatus = buildStatus(STATUS_ID, 0);
        projectWorkflowStatus.setIconColor(ICON_COLOR);
        when(projectWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(projectWorkflowStatus);

        projectWorkflowStatusService.changeProjectWorkflowStatusIconAndIconColor(STATUS_ID, AppIconEnumType.ROCKET, "");

        assertThat(projectWorkflowStatus.getIconColor()).isNull();
        verify(projectWorkflowStatusRepository).save(projectWorkflowStatus);
    }

    private InitializeProjectWorkflowStatusVo buildInitializeVo() {
        return new InitializeProjectWorkflowStatusVo(PROJECT_ID, WORKSPACE_ID, ProjectWorkflowStateGroup.STARTED, "In Progress");
    }

    private ProjectWorkflowStatus buildStatus(String projectWorkflowStatusId, int order) {
        ProjectWorkflowStatus projectWorkflowStatus = new ProjectWorkflowStatus();
        projectWorkflowStatus.setProjectWorkflowStatusId(projectWorkflowStatusId);
        projectWorkflowStatus.setProjectId(PROJECT_ID);
        projectWorkflowStatus.setWorkspaceId(WORKSPACE_ID);
        projectWorkflowStatus.setWorkflowStateGroup(ProjectWorkflowStateGroup.STARTED);
        projectWorkflowStatus.setName("Status " + projectWorkflowStatusId);
        projectWorkflowStatus.setOrder(order);
        return projectWorkflowStatus;
    }
}
