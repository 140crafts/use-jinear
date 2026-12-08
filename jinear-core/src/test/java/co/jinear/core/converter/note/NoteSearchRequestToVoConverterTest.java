package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.note.NoteSearchRequest;
import co.jinear.core.model.vo.note.NoteFtsSearchVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteSearchRequestToVoConverterTest extends BaseTest {

    private NoteSearchRequestToVoConverter noteSearchRequestToVoConverter;

    @BeforeEach
    void setUp() {
        noteSearchRequestToVoConverter = Mappers.getMapper(NoteSearchRequestToVoConverter.class);
    }

    @Test
    void should_map() {
        NoteSearchRequest noteSearchRequest = new NoteSearchRequest();
        noteSearchRequest.setQuery("plan");
        noteSearchRequest.setNotebookId("nb");
        noteSearchRequest.setParentNoteId("parent");

        NoteFtsSearchVo noteFtsSearchVo = noteSearchRequestToVoConverter.map(noteSearchRequest, "ws", "acc", true, 2);

        assertThat(noteFtsSearchVo.getQuery()).isEqualTo("plan");
        assertThat(noteFtsSearchVo.getNotebookId()).isEqualTo("nb");
        assertThat(noteFtsSearchVo.getParentNoteId()).isEqualTo("parent");
        assertThat(noteFtsSearchVo.getWorkspaceId()).isEqualTo("ws");
        assertThat(noteFtsSearchVo.getAccountId()).isEqualTo("acc");
        assertThat(noteFtsSearchVo.isWorkspaceAdmin()).isTrue();
        assertThat(noteFtsSearchVo.getPage()).isEqualTo(2);
    }
}
