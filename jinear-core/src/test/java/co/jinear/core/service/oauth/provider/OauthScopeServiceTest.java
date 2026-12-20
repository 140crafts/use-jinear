package co.jinear.core.service.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OauthScopeServiceTest extends BaseTest {

    private static final String INVALID_GRANT = "oauth.error.invalid-grant";

    private final OauthScopeService oauthScopeService = new OauthScopeService();

    @Test
    void should_parse_known_scopes_in_order() {
        Set<String> scopes = oauthScopeService.parse("tasks:read notes:write offline_access");

        assertThat(scopes).containsExactly("tasks:read", "notes:write", "offline_access");
    }

    @Test
    void should_drop_unknown_scopes() {
        Set<String> scopes = oauthScopeService.parse("tasks:read admin:all TASKS:WRITE");

        assertThat(scopes).containsExactly("tasks:read");
    }

    @Test
    void should_ignore_extra_whitespace_and_duplicates() {
        Set<String> scopes = oauthScopeService.parse("  tasks:read   tasks:read\tnotes:read ");

        assertThat(scopes).containsExactly("tasks:read", "notes:read");
    }

    @Test
    void should_parse_a_missing_or_blank_scope_as_empty() {
        assertThat(oauthScopeService.parse(null)).isEmpty();
        assertThat(oauthScopeService.parse("")).isEmpty();
        assertThat(oauthScopeService.parse("   ")).isEmpty();
    }

    @Test
    void should_default_to_every_scope() {
        Set<String> scopes = oauthScopeService.defaultScopes();

        assertThat(scopes).containsExactly("workspace:read", "tasks:read", "tasks:write", "calendar:read", "notes:read", "notes:write", "files:read", "files:write", "offline_access");
    }

    @Test
    void should_format_scopes_as_a_space_separated_string() {
        String formatted = oauthScopeService.format(Set.of("tasks:read"));

        assertThat(formatted).isEqualTo("tasks:read");
        assertThat(oauthScopeService.format(Set.of())).isEmpty();
    }

    @Test
    void should_check_that_granted_scopes_cover_the_required_ones() {
        Set<String> granted = Set.of("tasks:read", "tasks:write");

        assertThat(oauthScopeService.grants(granted, Set.of("tasks:read"))).isTrue();
        assertThat(oauthScopeService.grants(granted, Set.of("tasks:read", "notes:read"))).isFalse();
        assertThat(oauthScopeService.grants(granted, Set.of())).isTrue();
    }

    @Test
    void should_keep_every_granted_scope_when_a_refresh_requests_none() {
        Set<String> effective = oauthScopeService.negotiateRefreshScopes(List.of("tasks:read", "tasks:write"), null);

        assertThat(effective).containsExactly("tasks:read", "tasks:write");
    }

    @Test
    void should_narrow_the_scopes_on_refresh() {
        Set<String> effective = oauthScopeService.negotiateRefreshScopes(List.of("tasks:read", "tasks:write"), "tasks:read");

        assertThat(effective).containsExactly("tasks:read");
    }

    @Test
    void should_refuse_widening_the_scopes_on_refresh() {
        assertThatThrownBy(() -> oauthScopeService.negotiateRefreshScopes(List.of("tasks:read"), "tasks:read notes:read"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_keep_every_granted_scope_when_a_refresh_requests_only_unknown_scopes() {
        Set<String> effective = oauthScopeService.negotiateRefreshScopes(List.of("tasks:read"), "admin:all");

        assertThat(effective).containsExactly("tasks:read");
    }
}
