package co.jinear.core.manager.mcp.tool.compatibility;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.converter.richtext.RichTextPlainTextConverter;
import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.mcp.tool.McpRealCatalog;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.note.NoteFilterManager;
import co.jinear.core.manager.task.TaskRetrieveManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFetchedRecordView;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.response.material.MaterialRetrieveResponse;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FetchToolTest extends BaseTest {

    private static final String HOME_URL = "https://app.jinear.co";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private NoteFilterManager noteFilterManager;

    @Mock
    private TaskRetrieveManager taskRetrieveManager;

    @Mock
    private MaterialManager materialManager;

    private FetchTool fetchTool;

    @BeforeEach
    void setUp() {
        FeProperties feProperties = new FeProperties();
        feProperties.setHomeUrl(HOME_URL);
        McpLinkConverter mcpLinkConverter = new McpLinkConverter(McpRealCatalog.oauthProperties());
        fetchTool = new FetchTool(noteFilterManager, taskRetrieveManager, materialManager, feProperties,
                new RichTextPlainTextConverter(), mcpLinkConverter);
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_task_note_and_workspace_read_scopes() {
        McpToolDefinition definition = fetchTool.definition();

        assertThat(definition.getName()).isEqualTo("fetch");
        assertThat(definition.getRequiredScopes()).containsExactlyInAnyOrder(OauthScope.TASKS_READ, OauthScope.NOTES_READ, OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_read_a_task_id_returned_by_search() {
        TaskResponse response = taskResponse();
        when(taskRetrieveManager.retrieve("task-1")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"task:task-1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        McpFetchedRecordView view = (McpFetchedRecordView) result.getStructuredContent();
        assertThat(result.isError()).isFalse();
        assertThat(view.getId()).isEqualTo("task:task-1");
        assertThat(view.getTitle()).isEqualTo("Ship the release");
        assertThat(view.getText()).isEqualTo("Body");
        assertThat(view.getUrl()).isEqualTo("https://jinear.co/acme/task/ENG-42");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_read_a_note_id_returned_by_search() {
        NoteDto note = note("<p>Release notes</p>", "https://app.jinear.co/acme/notebook/nb-1/note/note-1");
        NotePaginatedResponse response = noteResponse(List.of(note));
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"note:workspace-1:note-1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        ArgumentCaptor<NoteFilterRequest> captor = ArgumentCaptor.forClass(NoteFilterRequest.class);
        verify(noteFilterManager).filter(captor.capture());
        assertThat(captor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(captor.getValue().getNoteId()).isEqualTo("note-1");
        McpFetchedRecordView view = (McpFetchedRecordView) result.getStructuredContent();
        assertThat(view.getId()).isEqualTo("note:workspace-1:note-1");
        assertThat(view.getTitle()).isEqualTo("Release");
        assertThat(view.getText()).isEqualTo("Release notes");
        assertThat(view.getUrl()).isEqualTo("https://app.jinear.co/acme/notebook/nb-1/note/note-1");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_link_to_the_home_page_when_the_note_has_no_url() {
        NoteDto note = note(null, null);
        NotePaginatedResponse response = noteResponse(List.of(note));
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"note:workspace-1:note-1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        McpFetchedRecordView view = (McpFetchedRecordView) result.getStructuredContent();
        assertThat(view.getText()).isEmpty();
        assertThat(view.getUrl()).isEqualTo(HOME_URL);
    }

    @Test
    void should_return_error_when_the_note_is_not_visible() {
        NotePaginatedResponse response = noteResponse(List.of());
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"note:workspace-1:note-1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.fetch.note-not-visible");
    }

    @Test
    void should_return_error_when_the_note_id_has_no_workspace_part() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"note:note-1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.fetch.malformed-note-id");
        verifyNoInteractions(noteFilterManager);
    }

    @Test
    void should_reject_an_id_search_never_returns() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"board:1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.fetch.unrecognised-id");
    }

    @Test
    void should_describe_a_file_id_returned_by_search() {
        MaterialRetrieveResponse response = material("file-1", MaterialType.FILE);
        AccessibleMediaDto media = new AccessibleMediaDto();
        media.setContentType("application/pdf");
        media.setSize(20480L);
        Date createdDate = Date.from(Instant.parse("2026-11-01T09:30:00Z"));
        response.getMaterialDto().setMedia(media);
        response.getMaterialDto().setName("hamzy.pdf");
        response.getMaterialDto().setCreatedDate(createdDate);
        when(materialManager.retrieve("file-1")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context(OauthScope.FILES_READ.getValue());
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"file:file-1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        McpFetchedRecordView view = (McpFetchedRecordView) result.getStructuredContent();
        assertThat(result.isError()).isFalse();
        assertThat(view.getId()).isEqualTo("file:file-1");
        assertThat(view.getTitle()).isEqualTo("hamzy.pdf");
        assertThat(view.getText()).isEqualTo("Type: application/pdf\nSize: 20480 bytes\nCreated: 2026-11-01T09:30:00Z");
        assertThat(view.getUrl()).isEqualTo("https://api.jinear.co/v1/material/media/file-1");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_write_unknown_for_a_file_without_media_or_creation_date() {
        MaterialRetrieveResponse response = material("file-1", MaterialType.FILE);
        when(materialManager.retrieve("file-1")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context(OauthScope.FILES_READ.getValue());
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"file:file-1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        McpFetchedRecordView view = (McpFetchedRecordView) result.getStructuredContent();
        assertThat(view.getText()).isEqualTo("Type: unknown\nSize: unknown\nCreated: unknown");
    }

    @Test
    void should_refuse_a_file_without_the_files_permission() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"file:file-1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.fetch.files-not-granted");
        verifyNoInteractions(materialManager);
    }

    @Test
    void should_refuse_a_folder_id() {
        MaterialRetrieveResponse response = material("folder-1", MaterialType.FOLDER);
        when(materialManager.retrieve("folder-1")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context(OauthScope.FILES_READ.getValue());
        McpToolArguments arguments = McpToolFixtures.arguments("{\"id\":\"file:folder-1\"}");

        McpToolResult result = fetchTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.file.is-folder");
    }

    @Test
    void should_throw_mcp_tool_exception_when_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> fetchTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("id");
                });

        verifyNoInteractions(noteFilterManager, taskRetrieveManager, materialManager);
    }

    private TaskResponse taskResponse() {
        RichTextDto description = new RichTextDto();
        description.setValue("<p>Body</p>");
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setWorkspaceId(WORKSPACE_ID);
        task.setTitle("Ship the release");
        task.setDescription(description);
        task.setUrl("https://jinear.co/acme/task/ENG-42");
        TaskResponse response = new TaskResponse();
        response.setTaskDto(task);
        return response;
    }

    private NoteDto note(String html, String url) {
        NoteDto note = new NoteDto();
        note.setNoteId("note-1");
        note.setTitle("Release");
        note.setUrl(url);
        if (Objects.nonNull(html)) {
            RichTextDto richText = new RichTextDto();
            richText.setValue(html);
            note.setRichText(richText);
        }
        return note;
    }

    private NotePaginatedResponse noteResponse(List<NoteDto> notes) {
        PageImpl<NoteDto> page = new PageImpl<>(notes);
        NotePaginatedResponse response = new NotePaginatedResponse();
        response.setNoteDtoPageDto(new PageDto<>(page));
        return response;
    }

    private MaterialRetrieveResponse material(String materialId, MaterialType type) {
        MaterialDto material = new MaterialDto();
        material.setMaterialId(materialId);
        material.setWorkspaceId(WORKSPACE_ID);
        material.setMaterialType(type);
        MaterialRetrieveResponse response = new MaterialRetrieveResponse();
        response.setMaterialDto(material);
        return response;
    }
}
