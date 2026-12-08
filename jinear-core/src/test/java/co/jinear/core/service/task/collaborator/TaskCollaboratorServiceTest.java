package co.jinear.core.service.task.collaborator;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.task.TaskCollaborator;
import co.jinear.core.repository.task.TaskCollaboratorRepository;
import co.jinear.core.service.passive.PassiveService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskCollaboratorServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String FIRST_COLLABORATOR_ID = "account-1";
    private static final String SECOND_COLLABORATOR_ID = "account-2";

    @Mock
    private TaskCollaboratorRepository taskCollaboratorRepository;
    @Mock
    private PassiveService passiveService;
    @Mock
    private EntityManager entityManager;
    @Captor
    private ArgumentCaptor<List<TaskCollaborator>> collaboratorsCaptor;

    private TaskCollaboratorService taskCollaboratorService;

    @BeforeEach
    void setUp() {
        taskCollaboratorService = new TaskCollaboratorService(
                taskCollaboratorRepository,
                passiveService,
                entityManager
        );
    }

    @Test
    void should_passivize_old_collaborators_then_save_new_ones_and_clear_persistence_context() {
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        taskCollaboratorService.upsertTaskCollaborators(TASK_ID, List.of(FIRST_COLLABORATOR_ID, SECOND_COLLABORATOR_ID));

        InOrder inOrder = inOrder(passiveService, taskCollaboratorRepository, entityManager);
        inOrder.verify(passiveService).createUserActionPassive();
        inOrder.verify(taskCollaboratorRepository).updateAllPassive(TASK_ID, PASSIVE_ID);
        inOrder.verify(taskCollaboratorRepository).saveAllAndFlush(collaboratorsCaptor.capture());
        inOrder.verify(entityManager).flush();
        inOrder.verify(entityManager).clear();
        inOrder.verifyNoMoreInteractions();
        assertThat(collaboratorsCaptor.getValue())
                .extracting(TaskCollaborator::getTaskId, TaskCollaborator::getAccountId)
                .containsExactly(
                        tuple(TASK_ID, FIRST_COLLABORATOR_ID),
                        tuple(TASK_ID, SECOND_COLLABORATOR_ID));
    }

    @Test
    void should_only_passivize_old_collaborators_when_new_list_is_empty() {
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        taskCollaboratorService.upsertTaskCollaborators(TASK_ID, List.of());

        verify(taskCollaboratorRepository).updateAllPassive(TASK_ID, PASSIVE_ID);
        verify(taskCollaboratorRepository, never()).saveAllAndFlush(any());
        verify(entityManager).flush();
        verify(entityManager).clear();
    }

    @Test
    void should_only_passivize_old_collaborators_when_new_list_is_missing() {
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        taskCollaboratorService.upsertTaskCollaborators(TASK_ID, null);

        verify(taskCollaboratorRepository).updateAllPassive(TASK_ID, PASSIVE_ID);
        verify(taskCollaboratorRepository, never()).saveAllAndFlush(any());
    }
}
