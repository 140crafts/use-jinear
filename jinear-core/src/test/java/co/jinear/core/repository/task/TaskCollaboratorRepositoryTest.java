package co.jinear.core.repository.task;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TaskCollaborator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_repository_revert.sql")
class TaskCollaboratorRepositoryTest extends BaseJpaTest {

    private static final String PASSIVE_ID = "jpa-passive-new";

    @Autowired
    private TaskCollaboratorRepository taskCollaboratorRepository;

    @Test
    void should_make_only_active_collaborators_of_the_task_passive() {
        taskCollaboratorRepository.updateAllPassive("jpa-task-open-2", PASSIVE_ID);

        TaskCollaborator ownerCollaborator = testEntityManager.find(TaskCollaborator.class, "jpa-task-collaborator-open-2-owner");
        TaskCollaborator memberCollaborator = testEntityManager.find(TaskCollaborator.class, "jpa-task-collaborator-open-2-member");
        TaskCollaborator removedCollaborator = testEntityManager.find(TaskCollaborator.class, "jpa-task-collaborator-open-2-removed");
        TaskCollaborator collaboratorOfOtherTask = testEntityManager.find(TaskCollaborator.class, "jpa-task-collaborator-open-3-owner");
        assertThat(ownerCollaborator.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(memberCollaborator.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(removedCollaborator.getPassiveId()).isEqualTo("jpa-passive-old");
        assertThat(collaboratorOfOtherTask.getPassiveId()).isNull();
    }
}
