package co.jinear.core.service.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceDtoConverter;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.repository.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceListingServiceTest extends BaseTest {

    @Mock
    private WorkspaceRepository workspaceRepository;
    @Mock
    private WorkspaceDtoConverter workspaceDtoConverter;

    private WorkspaceListingService workspaceListingService;

    @BeforeEach
    void setUp() {
        workspaceListingService = new WorkspaceListingService(workspaceRepository, workspaceDtoConverter);
    }

    @Test
    void should_list_active_workspaces_newest_first_in_pages_of_fifty() {
        Workspace workspace = new Workspace();
        WorkspaceDto workspaceDto = new WorkspaceDto();
        PageRequest pageRequest = PageRequest.of(3, 50);
        Page<Workspace> workspacePage = new PageImpl<>(List.of(workspace), pageRequest, 151);
        when(workspaceRepository.findAllByPassiveIdIsNullOrderByCreatedDateDesc(pageRequest)).thenReturn(workspacePage);
        when(workspaceDtoConverter.map(workspace)).thenReturn(workspaceDto);

        Page<WorkspaceDto> workspaceDtoPage = workspaceListingService.retrieveAllWorkspaces(3);

        assertThat(workspaceDtoPage.getContent()).containsExactly(workspaceDto);
        assertThat(workspaceDtoPage.getTotalElements()).isEqualTo(151);
    }
}
