package co.jinear.core.converter.vcs;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.request.vcs.VcsConnectionInitializeRequest;
import co.jinear.core.model.vo.vcs.VcsConnectionInitializeVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class VcsConnectionInitializeVoConverterTest extends BaseTest {

    private final VcsConnectionInitializeVoConverter vcsConnectionInitializeVoConverter = new VcsConnectionInitializeVoConverter();

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  ", "/"})
    void should_use_the_hosted_address_when_there_is_no_base_url(String baseUrl) {
        VcsConnectionInitializeVo vcsConnectionInitializeVo = vcsConnectionInitializeVoConverter.convert("workspace-1", buildRequest(baseUrl));

        assertThat(vcsConnectionInitializeVo.getBaseUrl()).isEqualTo("https://gitlab.com");
    }

    @Test
    void should_remove_spaces_and_trailing_slashes_and_hide_the_token_in_logs() {
        VcsConnectionInitializeRequest request = buildRequest(" https://example.com/gitlab// ");

        VcsConnectionInitializeVo vcsConnectionInitializeVo = vcsConnectionInitializeVoConverter.convert("workspace-1", request);

        assertThat(vcsConnectionInitializeVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(vcsConnectionInitializeVo.getBaseUrl()).isEqualTo("https://example.com/gitlab");
        assertThat(vcsConnectionInitializeVo.getAccessToken()).isEqualTo("glpat-secret");
        assertThat(vcsConnectionInitializeVo.toString()).doesNotContain("glpat-secret");
        assertThat(request.toString()).doesNotContain("glpat-secret");
    }

    private VcsConnectionInitializeRequest buildRequest(String baseUrl) {
        VcsConnectionInitializeRequest request = new VcsConnectionInitializeRequest();
        request.setProvider(VcsProvider.GITLAB);
        request.setBaseUrl(baseUrl);
        request.setAccessToken(" glpat-secret\n");
        return request;
    }
}
