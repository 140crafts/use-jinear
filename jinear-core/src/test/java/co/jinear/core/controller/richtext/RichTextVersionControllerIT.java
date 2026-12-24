package co.jinear.core.controller.richtext;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.controller.note.PageDtoResponse;
import co.jinear.core.model.dto.richtext.RichTextVersionDetailDto;
import co.jinear.core.model.dto.richtext.RichTextVersionDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.richtext.RichTextVersionResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/notebook_add.sql", "classpath:sql/note_add.sql", "classpath:sql/rich_text_version_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/rich_text_version_revert.sql", "classpath:sql/note_revert.sql", "classpath:sql/notebook_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class RichTextVersionControllerIT extends BaseIT {

    private static final String RICH_TEXT_VERSIONS_URL = "/v1/rich-text/{richTextId}/versions";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String ROOT_RICH_TEXT_ID = "it-rich-text-root";
    private static final String PRIVATE_RICH_TEXT_ID = "it-rich-text-private";
    private static final String OWNER_DRAFT_RICH_TEXT_ID = "it-rich-text-draft-owner";
    private static final String FIRST_VERSION_ID = "it-rich-text-version-first";
    private static final String SECOND_VERSION_ID = "it-rich-text-version-second";
    private static final String DELETED_VERSION_ID = "it-rich-text-version-deleted";
    private static final String PRIVATE_VERSION_ID = "it-rich-text-version-private";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final ParameterizedTypeReference<PageDtoResponse<RichTextVersionDto>> VERSION_PAGE = new ParameterizedTypeReference<>() {
    };

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_versions_of_note_body_newest_first_without_deleted_versions() {
        EntityExchangeResult<PageDtoResponse<RichTextVersionDto>> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL + "?page=0", ROOT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(VERSION_PAGE)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<RichTextVersionDto> versions = result.getResponseBody().getPageData().getContent();
        assertThat(versions)
                .extracting(RichTextVersionDto::getRichTextVersionId)
                .containsExactly(SECOND_VERSION_ID, FIRST_VERSION_ID);
        assertThat(versions.getFirst().getRichTextId()).isEqualTo(ROOT_RICH_TEXT_ID);
        assertThat(versions.getFirst().getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(versions.getFirst().getAccount().getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(result.getResponseBody().getPageData().isHasNext()).isFalse();
    }

    @Test
    void should_show_the_client_name_only_on_a_version_written_by_a_connected_client() {
        jdbcTemplate.update("INSERT INTO session_info (session_info_id, account_id, provider, client_name, idate) VALUES ('it-session-second', ?, 'OAUTH_CONNECTION', 'Claude', CURRENT_TIMESTAMP)", MEMBER_ACCOUNT_ID);

        EntityExchangeResult<PageDtoResponse<RichTextVersionDto>> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL + "?page=0", ROOT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(VERSION_PAGE)
                .returnResult();

        List<RichTextVersionDto> versions = result.getResponseBody().getPageData().getContent();
        assertThat(versions)
                .extracting(RichTextVersionDto::getViaClientName)
                .containsExactly("Claude", null);
    }

    @Test
    void should_retrieve_version_with_its_html_and_title() {
        EntityExchangeResult<RichTextVersionResponse> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL + "/{richTextVersionId}", ROOT_RICH_TEXT_ID, SECOND_VERSION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextVersionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        RichTextVersionDetailDto richTextVersionDetailDto = result.getResponseBody().getRichTextVersionDetailDto();
        assertThat(richTextVersionDetailDto.getRichTextVersionId()).isEqualTo(SECOND_VERSION_ID);
        assertThat(richTextVersionDetailDto.getRichTextId()).isEqualTo(ROOT_RICH_TEXT_ID);
        assertThat(richTextVersionDetailDto.getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(richTextVersionDetailDto.getHtml()).isEqualTo("<p>Second draft</p>");
        assertThat(richTextVersionDetailDto.getTitle()).isEqualTo("Roadmap v2");
    }

    @Test
    void should_return_not_found_when_version_belongs_to_another_rich_text() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL + "/{richTextVersionId}", ROOT_RICH_TEXT_ID, PRIVATE_VERSION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_version_is_deleted() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL + "/{richTextVersionId}", ROOT_RICH_TEXT_ID, DELETED_VERSION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_version_listing_when_note_is_in_private_notebook_of_another_account() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL, PRIVATE_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_version_retrieval_when_note_is_in_private_notebook_of_another_account() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL + "/{richTextVersionId}", PRIVATE_RICH_TEXT_ID, PRIVATE_VERSION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_version_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL, ROOT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_version_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL, ROOT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_versions_of_a_draft_of_another_account() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(RICH_TEXT_VERSIONS_URL + "?page=0", OWNER_DRAFT_RICH_TEXT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }
}
