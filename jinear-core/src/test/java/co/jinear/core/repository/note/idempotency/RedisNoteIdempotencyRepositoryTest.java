package co.jinear.core.repository.note.idempotency;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.vo.note.NoteInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RedisNoteIdempotencyRepositoryTest extends BaseTest {

    private static final String NOTE_ID = "note-1";
    private static final String DRAFT_KEY = "notes:draft:workspace-1:account-1:conversation-1";

    @Mock
    private RedisTemplate<String, String> redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private RedisNoteIdempotencyRepository redisNoteIdempotencyRepository;

    @BeforeEach
    void setUp() {
        redisNoteIdempotencyRepository = new RedisNoteIdempotencyRepository(redisTemplate);
    }

    @Test
    void should_store_actual_note_id_of_the_draft_for_thirty_days() {
        NoteInitializeVo noteInitializeVo = buildInitializeVo("conversation-1");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        redisNoteIdempotencyRepository.storeDraftsActualNoteId(noteInitializeVo, NOTE_ID);

        verify(valueOperations).set(DRAFT_KEY, NOTE_ID, Duration.ofDays(30));
    }

    @Test
    void should_not_store_anything_without_a_conversation_id() {
        NoteInitializeVo noteInitializeVo = buildInitializeVo(null);

        redisNoteIdempotencyRepository.storeDraftsActualNoteId(noteInitializeVo, NOTE_ID);

        verifyNoInteractions(redisTemplate);
    }

    @Test
    void should_retrieve_actual_note_id_of_the_draft() {
        NoteInitializeVo noteInitializeVo = buildInitializeVo("conversation-1");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(DRAFT_KEY)).thenReturn(NOTE_ID);

        String noteId = redisNoteIdempotencyRepository.retrieveDraftsActualNoteId(noteInitializeVo);

        assertThat(noteId).isEqualTo(NOTE_ID);
    }

    @Test
    void should_return_no_note_id_without_a_conversation_id() {
        NoteInitializeVo noteInitializeVo = buildInitializeVo(null);

        String noteId = redisNoteIdempotencyRepository.retrieveDraftsActualNoteId(noteInitializeVo);

        assertThat(noteId).isNull();
        verifyNoInteractions(redisTemplate);
    }

    private NoteInitializeVo buildInitializeVo(String conversationId) {
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        noteInitializeVo.setWorkspaceId("workspace-1");
        noteInitializeVo.setOwnerId("account-1");
        noteInitializeVo.setConversationId(conversationId);
        return noteInitializeVo;
    }
}
