package co.jinear.core.service.project.workflow;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectWorkflowStatusConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.workflow.GroupedProjectWorkflowStatusListDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.repository.ProjectWorkflowStatusRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class ProjectWorkflowStatusRetrieveServiceTest extends BaseTest {

    private static final String STATUS_ID = "status-1";
    private static final String PROJECT_ID = "project-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private ProjectWorkflowStatusRepository projectWorkflowStatusRepository;
    @Mock
    private ProjectWorkflowStatusConverter projectWorkflowStatusConverter;

    private ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;

    @BeforeEach
    void setUp() {
        projectWorkflowStatusRetrieveService = new ProjectWorkflowStatusRetrieveService(projectWorkflowStatusRepository, projectWorkflowStatusConverter);
    }

    @Test
    void should_retrieve_status_entity() {
        ProjectWorkflowStatus projectWorkflowStatus = new ProjectWorkflowStatus();
        when(projectWorkflowStatusRepository.findByProjectWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.of(projectWorkflowStatus));

        ProjectWorkflowStatus result = projectWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID);

        assertThat(result).isSameAs(projectWorkflowStatus);
    }

    @Test
    void should_throw_exception_when_status_entity_is_not_found() {
        when(projectWorkflowStatusRepository.findByProjectWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_status() {
        ProjectWorkflowStatus projectWorkflowStatus = new ProjectWorkflowStatus();
        ProjectWorkflowStatusDto projectWorkflowStatusDto = new ProjectWorkflowStatusDto();
        when(projectWorkflowStatusRepository.findByProjectWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.of(projectWorkflowStatus));
        when(projectWorkflowStatusConverter.map(projectWorkflowStatus)).thenReturn(projectWorkflowStatusDto);

        ProjectWorkflowStatusDto result = projectWorkflowStatusRetrieveService.retrieve(STATUS_ID);

        assertThat(result).isSameAs(projectWorkflowStatusDto);
    }

    @Test
    void should_throw_exception_when_status_is_not_found() {
        when(projectWorkflowStatusRepository.findByProjectWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectWorkflowStatusRetrieveService.retrieve(STATUS_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_optional_when_status_is_not_found() {
        when(projectWorkflowStatusRepository.findByProjectWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.empty());

        Optional<ProjectWorkflowStatusDto> result = projectWorkflowStatusRetrieveService.retrieveOptional(STATUS_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_list_all_statuses_of_project_in_order() {
        ProjectWorkflowStatus firstStatus = new ProjectWorkflowStatus();
        ProjectWorkflowStatus secondStatus = new ProjectWorkflowStatus();
        ProjectWorkflowStatusDto firstStatusDto = new ProjectWorkflowStatusDto();
        ProjectWorkflowStatusDto secondStatusDto = new ProjectWorkflowStatusDto();
        when(projectWorkflowStatusRepository.findAllByProjectIdAndPassiveIdIsNullOrderByOrderAsc(PROJECT_ID)).thenReturn(List.of(firstStatus, secondStatus));
        when(projectWorkflowStatusConverter.map(firstStatus)).thenReturn(firstStatusDto);
        when(projectWorkflowStatusConverter.map(secondStatus)).thenReturn(secondStatusDto);

        List<ProjectWorkflowStatusDto> result = projectWorkflowStatusRetrieveService.retrieveAll(PROJECT_ID);

        assertThat(result).containsExactly(firstStatusDto, secondStatusDto);
    }

    @Test
    void should_group_statuses_by_state_group_and_keep_order_in_group() {
        ProjectWorkflowStatus backlogStatus = new ProjectWorkflowStatus();
        ProjectWorkflowStatus firstStartedStatus = new ProjectWorkflowStatus();
        ProjectWorkflowStatus secondStartedStatus = new ProjectWorkflowStatus();
        ProjectWorkflowStatusDto backlogStatusDto = buildStatusDto(ProjectWorkflowStateGroup.BACKLOG);
        ProjectWorkflowStatusDto firstStartedStatusDto = buildStatusDto(ProjectWorkflowStateGroup.STARTED);
        ProjectWorkflowStatusDto secondStartedStatusDto = buildStatusDto(ProjectWorkflowStateGroup.STARTED);
        when(projectWorkflowStatusRepository.findAllByProjectIdAndPassiveIdIsNullOrderByOrderAsc(PROJECT_ID)).thenReturn(List.of(firstStartedStatus, backlogStatus, secondStartedStatus));
        when(projectWorkflowStatusConverter.map(firstStartedStatus)).thenReturn(firstStartedStatusDto);
        when(projectWorkflowStatusConverter.map(backlogStatus)).thenReturn(backlogStatusDto);
        when(projectWorkflowStatusConverter.map(secondStartedStatus)).thenReturn(secondStartedStatusDto);

        GroupedProjectWorkflowStatusListDto result = projectWorkflowStatusRetrieveService.retrieveAllGrouped(PROJECT_ID);

        Map<ProjectWorkflowStateGroup, List<ProjectWorkflowStatusDto>> groupedStatuses = result.getGroupedProjectWorkflowStatuses();
        assertThat(groupedStatuses).containsOnlyKeys(ProjectWorkflowStateGroup.BACKLOG, ProjectWorkflowStateGroup.STARTED);
        assertThat(groupedStatuses.get(ProjectWorkflowStateGroup.BACKLOG)).containsExactly(backlogStatusDto);
        assertThat(groupedStatuses.get(ProjectWorkflowStateGroup.STARTED)).containsExactly(firstStartedStatusDto, secondStartedStatusDto);
    }

    @Test
    void should_give_empty_groups_when_project_has_no_status() {
        when(projectWorkflowStatusRepository.findAllByProjectIdAndPassiveIdIsNullOrderByOrderAsc(PROJECT_ID)).thenReturn(List.of());

        GroupedProjectWorkflowStatusListDto result = projectWorkflowStatusRetrieveService.retrieveAllGrouped(PROJECT_ID);

        assertThat(result.getGroupedProjectWorkflowStatuses()).isEmpty();
    }

    @Test
    void should_list_statuses_from_same_state_group() {
        List<ProjectWorkflowStatus> statuses = List.of(new ProjectWorkflowStatus());
        when(projectWorkflowStatusRepository.findAllByWorkspaceIdAndProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.COMPLETED)).thenReturn(statuses);

        List<ProjectWorkflowStatus> result = projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.COMPLETED);

        assertThat(result).isSameAs(statuses);
    }

    @Test
    void should_throw_exception_when_state_group_has_no_status() {
        when(projectWorkflowStatusRepository.findFirstByProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(PROJECT_ID, ProjectWorkflowStateGroup.BACKLOG)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectWorkflowStatusRetrieveService.retrieveFirstFromGroup(PROJECT_ID, ProjectWorkflowStateGroup.BACKLOG))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_give_next_order_after_highest_order_in_group() {
        ProjectWorkflowStatus lastStatus = new ProjectWorkflowStatus();
        lastStatus.setOrder(4);
        when(projectWorkflowStatusRepository.findFirstByProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(Optional.of(lastStatus));

        int nextOrder = projectWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(PROJECT_ID, ProjectWorkflowStateGroup.STARTED);

        assertThat(nextOrder).isEqualTo(5);
    }

    @Test
    void should_give_order_zero_for_empty_group() {
        when(projectWorkflowStatusRepository.findFirstByProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(PROJECT_ID, ProjectWorkflowStateGroup.STARTED)).thenReturn(Optional.empty());

        int nextOrder = projectWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(PROJECT_ID, ProjectWorkflowStateGroup.STARTED);

        assertThat(nextOrder).isZero();
    }

    @Test
    void should_count_statuses_in_state_group() {
        when(projectWorkflowStatusRepository.countAllByWorkspaceIdAndProjectIdAndWorkflowStateGroupAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.CANCELLED)).thenReturn(3L);

        long count = projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.CANCELLED);

        assertThat(count).isEqualTo(3L);
    }

    private ProjectWorkflowStatusDto buildStatusDto(ProjectWorkflowStateGroup workflowStateGroup) {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = new ProjectWorkflowStatusDto();
        projectWorkflowStatusDto.setWorkflowStateGroup(workflowStateGroup);
        return projectWorkflowStatusDto;
    }
}
