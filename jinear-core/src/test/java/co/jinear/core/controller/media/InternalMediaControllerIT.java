package co.jinear.core.controller.media;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.request.media.InternalBatchMediaRetrieveRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/material_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/material_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class InternalMediaControllerIT extends BaseIT {

    private static final String INTERNAL_MEDIA_URL = "/v1/internal/media";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String REPORT_MEDIA_ID = "it-media-report";
    private static final String REPORT_FILE_ID = "it-material-report";

    @Test
    void should_refuse_media_retrieval_for_user_session_as_unauthorized() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(INTERNAL_MEDIA_URL + "/{mediaId}?relatedObjectId={relatedObjectId}", REPORT_MEDIA_ID, REPORT_FILE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_media_deletion_for_admin_session_as_unauthorized() {
        EntityExchangeResult<Void> result = restTestClient.delete()
                .uri(INTERNAL_MEDIA_URL + "/{mediaId}?responsibleAccountId={accountId}", REPORT_MEDIA_ID, OWNER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_batch_media_retrieval_without_session() {
        InternalBatchMediaRetrieveRequest request = new InternalBatchMediaRetrieveRequest();
        request.setRelatedObjectIds(Set.of(REPORT_FILE_ID));
        request.setFileTypes(List.of(FileType.MATERIAL_MEDIA));

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(INTERNAL_MEDIA_URL + "/batch")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
