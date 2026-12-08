package co.jinear.core.service.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.entity.note.NoteFts;
import co.jinear.core.model.vo.note.NoteFtsSearchVo;
import co.jinear.core.model.vo.note.NoteListVo;
import co.jinear.core.repository.note.NoteFtsSearchRepository;
import co.jinear.core.repository.note.NoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteSearchServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String PARENT_NOTE_ID = "note-parent";
    private static final String QUERY = "plan";
    private static final int PAGE = 1;
    private static final int PAGE_SIZE = 50;
    private static final Pageable PAGEABLE = PageRequest.of(PAGE, PAGE_SIZE);

    @Mock
    private NoteFtsSearchRepository noteFtsSearchRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private NoteRetrieveService noteRetrieveService;

    private NoteSearchService noteSearchService;

    @BeforeEach
    void setUp() {
        noteSearchService = new NoteSearchService(
                noteFtsSearchRepository,
                noteRepository,
                noteRetrieveService
        );
    }

    @Test
    void should_return_empty_page_without_a_query_when_query_is_blank() {
        NoteFtsSearchVo noteFtsSearchVo = buildSearchVo("   ");

        Page<NoteDto> result = noteSearchService.search(noteFtsSearchVo);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getPageable()).isEqualTo(PAGEABLE);
        verifyNoInteractions(noteFtsSearchRepository, noteRepository, noteRetrieveService);
    }

    @Test
    void should_return_empty_page_without_a_query_when_query_is_null() {
        NoteFtsSearchVo noteFtsSearchVo = buildSearchVo(null);

        Page<NoteDto> result = noteSearchService.search(noteFtsSearchVo);

        assertThat(result.getContent()).isEmpty();
        verifyNoInteractions(noteFtsSearchRepository, noteRepository, noteRetrieveService);
    }

    @Test
    void should_return_notes_in_rank_order_from_one_batch_read() {
        NoteFtsSearchVo noteFtsSearchVo = buildSearchVo(QUERY);
        Page<NoteFts> ranked = new PageImpl<>(List.of(buildNoteFts("n3"), buildNoteFts("n1"), buildNoteFts("n2")), PAGEABLE, 53);
        List<NoteDto> notesInStorageOrder = List.of(buildNote("n1"), buildNote("n2"), buildNote("n3"));
        when(noteFtsSearchRepository.search(QUERY, WORKSPACE_ID, NOTEBOOK_ID, PARENT_NOTE_ID, ACCOUNT_ID, true, PAGEABLE)).thenReturn(ranked);
        when(noteRetrieveService.retrieveAll(List.of("n3", "n1", "n2"))).thenReturn(notesInStorageOrder);

        Page<NoteDto> result = noteSearchService.search(noteFtsSearchVo);

        assertThat(result.getContent()).extracting(NoteDto::getNoteId).containsExactly("n3", "n1", "n2");
        assertThat(result.getTotalElements()).isEqualTo(53L);
        assertThat(result.getPageable()).isEqualTo(PAGEABLE);
        verify(noteRetrieveService, times(1)).retrieveAll(List.of("n3", "n1", "n2"));
        verifyNoInteractions(noteRepository);
    }

    @Test
    void should_leave_out_a_note_deleted_between_the_two_reads() {
        NoteFtsSearchVo noteFtsSearchVo = buildSearchVo(QUERY);
        Page<NoteFts> ranked = new PageImpl<>(List.of(buildNoteFts("n1"), buildNoteFts("gone")), PAGEABLE, 52);
        List<NoteDto> notes = List.of(buildNote("n1"));
        when(noteFtsSearchRepository.search(QUERY, WORKSPACE_ID, NOTEBOOK_ID, PARENT_NOTE_ID, ACCOUNT_ID, true, PAGEABLE)).thenReturn(ranked);
        when(noteRetrieveService.retrieveAll(List.of("n1", "gone"))).thenReturn(notes);

        Page<NoteDto> result = noteSearchService.search(noteFtsSearchVo);

        assertThat(result.getContent()).extracting(NoteDto::getNoteId).containsExactly("n1");
    }

    @Test
    void should_list_accessible_notes_from_the_live_tables_newest_first() {
        NoteListVo noteListVo = buildListVo();
        Page<String> newestFirst = new PageImpl<>(List.of("n2", "n1"), PAGEABLE, 52);
        List<NoteDto> notesInStorageOrder = List.of(buildNote("n1"), buildNote("n2"));
        when(noteRepository.findAccessibleNoteIds(WORKSPACE_ID, NOTEBOOK_ID, PARENT_NOTE_ID, ACCOUNT_ID, false, PAGEABLE)).thenReturn(newestFirst);
        when(noteRetrieveService.retrieveAll(List.of("n2", "n1"))).thenReturn(notesInStorageOrder);

        Page<NoteDto> result = noteSearchService.listAccessible(noteListVo);

        assertThat(result.getContent()).extracting(NoteDto::getNoteId).containsExactly("n2", "n1");
        assertThat(result.getTotalElements()).isEqualTo(52L);
        verifyNoInteractions(noteFtsSearchRepository);
    }

    private NoteFtsSearchVo buildSearchVo(String query) {
        NoteFtsSearchVo noteFtsSearchVo = new NoteFtsSearchVo();
        noteFtsSearchVo.setQuery(query);
        noteFtsSearchVo.setWorkspaceId(WORKSPACE_ID);
        noteFtsSearchVo.setNotebookId(NOTEBOOK_ID);
        noteFtsSearchVo.setParentNoteId(PARENT_NOTE_ID);
        noteFtsSearchVo.setAccountId(ACCOUNT_ID);
        noteFtsSearchVo.setWorkspaceAdmin(true);
        noteFtsSearchVo.setPage(PAGE);
        return noteFtsSearchVo;
    }

    private NoteListVo buildListVo() {
        NoteListVo noteListVo = new NoteListVo();
        noteListVo.setWorkspaceId(WORKSPACE_ID);
        noteListVo.setNotebookId(NOTEBOOK_ID);
        noteListVo.setParentNoteId(PARENT_NOTE_ID);
        noteListVo.setAccountId(ACCOUNT_ID);
        noteListVo.setWorkspaceAdmin(false);
        noteListVo.setPage(PAGE);
        return noteListVo;
    }

    private NoteFts buildNoteFts(String noteId) {
        NoteFts noteFts = new NoteFts();
        noteFts.setNoteId(noteId);
        return noteFts;
    }

    private NoteDto buildNote(String noteId) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(noteId);
        return noteDto;
    }
}
