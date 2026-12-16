package co.jinear.core.service.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.NoteDtoConverter;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.entity.note.Note;
import co.jinear.core.model.vo.note.NoteFilterVo;
import co.jinear.core.repository.note.NoteFilterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class NoteFilterServiceTest extends BaseTest {

    @Mock
    private NoteFilterRepository noteFilterRepository;
    @Mock
    private NoteDtoConverter noteDtoConverter;

    private NoteFilterService noteFilterService;

    @BeforeEach
    void setUp() {
        noteFilterService = new NoteFilterService(
                noteFilterRepository,
                noteDtoConverter
        );
    }

    @Test
    void should_convert_every_note_of_the_filtered_page() {
        NoteFilterVo noteFilterVo = new NoteFilterVo();
        Note firstNote = new Note();
        Note secondNote = new Note();
        NoteDto firstNoteDto = new NoteDto();
        NoteDto secondNoteDto = new NoteDto();
        Page<Note> notePage = new PageImpl<>(List.of(firstNote, secondNote), PageRequest.of(0, 500), 2);
        when(noteFilterRepository.filter(noteFilterVo)).thenReturn(notePage);
        when(noteDtoConverter.convert(firstNote)).thenReturn(firstNoteDto);
        when(noteDtoConverter.convert(secondNote)).thenReturn(secondNoteDto);

        Page<NoteDto> result = noteFilterService.filter(noteFilterVo);

        assertThat(result.getContent()).containsExactly(firstNoteDto, secondNoteDto);
        assertThat(result.getTotalElements()).isEqualTo(2L);
    }
}
