package co.jinear.core.model.response.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.WorkspaceSearchDto;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceSearchResponseTest extends BaseTest {

    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builderWithJackson2Defaults().build();
    private static final String TASK_ID = "task-1";
    private static final String NOTE_ID = "note-1";
    private static final String MATERIAL_ID = "material-1";

    @Test
    void should_wrap_every_section_in_data() {
        WorkspaceSearchDto workspaceSearchDto = new WorkspaceSearchDto();
        workspaceSearchDto.setTasks(buildTaskPage());
        workspaceSearchDto.setNotes(buildNotePage());
        workspaceSearchDto.setMaterials(buildMaterialPage());
        WorkspaceSearchResponse workspaceSearchResponse = new WorkspaceSearchResponse();
        workspaceSearchResponse.setWorkspaceSearchDto(workspaceSearchDto);

        String json = OBJECT_MAPPER.writeValueAsString(workspaceSearchResponse);

        DocumentContext documentContext = JsonPath.parse(json);
        String taskId = documentContext.read("$.data.tasks.content[0].taskId");
        String noteId = documentContext.read("$.data.notes.content[0].noteId");
        String materialId = documentContext.read("$.data.materials.content[0].materialId");
        assertThat(taskId).isEqualTo(TASK_ID);
        assertThat(noteId).isEqualTo(NOTE_ID);
        assertThat(materialId).isEqualTo(MATERIAL_ID);
    }

    @Test
    void should_write_null_for_sections_not_searched() {
        WorkspaceSearchDto workspaceSearchDto = new WorkspaceSearchDto();
        workspaceSearchDto.setMaterials(buildMaterialPage());
        WorkspaceSearchResponse workspaceSearchResponse = new WorkspaceSearchResponse();
        workspaceSearchResponse.setWorkspaceSearchDto(workspaceSearchDto);

        String json = OBJECT_MAPPER.writeValueAsString(workspaceSearchResponse);

        DocumentContext documentContext = JsonPath.parse(json);
        Object tasks = documentContext.read("$.data.tasks");
        Object notes = documentContext.read("$.data.notes");
        String materialId = documentContext.read("$.data.materials.content[0].materialId");
        assertThat(tasks).isNull();
        assertThat(notes).isNull();
        assertThat(materialId).isEqualTo(MATERIAL_ID);
    }

    private PageDto<TaskDto> buildTaskPage() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        PageImpl<TaskDto> taskPage = new PageImpl<>(List.of(taskDto));
        return new PageDto<>(taskPage);
    }

    private PageDto<NoteDto> buildNotePage() {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        PageImpl<NoteDto> notePage = new PageImpl<>(List.of(noteDto));
        return new PageDto<>(notePage);
    }

    private PageDto<MaterialDto> buildMaterialPage() {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(MATERIAL_ID);
        PageImpl<MaterialDto> materialPage = new PageImpl<>(List.of(materialDto));
        return new PageDto<>(materialPage);
    }
}
