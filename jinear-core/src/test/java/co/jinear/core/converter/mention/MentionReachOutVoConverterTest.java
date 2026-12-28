package co.jinear.core.converter.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskTagConverter;
import co.jinear.core.converter.task.TaskUrlConverter;
import co.jinear.core.model.dto.mention.MentionDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
import co.jinear.core.model.vo.mention.TaskMentionVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class MentionReachOutVoConverterTest extends BaseTest {

    @Mock
    private TaskTagConverter taskTagConverter;
    @Mock
    private TaskUrlConverter taskUrlConverter;

    private MentionReachOutVoConverter mentionReachOutVoConverter;

    @BeforeEach
    void setUp() {
        mentionReachOutVoConverter = new MentionReachOutVoConverter(taskTagConverter, taskUrlConverter);
    }

    @Test
    void should_map_a_task_mention() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId("task-1");
        taskDto.setProjectId("project-1");
        taskDto.setWorkspaceId("workspace-1");
        taskDto.setTitle("Write release notes");
        TaskMentionVo taskMentionVo = new TaskMentionVo();
        taskMentionVo.setTaskDto(taskDto);
        taskMentionVo.setSourceType(MentionSourceType.TASK_COMMENT);
        taskMentionVo.setMentionedByAccountId("account-ada");
        taskMentionVo.setMentionedBySessionId("session-1");
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("jit-12");
        when(taskUrlConverter.taskUrl(taskDto)).thenReturn("https://app.jinear.test/jinear-it/task/jit-12");

        MentionReachOutVo mentionReachOutVo = mentionReachOutVoConverter.mapTaskMention(taskMentionVo);

        assertThat(mentionReachOutVo.getSourceType()).isEqualTo(MentionSourceType.TASK_COMMENT);
        assertThat(mentionReachOutVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(mentionReachOutVo.getProjectId()).isEqualTo("project-1");
        assertThat(mentionReachOutVo.getTaskId()).isEqualTo("task-1");
        assertThat(mentionReachOutVo.getTaskTag()).isEqualTo("jit-12");
        assertThat(mentionReachOutVo.getText()).isEqualTo("[jit-12] Write release notes");
        assertThat(mentionReachOutVo.getUrl()).isEqualTo("https://app.jinear.test/jinear-it/task/jit-12");
        assertThat(mentionReachOutVo.getMentionedByAccountId()).isEqualTo("account-ada");
        assertThat(mentionReachOutVo.getMentionedBySessionId()).isEqualTo("session-1");
    }

    @Test
    void should_map_a_note_mention() {
        MentionDto mentionDto = new MentionDto();
        mentionDto.setSourceType(MentionSourceType.NOTE);
        mentionDto.setMentionedByAccountId("account-ada");
        mentionDto.setMentionedBySessionId("session-1");
        NoteDto noteDto = new NoteDto();
        noteDto.setWorkspaceId("workspace-1");
        noteDto.setTitle("Roadmap");
        noteDto.setUrl("https://app.jinear.test/jinear-it/notebooks/note-1");

        MentionReachOutVo mentionReachOutVo = mentionReachOutVoConverter.mapNoteMention(mentionDto, noteDto);

        assertThat(mentionReachOutVo.getSourceType()).isEqualTo(MentionSourceType.NOTE);
        assertThat(mentionReachOutVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(mentionReachOutVo.getTaskId()).isNull();
        assertThat(mentionReachOutVo.getProjectId()).isNull();
        assertThat(mentionReachOutVo.getText()).isEqualTo("Roadmap");
        assertThat(mentionReachOutVo.getUrl()).isEqualTo("https://app.jinear.test/jinear-it/notebooks/note-1");
        assertThat(mentionReachOutVo.getMentionedByAccountId()).isEqualTo("account-ada");
        assertThat(mentionReachOutVo.getMentionedBySessionId()).isEqualTo("session-1");
    }
}
