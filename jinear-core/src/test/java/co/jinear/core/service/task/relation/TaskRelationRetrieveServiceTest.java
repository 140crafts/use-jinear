package co.jinear.core.service.task.relation;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskRelationConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.repository.TaskRelationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class TaskRelationRetrieveServiceTest extends BaseTest {

    private static final String RELATION_ID = "relation-1";
    private static final String TASK_ID = "task-1";
    private static final String RELATED_TASK_ID = "task-2";

    @Mock
    private TaskRelationRepository taskRelationRepository;
    @Mock
    private TaskRelationConverter taskRelationConverter;

    private TaskRelationRetrieveService taskRelationRetrieveService;

    @BeforeEach
    void setUp() {
        taskRelationRetrieveService = new TaskRelationRetrieveService(
                taskRelationRepository,
                taskRelationConverter
        );
    }

    @Test
    void should_retrieve_active_relation() {
        TaskRelation taskRelation = new TaskRelation();
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        when(taskRelationRepository.findByTaskRelationIdAndPassiveIdIsNull(RELATION_ID)).thenReturn(Optional.of(taskRelation));
        when(taskRelationConverter.map(taskRelation)).thenReturn(taskRelationDto);

        TaskRelationDto result = taskRelationRetrieveService.retrieveTaskRelation(RELATION_ID);

        assertThat(result).isSameAs(taskRelationDto);
    }

    @Test
    void should_throw_exception_when_active_relation_does_not_exist() {
        when(taskRelationRepository.findByTaskRelationIdAndPassiveIdIsNull(RELATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRelationRetrieveService.retrieveTaskRelation(RELATION_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_relation_including_passive_one() {
        TaskRelation taskRelation = new TaskRelation();
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        when(taskRelationRepository.findByTaskRelationId(RELATION_ID)).thenReturn(Optional.of(taskRelation));
        when(taskRelationConverter.map(taskRelation)).thenReturn(taskRelationDto);

        TaskRelationDto result = taskRelationRetrieveService.retrieveTaskRelationInclPassive(RELATION_ID);

        assertThat(result).isSameAs(taskRelationDto);
    }

    @Test
    void should_throw_exception_when_relation_including_passive_does_not_exist() {
        when(taskRelationRepository.findByTaskRelationId(RELATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRelationRetrieveService.retrieveTaskRelationInclPassive(RELATION_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_relation_entity() {
        TaskRelation taskRelation = new TaskRelation();
        when(taskRelationRepository.findByTaskRelationIdAndPassiveIdIsNull(RELATION_ID)).thenReturn(Optional.of(taskRelation));

        TaskRelation result = taskRelationRetrieveService.retrieveTaskRelationEntity(RELATION_ID);

        assertThat(result).isSameAs(taskRelation);
    }

    @Test
    void should_throw_exception_when_active_relation_entity_does_not_exist() {
        when(taskRelationRepository.findByTaskRelationIdAndPassiveIdIsNull(RELATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRelationRetrieveService.retrieveTaskRelationEntity(RELATION_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_true_when_active_relation_exists() {
        TaskRelation taskRelation = new TaskRelation();
        when(taskRelationRepository.findByTaskIdAndRelatedTaskIdAndRelationTypeAndPassiveIdIsNull(TASK_ID, RELATED_TASK_ID, TaskRelationType.SUBTASK)).thenReturn(Optional.of(taskRelation));

        boolean relationExists = taskRelationRetrieveService.isRelationExists(TASK_ID, RELATED_TASK_ID, TaskRelationType.SUBTASK);

        assertThat(relationExists).isTrue();
    }

    @Test
    void should_return_false_when_active_relation_does_not_exist() {
        when(taskRelationRepository.findByTaskIdAndRelatedTaskIdAndRelationTypeAndPassiveIdIsNull(TASK_ID, RELATED_TASK_ID, TaskRelationType.SUBTASK)).thenReturn(Optional.empty());

        boolean relationExists = taskRelationRetrieveService.isRelationExists(TASK_ID, RELATED_TASK_ID, TaskRelationType.SUBTASK);

        assertThat(relationExists).isFalse();
    }

    @Test
    void should_return_whether_task_is_ancestor_of_descendant_task() {
        when(taskRelationRepository.isTaskAncestorOfDescendantTask(TASK_ID, RELATED_TASK_ID, "SUBTASK")).thenReturn(true);

        boolean taskIsAncestor = taskRelationRetrieveService.isTaskAncestorOfDescendantTask(TASK_ID, RELATED_TASK_ID, TaskRelationType.SUBTASK);

        assertThat(taskIsAncestor).isTrue();
    }
}
