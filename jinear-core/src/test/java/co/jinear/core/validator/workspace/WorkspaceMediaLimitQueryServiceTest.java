package co.jinear.core.validator.workspace;

import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceMediaUsageDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.repository.TaskMediaRepository;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class WorkspaceMediaLimitQueryServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final long ONE_MEGABYTE = 1024L * 1024L;
    private static final Long BASIC_LIMIT = 10L;
    private static final Long PRO_LIMIT = 200L;

    @Mock
    private GenericJinearProperties genericJinearProperties;
    @Mock
    private TaskMediaRepository taskMediaRepository;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;

    private WorkspaceMediaLimitQueryService workspaceMediaLimitQueryService;

    @BeforeEach
    void setUp() {
        workspaceMediaLimitQueryService = new WorkspaceMediaLimitQueryService(genericJinearProperties, taskMediaRepository, workspaceRetrieveService);
    }

    @Test
    void should_retrieve_basic_usage_in_megabytes_with_pro_as_next_tier() {
        stubWorkspaceWithTier(WorkspaceTier.BASIC);
        when(genericJinearProperties.getStorageLimitBasic()).thenReturn(BASIC_LIMIT);
        when(genericJinearProperties.getStorageLimitPro()).thenReturn(PRO_LIMIT);
        when(taskMediaRepository.sumAllMediaSizeForWorkspace(WORKSPACE_ID)).thenReturn(3 * ONE_MEGABYTE + 512);

        WorkspaceMediaUsageDto workspaceMediaUsageDto = workspaceMediaLimitQueryService.retrieveWorkspaceMediaUsage(WORKSPACE_ID);

        assertThat(workspaceMediaUsageDto.getStorageLimit()).isEqualTo(BASIC_LIMIT);
        assertThat(workspaceMediaUsageDto.getCurrentTotal()).isEqualTo(3L);
        assertThat(workspaceMediaUsageDto.getNextTier()).isEqualTo(WorkspaceTier.PRO);
        assertThat(workspaceMediaUsageDto.getNextTierStorageLimit()).isEqualTo(PRO_LIMIT);
    }

    @Test
    void should_retrieve_pro_usage_without_next_tier() {
        stubWorkspaceWithTier(WorkspaceTier.PRO);
        when(genericJinearProperties.getStorageLimitPro()).thenReturn(PRO_LIMIT);
        when(taskMediaRepository.sumAllMediaSizeForWorkspace(WORKSPACE_ID)).thenReturn(0L);

        WorkspaceMediaUsageDto workspaceMediaUsageDto = workspaceMediaLimitQueryService.retrieveWorkspaceMediaUsage(WORKSPACE_ID);

        assertThat(workspaceMediaUsageDto.getStorageLimit()).isEqualTo(PRO_LIMIT);
        assertThat(workspaceMediaUsageDto.getCurrentTotal()).isZero();
        assertThat(workspaceMediaUsageDto.getNextTier()).isNull();
        assertThat(workspaceMediaUsageDto.getNextTierStorageLimit()).isNull();
    }

    @Test
    void should_pass_when_next_total_is_exactly_at_storage_limit() {
        when(genericJinearProperties.getStorageLimitBasic()).thenReturn(BASIC_LIMIT);
        when(taskMediaRepository.sumAllMediaSizeForWorkspace(WORKSPACE_ID)).thenReturn(9 * ONE_MEGABYTE);

        workspaceMediaLimitQueryService.validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, ONE_MEGABYTE, WorkspaceTier.BASIC);
    }

    @Test
    void should_throw_exception_when_next_total_is_over_storage_limit() {
        when(genericJinearProperties.getStorageLimitBasic()).thenReturn(BASIC_LIMIT);
        when(taskMediaRepository.sumAllMediaSizeForWorkspace(WORKSPACE_ID)).thenReturn(10 * ONE_MEGABYTE);

        assertThatThrownBy(() -> workspaceMediaLimitQueryService.validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, ONE_MEGABYTE, WorkspaceTier.BASIC))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.max-file-size-reached");
    }

    @Test
    void should_count_missing_total_as_zero() {
        when(genericJinearProperties.getStorageLimitBasic()).thenReturn(BASIC_LIMIT);
        when(taskMediaRepository.sumAllMediaSizeForWorkspace(WORKSPACE_ID)).thenReturn(null);

        workspaceMediaLimitQueryService.validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, 10 * ONE_MEGABYTE, WorkspaceTier.BASIC);
    }

    @Test
    void should_use_pro_limit_for_pro_workspace() {
        stubWorkspaceWithTier(WorkspaceTier.PRO);
        when(genericJinearProperties.getStorageLimitPro()).thenReturn(PRO_LIMIT);
        when(taskMediaRepository.sumAllMediaSizeForWorkspace(WORKSPACE_ID)).thenReturn(100 * ONE_MEGABYTE);

        workspaceMediaLimitQueryService.validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, 100 * ONE_MEGABYTE);
    }

    @Test
    void should_use_tier_of_workspace_when_tier_is_not_given() {
        stubWorkspaceWithTier(WorkspaceTier.BASIC);
        when(genericJinearProperties.getStorageLimitBasic()).thenReturn(BASIC_LIMIT);
        when(taskMediaRepository.sumAllMediaSizeForWorkspace(WORKSPACE_ID)).thenReturn(10 * ONE_MEGABYTE);

        assertThatThrownBy(() -> workspaceMediaLimitQueryService.validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, ONE_MEGABYTE))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.max-file-size-reached");
    }

    private void stubWorkspaceWithTier(WorkspaceTier workspaceTier) {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        workspaceDto.setTier(workspaceTier);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
    }
}
