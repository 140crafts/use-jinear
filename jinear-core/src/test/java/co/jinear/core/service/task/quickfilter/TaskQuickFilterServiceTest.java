package co.jinear.core.service.task.quickfilter;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterInitializeVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskQuickFilterServiceTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";
    private static final String QUICK_FILTER_ID = "quick-filter-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private TaskQuickFilterOperationService taskQuickFilterOperationService;
    @Mock
    private TaskQuickFilterLockService taskQuickFilterLockService;

    private InOrder inOrder;
    private TaskQuickFilterService taskQuickFilterService;

    @BeforeEach
    void setUp() {
        taskQuickFilterService = new TaskQuickFilterService(taskQuickFilterOperationService, taskQuickFilterLockService);
        inOrder = Mockito.inOrder(taskQuickFilterLockService, taskQuickFilterOperationService);
    }

    @AfterEach
    void verifyProjectIsUnlockedLast() {
        inOrder.verify(taskQuickFilterLockService).unlockQuickFiltersOfProject(PROJECT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_initialize_inside_project_lock() {
        TaskQuickFilterInitializeVo vo = new TaskQuickFilterInitializeVo();
        vo.setProjectId(PROJECT_ID);
        TaskQuickFilterDto created = new TaskQuickFilterDto();
        when(taskQuickFilterOperationService.initialize(vo)).thenReturn(created);

        assertThat(taskQuickFilterService.initialize(vo)).isSameAs(created);

        inOrder.verify(taskQuickFilterLockService).lockQuickFiltersOfProject(PROJECT_ID);
        inOrder.verify(taskQuickFilterOperationService).initialize(vo);
    }

    @Test
    void should_update_name_inside_project_lock() {
        TaskQuickFilterDto updated = new TaskQuickFilterDto();
        when(taskQuickFilterOperationService.updateName(QUICK_FILTER_ID, "Urgent")).thenReturn(updated);

        assertThat(taskQuickFilterService.updateName(PROJECT_ID, QUICK_FILTER_ID, "Urgent")).isSameAs(updated);

        inOrder.verify(taskQuickFilterLockService).lockQuickFiltersOfProject(PROJECT_ID);
        inOrder.verify(taskQuickFilterOperationService).updateName(QUICK_FILTER_ID, "Urgent");
    }

    @Test
    void should_replace_criteria_inside_project_lock() {
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        TaskQuickFilterDto updated = new TaskQuickFilterDto();
        when(taskQuickFilterOperationService.replaceCriteria(QUICK_FILTER_ID, criteria, ACCOUNT_ID)).thenReturn(updated);

        assertThat(taskQuickFilterService.replaceCriteria(PROJECT_ID, QUICK_FILTER_ID, criteria, ACCOUNT_ID)).isSameAs(updated);

        inOrder.verify(taskQuickFilterLockService).lockQuickFiltersOfProject(PROJECT_ID);
        inOrder.verify(taskQuickFilterOperationService).replaceCriteria(QUICK_FILTER_ID, criteria, ACCOUNT_ID);
    }

    @Test
    void should_update_is_hidden_inside_project_lock() {
        TaskQuickFilterDto updated = new TaskQuickFilterDto();
        when(taskQuickFilterOperationService.updateIsHidden(QUICK_FILTER_ID, true)).thenReturn(updated);

        assertThat(taskQuickFilterService.updateIsHidden(PROJECT_ID, QUICK_FILTER_ID, true)).isSameAs(updated);

        inOrder.verify(taskQuickFilterLockService).lockQuickFiltersOfProject(PROJECT_ID);
        inOrder.verify(taskQuickFilterOperationService).updateIsHidden(QUICK_FILTER_ID, true);
    }

    @Test
    void should_change_order_inside_project_lock() {
        taskQuickFilterService.changeOrder(PROJECT_ID, QUICK_FILTER_ID, 2);

        inOrder.verify(taskQuickFilterLockService).lockQuickFiltersOfProject(PROJECT_ID);
        inOrder.verify(taskQuickFilterOperationService).changeOrder(PROJECT_ID, QUICK_FILTER_ID, 2);
    }

    @Test
    void should_unlock_project_when_remove_fails() {
        doThrow(new BusinessException()).when(taskQuickFilterOperationService).removeAndCloseGapInOrder(PROJECT_ID, QUICK_FILTER_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskQuickFilterService.removeAndCloseGapInOrder(PROJECT_ID, QUICK_FILTER_ID, ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);

        verify(taskQuickFilterOperationService).removeAndCloseGapInOrder(PROJECT_ID, QUICK_FILTER_ID, ACCOUNT_ID);
    }
}
