package co.jinear.core.service.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.repository.WorkspaceRepository;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceRetrieveServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String USERNAME = "jinear-it";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private WorkspaceRepository workspaceRepository;
    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;
    @Mock
    private WorkspaceDtoConverter workspaceDtoConverter;

    private WorkspaceRetrieveService workspaceRetrieveService;

    @BeforeEach
    void setUp() {
        workspaceRetrieveService = new WorkspaceRetrieveService(workspaceRepository, workspaceMemberListingService, workspaceDtoConverter);
    }

    @Test
    void should_retrieve_active_workspace_entity_by_id() {
        Workspace workspace = new Workspace();
        when(workspaceRepository.findByWorkspaceIdAndPassiveIdIsNull(WORKSPACE_ID)).thenReturn(Optional.of(workspace));

        Workspace result = workspaceRetrieveService.retrieveWorkspaceEntityWithId(WORKSPACE_ID);

        assertThat(result).isSameAs(workspace);
    }

    @Test
    void should_throw_exception_when_workspace_entity_is_not_found() {
        when(workspaceRepository.findByWorkspaceIdAndPassiveIdIsNull(WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceRetrieveService.retrieveWorkspaceEntityWithId(WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_workspace_by_id() {
        Workspace workspace = new Workspace();
        WorkspaceDto workspaceDto = new WorkspaceDto();
        when(workspaceRepository.findByWorkspaceIdAndPassiveIdIsNull(WORKSPACE_ID)).thenReturn(Optional.of(workspace));
        when(workspaceDtoConverter.map(workspace)).thenReturn(workspaceDto);

        WorkspaceDto result = workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID);

        assertThat(result).isSameAs(workspaceDto);
    }

    @Test
    void should_throw_exception_when_workspace_is_not_found_by_id() {
        when(workspaceRepository.findByWorkspaceIdAndPassiveIdIsNull(WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceDtoConverter);
    }

    @Test
    void should_retrieve_active_workspace_by_active_username() {
        Workspace workspace = new Workspace();
        WorkspaceDto workspaceDto = new WorkspaceDto();
        when(workspaceRepository.findByUsername_UsernameAndUsername_PassiveIdIsNullAndPassiveIdIsNull(USERNAME)).thenReturn(Optional.of(workspace));
        when(workspaceDtoConverter.map(workspace)).thenReturn(workspaceDto);

        WorkspaceDto result = workspaceRetrieveService.retrieveWorkspaceWithUsername(USERNAME);

        assertThat(result).isSameAs(workspaceDto);
    }

    @Test
    void should_throw_exception_when_workspace_is_not_found_by_username() {
        when(workspaceRepository.findByUsername_UsernameAndUsername_PassiveIdIsNullAndPassiveIdIsNull(USERNAME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceRetrieveService.retrieveWorkspaceWithUsername(USERNAME))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_workspace_memberships_of_account() {
        DetailedWorkspaceMemberDto detailedWorkspaceMemberDto = new DetailedWorkspaceMemberDto();
        List<DetailedWorkspaceMemberDto> memberships = List.of(detailedWorkspaceMemberDto);
        when(workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(ACCOUNT_ID)).thenReturn(memberships);

        List<DetailedWorkspaceMemberDto> result = workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID);

        assertThat(result).containsExactly(detailedWorkspaceMemberDto);
    }

    @ParameterizedTest
    @CsvSource({"0,ZERO", "1,ONE", "5,TWO_TO_FIVE", "6,SIX_TO_TWENTY_FIVE", "501,OVER_FIVE_HUNDRED"})
    void should_approximate_active_workspace_count_to_size_bucket(long activeWorkspaceCount, SizeBucket expectedSizeBucket) {
        when(workspaceRepository.countAllByPassiveIdIsNull()).thenReturn(activeWorkspaceCount);

        SizeBucket sizeBucket = workspaceRetrieveService.approximateActiveWorkspaces();

        assertThat(sizeBucket).isEqualTo(expectedSizeBucket);
    }
}
