package co.jinear.core.service.workspace.activity;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.workspace.WorkspaceActivityChangedDomainsDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityDomain;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivitySearchVo;
import co.jinear.core.repository.WorkspaceActivitySearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceActivitySearchServiceTest extends BaseTest {

    private static final long CURSOR_IN_MILLIS = 1767261600000L;
    private static final long TEN_SECONDS_IN_MILLIS = 10000L;

    @Mock
    private WorkspaceActivitySearchRepository workspaceActivitySearchRepository;

    private WorkspaceActivitySearchService workspaceActivitySearchService;

    @BeforeEach
    void setUp() {
        workspaceActivitySearchService = new WorkspaceActivitySearchService(workspaceActivitySearchRepository);
    }

    @Test
    void should_return_each_domain_of_changed_types_one_time_in_enum_order() {
        WorkspaceActivitySearchVo workspaceActivitySearchVo = new WorkspaceActivitySearchVo();
        List<WorkspaceActivityType> changedTypes = List.of(
                WorkspaceActivityType.TOPIC_INITIALIZED,
                WorkspaceActivityType.EDIT_TASK_TITLE,
                WorkspaceActivityType.TASK_NEW_COMMENT,
                WorkspaceActivityType.TOPIC_DELETED,
                WorkspaceActivityType.WORKSPACE_MEMBER_JOINED);
        when(workspaceActivitySearchRepository.searchDistinctTypes(workspaceActivitySearchVo)).thenReturn(changedTypes);

        WorkspaceActivityChangedDomainsDto result = workspaceActivitySearchService.retrieveChangedDomainsAfterCursor(workspaceActivitySearchVo, String.valueOf(CURSOR_IN_MILLIS));

        assertThat(result.getChangedDomains()).containsExactly(WorkspaceActivityDomain.MEMBER, WorkspaceActivityDomain.TASK, WorkspaceActivityDomain.TOPIC);
    }

    @Test
    void should_search_activities_created_after_ten_seconds_before_cursor() {
        WorkspaceActivitySearchVo workspaceActivitySearchVo = new WorkspaceActivitySearchVo();
        when(workspaceActivitySearchRepository.searchDistinctTypes(workspaceActivitySearchVo)).thenReturn(List.of());

        workspaceActivitySearchService.retrieveChangedDomainsAfterCursor(workspaceActivitySearchVo, String.valueOf(CURSOR_IN_MILLIS));

        Date tenSecondsBeforeCursor = new Date(CURSOR_IN_MILLIS - TEN_SECONDS_IN_MILLIS);
        assertThat(workspaceActivitySearchVo.getCreatedDateAfter()).isEqualTo(tenSecondsBeforeCursor);
    }

    @Test
    void should_return_cursor_of_current_time() {
        WorkspaceActivitySearchVo workspaceActivitySearchVo = new WorkspaceActivitySearchVo();
        when(workspaceActivitySearchRepository.searchDistinctTypes(workspaceActivitySearchVo)).thenReturn(List.of());
        long millisBeforeCall = System.currentTimeMillis();

        WorkspaceActivityChangedDomainsDto result = workspaceActivitySearchService.retrieveChangedDomainsAfterCursor(workspaceActivitySearchVo, String.valueOf(CURSOR_IN_MILLIS));

        long millisAfterCall = System.currentTimeMillis();
        long cursorInMillis = Long.parseLong(result.getCursor());
        assertThat(cursorInMillis).isBetween(millisBeforeCall, millisAfterCall);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"not-a-number", "-5", "99999999999999999999999999"})
    void should_return_cursor_of_current_time_and_no_domain_without_search_when_cursor_is_missing_or_not_readable(String cursor) {
        WorkspaceActivitySearchVo workspaceActivitySearchVo = new WorkspaceActivitySearchVo();
        long millisBeforeCall = System.currentTimeMillis();

        WorkspaceActivityChangedDomainsDto result = workspaceActivitySearchService.retrieveChangedDomainsAfterCursor(workspaceActivitySearchVo, cursor);

        long cursorInMillis = Long.parseLong(result.getCursor());
        assertThat(cursorInMillis).isGreaterThanOrEqualTo(millisBeforeCall);
        assertThat(result.getChangedDomains()).isEmpty();
        verifyNoInteractions(workspaceActivitySearchRepository);
    }
}
