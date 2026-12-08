package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.note.NoteListRequest;
import co.jinear.core.model.vo.note.NoteListVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteListRequestToVoConverterTest extends BaseTest {

    private NoteListRequestToVoConverter noteListRequestToVoConverter;

    @BeforeEach
    void setUp() {
        noteListRequestToVoConverter = Mappers.getMapper(NoteListRequestToVoConverter.class);
    }

    @Test
    void should_map() {
        NoteListRequest noteListRequest = new NoteListRequest();
        noteListRequest.setNotebookId("nb");
        noteListRequest.setParentNoteId("parent");

        NoteListVo noteListVo = noteListRequestToVoConverter.map(noteListRequest, "ws", "acc", true, 1);

        assertThat(noteListVo.getNotebookId()).isEqualTo("nb");
        assertThat(noteListVo.getParentNoteId()).isEqualTo("parent");
        assertThat(noteListVo.getWorkspaceId()).isEqualTo("ws");
        assertThat(noteListVo.getAccountId()).isEqualTo("acc");
        assertThat(noteListVo.isWorkspaceAdmin()).isTrue();
        assertThat(noteListVo.getPage()).isEqualTo(1);
    }
}
