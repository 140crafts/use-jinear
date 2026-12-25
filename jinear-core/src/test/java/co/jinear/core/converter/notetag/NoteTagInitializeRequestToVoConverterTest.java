package co.jinear.core.converter.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.notetag.NoteTagInitializeRequest;
import co.jinear.core.model.vo.notetag.NoteTagInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteTagInitializeRequestToVoConverterTest extends BaseTest {

    private NoteTagInitializeRequestToVoConverter noteTagInitializeRequestToVoConverter;

    @BeforeEach
    void setUp() {
        noteTagInitializeRequestToVoConverter = Mappers.getMapper(NoteTagInitializeRequestToVoConverter.class);
    }

    @Test
    void should_map() {
        NoteTagInitializeRequest noteTagInitializeRequest = new NoteTagInitializeRequest();
        noteTagInitializeRequest.setNotebookId("notebook-1");
        noteTagInitializeRequest.setName("urgent");
        noteTagInitializeRequest.setColor("F76707");

        NoteTagInitializeVo noteTagInitializeVo = noteTagInitializeRequestToVoConverter.convert(noteTagInitializeRequest, "workspace-1", "account-1", "session-1");

        assertThat(noteTagInitializeVo.getNotebookId()).isEqualTo("notebook-1");
        assertThat(noteTagInitializeVo.getName()).isEqualTo("urgent");
        assertThat(noteTagInitializeVo.getColor()).isEqualTo("F76707");
        assertThat(noteTagInitializeVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(noteTagInitializeVo.getPerformedBy()).isEqualTo("account-1");
        assertThat(noteTagInitializeVo.getPerformedBySessionId()).isEqualTo("session-1");
    }
}
