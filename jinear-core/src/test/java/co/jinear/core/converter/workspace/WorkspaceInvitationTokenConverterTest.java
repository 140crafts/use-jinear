package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.vo.token.GenerateTokenVo;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceInvitationTokenConverterTest extends BaseTest {

    private static final String INVITATION_ID = "invitation-1";
    private static final long THIRTY_DAYS_IN_MILLIS = TimeUnit.DAYS.toMillis(30);

    private final WorkspaceInvitationTokenConverter converter = new WorkspaceInvitationTokenConverter();

    @Test
    void should_build_token_for_invitation_valid_for_thirty_days() {
        GenerateTokenVo result = converter.convert(INVITATION_ID);

        assertThat(result.getRelatedObject()).isEqualTo(INVITATION_ID);
        assertThat(result.getTokenType()).isEqualTo(TokenType.WORKSPACE_INVITATION);
        assertThat(result.getTtl()).isEqualTo(THIRTY_DAYS_IN_MILLIS);
        assertThat(result.getUniqueToken()).isNotBlank();
        assertThat(result.getCommonToken()).isNotBlank().matches("[a-z0-9]+");
    }

    @Test
    void should_build_a_different_token_on_every_call() {
        GenerateTokenVo first = converter.convert(INVITATION_ID);
        GenerateTokenVo second = converter.convert(INVITATION_ID);

        assertThat(first.getUniqueToken()).isNotEqualTo(second.getUniqueToken());
        assertThat(first.getCommonToken()).isNotEqualTo(second.getCommonToken());
    }
}
