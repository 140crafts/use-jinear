package co.jinear.core.service.workspace.activity;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import co.jinear.core.repository.WorkspaceActivityFilterRepository;
import co.jinear.core.service.session.SessionClientNameService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceActivityFilterServiceTest extends BaseTest {

    @Mock
    private WorkspaceActivityFilterRepository workspaceActivityFilterRepository;
    @Mock
    private WorkspaceActivityDetailRetrieveService workspaceActivityDetailRetrieveService;
    @Mock
    private SessionClientNameService sessionClientNameService;

    private WorkspaceActivityFilterService workspaceActivityFilterService;

    @BeforeEach
    void setUp() {
        workspaceActivityFilterService = new WorkspaceActivityFilterService(workspaceActivityFilterRepository, workspaceActivityDetailRetrieveService, sessionClientNameService);
    }

    @Test
    void should_map_each_filtered_activity_with_details_and_keep_paging() {
        WorkspaceActivityFilterVo workspaceActivityFilterVo = new WorkspaceActivityFilterVo();
        WorkspaceActivity firstActivity = new WorkspaceActivity();
        firstActivity.setPerformedBySessionId("session-1");
        WorkspaceActivity secondActivity = new WorkspaceActivity();
        WorkspaceActivityDto firstActivityDto = new WorkspaceActivityDto();
        WorkspaceActivityDto secondActivityDto = new WorkspaceActivityDto();
        Page<WorkspaceActivity> activityPage = new PageImpl<>(List.of(firstActivity, secondActivity), PageRequest.of(1, 2), 5);
        when(workspaceActivityFilterRepository.filterBy(workspaceActivityFilterVo)).thenReturn(activityPage);
        when(sessionClientNameService.retrieveClientNamesOfConnectionSessions(Arrays.asList("session-1", null))).thenReturn(Map.of("session-1", "Claude"));
        when(workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(firstActivity)).thenReturn(firstActivityDto);
        when(workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(secondActivity)).thenReturn(secondActivityDto);

        Page<WorkspaceActivityDto> result = workspaceActivityFilterService.filterActivities(workspaceActivityFilterVo);

        assertThat(result.getContent()).containsExactly(firstActivityDto, secondActivityDto);
        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getNumber()).isEqualTo(1);
        assertThat(result.getContent()).extracting(WorkspaceActivityDto::getViaClientName).containsExactly("Claude", null);
    }
}
