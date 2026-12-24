package co.jinear.core.controller.richtext;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.note.NoteContentDto;
import co.jinear.core.model.dto.note.NoteCrdtResultDto;
import co.jinear.core.model.dto.richtext.RichTextStateDto;
import co.jinear.core.model.dto.richtext.RichTextUpdatesDto;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import co.jinear.core.model.request.richtext.AppendRichTextUpdateRequest;
import co.jinear.core.model.request.richtext.SeedRichTextRequest;
import co.jinear.core.model.request.richtext.SnapshotRichTextRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.richtext.RichTextAppendResponse;
import co.jinear.core.model.response.richtext.RichTextStateResponse;
import co.jinear.core.model.response.richtext.RichTextUpdatesResponse;
import co.jinear.core.service.richtext.crdt.NoteCrdtEngine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/notebook_add.sql", "classpath:sql/note_add.sql", "classpath:sql/rich_text_sync_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/rich_text_sync_revert.sql", "classpath:sql/note_revert.sql", "classpath:sql/notebook_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class RichTextSyncControllerIT extends BaseIT {

    private static final String RICH_TEXT_BASE_URL = "/v1/rich-text/{richTextId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String ROOT_RICH_TEXT_ID = "it-rich-text-root";
    private static final String SYNCED_RICH_TEXT_ID = "it-rich-text-synced";
    private static final String LEGACY_RICH_TEXT_ID = "it-rich-text-legacy";
    private static final String PRIVATE_RICH_TEXT_ID = "it-rich-text-private";
    private static final String OWNER_DRAFT_RICH_TEXT_ID = "it-rich-text-draft-owner";
    private static final String MEMBER_DRAFT_RICH_TEXT_ID = "it-rich-text-draft-member";
    private static final String TASK_DETAIL_RICH_TEXT_ID = "it-rich-text-task-detail";
    private static final String EMPTY_DOC_STATE = "AAA=";
    private static final String FIRST_SEEDED_UPDATE = "AQE=";
    private static final String SECOND_SEEDED_UPDATE = "AgI=";
    private static final String MERGED_STATE = "AQID";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_VALID_ERROR_CODE = "003";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String RICH_TEXT_VALUE_SQL = "SELECT \"value\" FROM rich_text WHERE rich_text_id = ?";
    private static final String VERSION_TITLES_SQL = "SELECT title FROM rich_text_version WHERE rich_text_id = ? AND account_id = ?";
    private static final String COUNT_VERSIONS_SQL = "SELECT COUNT(*) FROM rich_text_version WHERE rich_text_id = ?";

    @Autowired
    private NoteCrdtEngine noteCrdtEngine;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_retrieve_state_of_note_body() {
        EntityExchangeResult<RichTextStateResponse> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextStateResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        RichTextStateDto richTextStateDto = result.getResponseBody().getRichTextStateDto();
        assertThat(richTextStateDto.getFormat()).isEqualTo(RichTextFormat.CRDT);
        assertThat(richTextStateDto.getYjsState()).isEqualTo(EMPTY_DOC_STATE);
        assertThat(richTextStateDto.getYjsStateSeq()).isZero();
        assertThat(richTextStateDto.getHeadSeq()).isEqualTo(2L);
    }

    @Test
    void should_retrieve_updates_after_the_given_seq() {
        EntityExchangeResult<RichTextUpdatesResponse> allResult = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/updates?since=0", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextUpdatesResponse.class)
                .returnResult();
        EntityExchangeResult<RichTextUpdatesResponse> afterFirstResult = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/updates?since=1", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextUpdatesResponse.class)
                .returnResult();

        assertThat(allResult.getStatus()).isEqualTo(HttpStatus.OK);
        RichTextUpdatesDto allUpdates = allResult.getResponseBody().getRichTextUpdatesDto();
        assertThat(allUpdates.getHeadSeq()).isEqualTo(2L);
        assertThat(allUpdates.getUpdates()).containsExactly(FIRST_SEEDED_UPDATE, SECOND_SEEDED_UPDATE);
        assertThat(afterFirstResult.getResponseBody().getRichTextUpdatesDto().getUpdates()).containsExactly(SECOND_SEEDED_UPDATE);
    }

    @Test
    void should_append_real_note_update_and_record_a_version() {
        NoteCrdtResultDto edit = noteCrdtEngine.edit(List.of(EMPTY_DOC_STATE), "<p>Hello from the IT</p>", "Roadmap");
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        request.setUpdate(edit.getUpdate());
        request.setHtml(edit.getHtml());
        request.setTitle(edit.getTitle());

        EntityExchangeResult<RichTextAppendResponse> appendResult = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/updates", ROOT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(RichTextAppendResponse.class)
                .returnResult();
        EntityExchangeResult<RichTextUpdatesResponse> updatesResult = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/updates?since=0", ROOT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextUpdatesResponse.class)
                .returnResult();
        RichTextUpdatesDto richTextUpdatesDto = updatesResult.getResponseBody().getRichTextUpdatesDto();
        List<String> states = List.of(EMPTY_DOC_STATE, richTextUpdatesDto.getUpdates().getFirst());
        NoteContentDto noteContentDto = noteCrdtEngine.read(states);

        assertThat(appendResult.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(appendResult.getResponseBody().getRichTextAppendDto().getSeq()).isEqualTo(1L);
        assertThat(richTextUpdatesDto.getHeadSeq()).isEqualTo(1L);
        assertThat(richTextUpdatesDto.getUpdates()).containsExactly(edit.getUpdate());
        assertThat(noteContentDto.getHtml()).isEqualTo("<p>Hello from the IT</p>");
        assertThat(noteContentDto.getTitle()).isEqualTo("Roadmap");
        assertThat(jdbcTemplate.queryForObject(RICH_TEXT_VALUE_SQL, String.class, ROOT_RICH_TEXT_ID)).isEqualTo("<p>Hello from the IT</p>");
        assertThat(jdbcTemplate.queryForList(VERSION_TITLES_SQL, String.class, ROOT_RICH_TEXT_ID, MEMBER_ACCOUNT_ID)).containsExactly("Roadmap");
    }

    @Test
    void should_append_update_without_projection_and_keep_the_stored_html() {
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        request.setUpdate(MERGED_STATE);

        EntityExchangeResult<RichTextAppendResponse> appendResult = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/updates", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(RichTextAppendResponse.class)
                .returnResult();

        assertThat(appendResult.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(appendResult.getResponseBody().getRichTextAppendDto().getSeq()).isEqualTo(3L);
        assertThat(jdbcTemplate.queryForObject(RICH_TEXT_VALUE_SQL, String.class, SYNCED_RICH_TEXT_ID)).isEqualTo("<p>Synced body</p>");
        assertThat(jdbcTemplate.queryForObject(COUNT_VERSIONS_SQL, Long.class, SYNCED_RICH_TEXT_ID)).isZero();
    }

    @Test
    void should_refuse_append_on_legacy_rich_text() {
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        request.setUpdate(MERGED_STATE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/updates", LEGACY_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_append_when_update_is_blank() {
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        request.setUpdate("");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/updates", ROOT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_append_when_note_is_in_private_notebook_of_another_account() {
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        request.setUpdate(MERGED_STATE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/updates", PRIVATE_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_seed_legacy_rich_text_into_crdt_format() {
        SeedRichTextRequest request = new SeedRichTextRequest();
        request.setState(EMPTY_DOC_STATE);

        EntityExchangeResult<RichTextStateResponse> seedResult = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/seed", LEGACY_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(RichTextStateResponse.class)
                .returnResult();
        EntityExchangeResult<RichTextStateResponse> stateResult = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", LEGACY_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextStateResponse.class)
                .returnResult();

        assertThat(seedResult.getStatus()).isEqualTo(HttpStatus.OK);
        RichTextStateDto seededState = seedResult.getResponseBody().getRichTextStateDto();
        assertThat(seededState.getFormat()).isEqualTo(RichTextFormat.CRDT);
        assertThat(seededState.getYjsState()).isEqualTo(EMPTY_DOC_STATE);
        assertThat(seededState.getYjsStateSeq()).isZero();
        assertThat(seededState.getHeadSeq()).isZero();
        assertThat(stateResult.getResponseBody().getRichTextStateDto().getFormat()).isEqualTo(RichTextFormat.CRDT);
    }

    @Test
    void should_return_existing_state_when_seeding_rich_text_that_is_already_crdt() {
        SeedRichTextRequest request = new SeedRichTextRequest();
        request.setState(MERGED_STATE);

        EntityExchangeResult<RichTextStateResponse> seedResult = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/seed", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(RichTextStateResponse.class)
                .returnResult();

        assertThat(seedResult.getStatus()).isEqualTo(HttpStatus.OK);
        RichTextStateDto richTextStateDto = seedResult.getResponseBody().getRichTextStateDto();
        assertThat(richTextStateDto.getYjsState()).isEqualTo(EMPTY_DOC_STATE);
        assertThat(richTextStateDto.getHeadSeq()).isEqualTo(2L);
    }

    @Test
    void should_refuse_seed_when_state_is_blank() {
        SeedRichTextRequest request = new SeedRichTextRequest();
        request.setState(" ");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/seed", LEGACY_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_compact_updates_up_to_the_given_seq_on_snapshot() {
        SnapshotRichTextRequest request = new SnapshotRichTextRequest();
        request.setState(MERGED_STATE);
        request.setUpToSeq(1L);

        EntityExchangeResult<BaseResponse> snapshotResult = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/snapshot", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<RichTextStateResponse> stateResult = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextStateResponse.class)
                .returnResult();
        EntityExchangeResult<RichTextUpdatesResponse> updatesResult = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/updates?since=0", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextUpdatesResponse.class)
                .returnResult();

        assertThat(snapshotResult.getStatus()).isEqualTo(HttpStatus.OK);
        RichTextStateDto richTextStateDto = stateResult.getResponseBody().getRichTextStateDto();
        assertThat(richTextStateDto.getYjsState()).isEqualTo(MERGED_STATE);
        assertThat(richTextStateDto.getYjsStateSeq()).isEqualTo(1L);
        assertThat(richTextStateDto.getHeadSeq()).isEqualTo(2L);
        assertThat(updatesResult.getResponseBody().getRichTextUpdatesDto().getUpdates()).containsExactly(SECOND_SEEDED_UPDATE);
    }

    @Test
    void should_clamp_snapshot_to_the_head_seq() {
        SnapshotRichTextRequest request = new SnapshotRichTextRequest();
        request.setState(MERGED_STATE);
        request.setUpToSeq(99L);

        EntityExchangeResult<BaseResponse> snapshotResult = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/snapshot", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<RichTextUpdatesResponse> updatesResult = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/updates?since=0", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextUpdatesResponse.class)
                .returnResult();

        assertThat(snapshotResult.getStatus()).isEqualTo(HttpStatus.OK);
        RichTextUpdatesDto richTextUpdatesDto = updatesResult.getResponseBody().getRichTextUpdatesDto();
        assertThat(richTextUpdatesDto.getUpdates()).isEmpty();
        assertThat(richTextUpdatesDto.getHeadSeq()).isEqualTo(2L);
    }

    @Test
    void should_skip_stale_snapshot() {
        SnapshotRichTextRequest request = new SnapshotRichTextRequest();
        request.setState(MERGED_STATE);
        request.setUpToSeq(0L);

        EntityExchangeResult<BaseResponse> snapshotResult = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/snapshot", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<RichTextStateResponse> stateResult = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextStateResponse.class)
                .returnResult();

        assertThat(snapshotResult.getStatus()).isEqualTo(HttpStatus.OK);
        RichTextStateDto richTextStateDto = stateResult.getResponseBody().getRichTextStateDto();
        assertThat(richTextStateDto.getYjsState()).isEqualTo(EMPTY_DOC_STATE);
        assertThat(richTextStateDto.getYjsStateSeq()).isZero();
    }

    @Test
    void should_refuse_snapshot_on_legacy_rich_text() {
        SnapshotRichTextRequest request = new SnapshotRichTextRequest();
        request.setState(MERGED_STATE);
        request.setUpToSeq(1L);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/snapshot", LEGACY_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_snapshot_when_up_to_seq_is_missing() {
        SnapshotRichTextRequest request = new SnapshotRichTextRequest();
        request.setState(MERGED_STATE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/snapshot", SYNCED_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_state_when_note_is_in_private_notebook_of_another_account() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", PRIVATE_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_retrieve_state_of_own_draft() {
        EntityExchangeResult<RichTextStateResponse> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", MEMBER_DRAFT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextStateResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getRichTextStateDto().getYjsState()).isEqualTo(EMPTY_DOC_STATE);
    }

    @Test
    void should_append_update_to_own_draft() {
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        request.setUpdate(MERGED_STATE);

        EntityExchangeResult<RichTextAppendResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/updates", MEMBER_DRAFT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(RichTextAppendResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody().getRichTextAppendDto().getSeq()).isEqualTo(1L);
    }

    @Test
    void should_refuse_state_of_a_draft_of_another_account() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", OWNER_DRAFT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_state_of_a_member_draft_to_the_workspace_owner() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", MEMBER_DRAFT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_updates_of_a_draft_of_another_account() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/updates?since=0", OWNER_DRAFT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_append_to_a_draft_of_another_account() {
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        request.setUpdate(MERGED_STATE);
        request.setHtml("<p>Overwritten</p>");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/updates", OWNER_DRAFT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(jdbcTemplate.queryForObject(RICH_TEXT_VALUE_SQL, String.class, OWNER_DRAFT_RICH_TEXT_ID)).isEqualTo("<p>Owner draft body</p>");
    }

    @Test
    void should_refuse_seed_of_a_draft_of_another_account() {
        SeedRichTextRequest request = new SeedRichTextRequest();
        request.setState(MERGED_STATE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/seed", OWNER_DRAFT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_snapshot_of_a_draft_of_another_account() {
        SnapshotRichTextRequest request = new SnapshotRichTextRequest();
        request.setState(MERGED_STATE);
        request.setUpToSeq(1L);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(RICH_TEXT_BASE_URL + "/snapshot", OWNER_DRAFT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_state_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", ROOT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_state_when_rich_text_type_has_no_sync_access_rule() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", TASK_DETAIL_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_rich_text_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/updates", "it-rich-text-unknown")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_state_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(RICH_TEXT_BASE_URL + "/state", ROOT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
