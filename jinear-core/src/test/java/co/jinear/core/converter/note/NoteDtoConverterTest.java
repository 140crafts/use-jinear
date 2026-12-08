package co.jinear.core.converter.note;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.converter.notebook.NotebookDtoConverter;
import co.jinear.core.converter.notetag.NoteTagAssignmentDtoConverter;
import co.jinear.core.converter.notetag.NoteTagDtoConverter;
import co.jinear.core.converter.richtext.RichTextConverter;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notetag.NoteTagAssignmentDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.note.Note;
import co.jinear.core.model.entity.note.NoteTag;
import co.jinear.core.model.entity.note.NoteTagAssignment;
import co.jinear.core.model.entity.note.Notebook;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class NoteDtoConverterTest extends BaseTest {

    private static final Date CREATED_DATE = new Date(1_700_000_000_000L);
    private static final Date LAST_UPDATED_DATE = new Date(1_700_000_100_000L);

    private NoteDtoConverter noteDtoConverter;

    @BeforeEach
    void setUp() {
        PlainAccountProfileDtoConverter plainAccountProfileDtoConverter = Mappers.getMapper(PlainAccountProfileDtoConverter.class);
        NotebookDtoConverter notebookDtoConverter = Mappers.getMapper(NotebookDtoConverter.class);
        ReflectionTestUtils.setField(notebookDtoConverter, "plainAccountProfileDtoConverter", plainAccountProfileDtoConverter);
        NoteTagAssignmentDtoConverter noteTagAssignmentDtoConverter = Mappers.getMapper(NoteTagAssignmentDtoConverter.class);
        NoteTagDtoConverter noteTagDtoConverter = Mappers.getMapper(NoteTagDtoConverter.class);
        ReflectionTestUtils.setField(noteTagAssignmentDtoConverter, "noteTagDtoConverter", noteTagDtoConverter);
        RichTextConverter richTextConverter = Mappers.getMapper(RichTextConverter.class);
        FeProperties feProperties = new FeProperties();
        feProperties.setNoteUrl("https://app.jinear.co/{workspaceName}/notebook/{notebookId}/note/{noteId}");
        NoteUrlConverter noteUrlConverter = new NoteUrlConverter(feProperties);
        noteDtoConverter = Mappers.getMapper(NoteDtoConverter.class);
        ReflectionTestUtils.setField(noteDtoConverter, "plainAccountProfileDtoConverter", plainAccountProfileDtoConverter);
        ReflectionTestUtils.setField(noteDtoConverter, "richTextConverter", richTextConverter);
        ReflectionTestUtils.setField(noteDtoConverter, "notebookDtoConverter", notebookDtoConverter);
        ReflectionTestUtils.setField(noteDtoConverter, "noteTagAssignmentDtoConverter", noteTagAssignmentDtoConverter);
        ReflectionTestUtils.setField(noteDtoConverter, "noteUrlConverter", noteUrlConverter);
    }

    @Test
    void should_map_note_with_body_tags_owner_notebook_and_url() {
        Note note = buildNote();

        NoteDto noteDto = noteDtoConverter.convert(note);

        assertThat(noteDto.getNoteId()).isEqualTo("note-1");
        assertThat(noteDto.getNotebookId()).isEqualTo("notebook-1");
        assertThat(noteDto.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(noteDto.getOwnerId()).isEqualTo("account-1");
        assertThat(noteDto.getParentNoteId()).isEqualTo("note-parent");
        assertThat(noteDto.getTitle()).isEqualTo("Roadmap");
        assertThat(noteDto.getRichTextId()).isEqualTo("rich-text-1");
        assertThat(noteDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(noteDto.getLastUpdatedDate()).isEqualTo(LAST_UPDATED_DATE);
        assertThat(noteDto.getPassiveId()).isNull();
        assertThat(noteDto.getRichText().getValue()).isEqualTo("<p>Body</p>");
        assertThat(noteDto.getRichText().getType()).isEqualTo(RichTextType.NOTE);
        assertThat(noteDto.getOwner().getAccountId()).isEqualTo("account-1");
        assertThat(noteDto.getNotebook().getTitle()).isEqualTo("Product");
        assertThat(noteDto.getNoteTagAssignments()).hasSize(1);
        NoteTagAssignmentDto noteTagAssignmentDto = noteDto.getNoteTagAssignments().iterator().next();
        assertThat(noteTagAssignmentDto.getNoteTagAssignmentId()).isEqualTo("assignment-1");
        assertThat(noteTagAssignmentDto.getNoteTag().getName()).isEqualTo("urgent");
        assertThat(noteDto.getUrl()).isEqualTo("https://app.jinear.co/acme/notebook/notebook-1/note/note-1");
        assertThat(noteDto.getPath()).isNull();
    }

    @Test
    void should_map_note_without_relations() {
        Note note = new Note();
        note.setNoteId("note-1");

        NoteDto noteDto = noteDtoConverter.convert(note);

        assertThat(noteDto.getNoteId()).isEqualTo("note-1");
        assertThat(noteDto.getRichText()).isNull();
        assertThat(noteDto.getOwner()).isNull();
        assertThat(noteDto.getNotebook()).isNull();
        assertThat(noteDto.getNoteTagAssignments()).isNull();
        assertThat(noteDto.getUrl()).isNull();
    }

    private Note buildNote() {
        RichText richText = new RichText();
        richText.setRichTextId("rich-text-1");
        richText.setValue("<p>Body</p>");
        richText.setType(RichTextType.NOTE);
        Notebook notebook = new Notebook();
        notebook.setNotebookId("notebook-1");
        notebook.setTitle("Product");
        NoteTag noteTag = new NoteTag();
        noteTag.setNoteTagId("note-tag-1");
        noteTag.setName("urgent");
        NoteTagAssignment noteTagAssignment = new NoteTagAssignment();
        noteTagAssignment.setNoteTagAssignmentId("assignment-1");
        noteTagAssignment.setNoteTag(noteTag);
        Account owner = new Account();
        owner.setAccountId("account-1");
        Username username = new Username();
        username.setUsername("acme");
        Workspace workspace = new Workspace();
        workspace.setUsername(username);
        Note note = new Note();
        note.setNoteId("note-1");
        note.setNotebookId("notebook-1");
        note.setWorkspaceId("workspace-1");
        note.setOwnerId("account-1");
        note.setParentNoteId("note-parent");
        note.setTitle("Roadmap");
        note.setRichTextId("rich-text-1");
        note.setCreatedDate(CREATED_DATE);
        note.setLastUpdatedDate(LAST_UPDATED_DATE);
        note.setRichText(richText);
        note.setNotebook(notebook);
        note.setNoteTagAssignments(Set.of(noteTagAssignment));
        note.setOwner(owner);
        note.setWorkspace(workspace);
        return note;
    }
}
