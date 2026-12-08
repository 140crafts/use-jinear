package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.task.TaskCollaborator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskCollaboratorDtoConverterTest extends BaseTest {

    @Mock
    private PlainAccountProfileDtoConverter plainAccountProfileDtoConverter;

    private TaskCollaboratorDtoConverter taskCollaboratorDtoConverter;

    @BeforeEach
    void setUp() {
        taskCollaboratorDtoConverter = new TaskCollaboratorDtoConverterImpl(plainAccountProfileDtoConverter);
    }

    @Test
    void should_map() {
        Account collaborator = new Account();
        PlainAccountProfileDto collaboratorProfile = new PlainAccountProfileDto();
        TaskCollaborator taskCollaborator = new TaskCollaborator();
        taskCollaborator.setTaskCollaboratorId("task-collaborator-1");
        taskCollaborator.setTaskId("task-1");
        taskCollaborator.setAccountId("account-1");
        taskCollaborator.setPassiveId("passive-1");
        taskCollaborator.setCollaborator(collaborator);
        when(plainAccountProfileDtoConverter.map(collaborator)).thenReturn(collaboratorProfile);

        TaskCollaboratorDto taskCollaboratorDto = taskCollaboratorDtoConverter.convert(taskCollaborator);

        assertThat(taskCollaboratorDto.getTaskCollaboratorId()).isEqualTo("task-collaborator-1");
        assertThat(taskCollaboratorDto.getTaskId()).isEqualTo("task-1");
        assertThat(taskCollaboratorDto.getAccountId()).isEqualTo("account-1");
        assertThat(taskCollaboratorDto.getPassiveId()).isEqualTo("passive-1");
        assertThat(taskCollaboratorDto.getCollaborator()).isSameAs(collaboratorProfile);
    }
}
