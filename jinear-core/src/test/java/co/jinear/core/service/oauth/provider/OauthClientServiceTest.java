package co.jinear.core.service.oauth.provider;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.oauth.OauthDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.oauth.OauthClientDto;
import co.jinear.core.model.entity.oauth.OauthClient;
import co.jinear.core.model.enumtype.oauth.OauthClientRegistrationType;
import co.jinear.core.model.vo.oauth.OauthClientMetadataVo;
import co.jinear.core.repository.oauth.OauthClientRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OauthClientServiceTest extends BaseTest {

    private static final String CLIENT_ID = "client-1";
    private static final String CIMD_CLIENT_ID = "https://claude.ai/client.json";
    private static final String INVALID_CLIENT = "oauth.error.invalid-client";
    private static final String INVALID_REDIRECT_URI = "oauth.error.invalid-redirect-uri";

    @Mock
    private OauthClientRepository oauthClientRepository;
    @Mock
    private CimdResolver cimdResolver;
    @Mock
    private PassiveService passiveService;
    @Mock
    private OauthDtoConverter oauthDtoConverter;

    private OauthProperties oauthProperties;
    private OauthClientService oauthClientService;

    @BeforeEach
    void setUp() {
        oauthProperties = new OauthProperties();
        oauthProperties.setDcrEnabled(Boolean.TRUE);
        oauthClientService = new OauthClientService(
                oauthClientRepository,
                cimdResolver,
                oauthProperties,
                passiveService,
                oauthDtoConverter
        );
    }

    @Test
    void should_resolve_a_stored_client_into_metadata() {
        OauthClient stored = buildStoredClient();
        when(cimdResolver.looksLikeCimdClientId(CLIENT_ID)).thenReturn(false);
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(Optional.of(stored));

        OauthClientMetadataVo metadata = oauthClientService.resolveForAuthorization(CLIENT_ID);

        assertThat(metadata.getClientId()).isEqualTo(CLIENT_ID);
        assertThat(metadata.getClientName()).isEqualTo("Claude");
        assertThat(metadata.getClientUri()).isEqualTo("https://claude.ai");
        assertThat(metadata.getLogoUri()).isEqualTo("https://claude.ai/logo.png");
        assertThat(metadata.getPolicyUri()).isEqualTo("https://claude.ai/policy");
        assertThat(metadata.getTosUri()).isEqualTo("https://claude.ai/tos");
        assertThat(metadata.getRedirectUris()).containsExactly("https://claude.ai/cb", "http://localhost/cb");
        assertThat(metadata.getGrantTypes()).containsExactly("authorization_code", "refresh_token");
        assertThat(metadata.getTokenEndpointAuthMethod()).isEqualTo("none");
        assertThat(metadata.getSoftwareId()).isEqualTo("software-1");
        assertThat(metadata.getSoftwareVersion()).isEqualTo("1.0");
    }

    @Test
    void should_refuse_an_unknown_client() {
        when(cimdResolver.looksLikeCimdClientId(CLIENT_ID)).thenReturn(false);
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthClientService.resolveForAuthorization(CLIENT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_return_empty_lists_for_a_stored_client_without_redirects_and_grants() {
        OauthClient stored = new OauthClient();
        stored.setClientId(CLIENT_ID);
        when(cimdResolver.looksLikeCimdClientId(CLIENT_ID)).thenReturn(false);
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(Optional.of(stored));

        OauthClientMetadataVo metadata = oauthClientService.resolveForAuthorization(CLIENT_ID);

        assertThat(metadata.getRedirectUris()).isEmpty();
        assertThat(metadata.getGrantTypes()).isEmpty();
    }

    @Test
    void should_resolve_a_metadata_document_client_and_store_it() {
        OauthClientMetadataVo resolved = buildMetadata(CIMD_CLIENT_ID);
        when(cimdResolver.looksLikeCimdClientId(CIMD_CLIENT_ID)).thenReturn(true);
        when(cimdResolver.resolve(CIMD_CLIENT_ID)).thenReturn(resolved);
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CIMD_CLIENT_ID)).thenReturn(Optional.empty());

        OauthClientMetadataVo metadata = oauthClientService.resolveForAuthorization(CIMD_CLIENT_ID);

        assertThat(metadata).isSameAs(resolved);
        ArgumentCaptor<OauthClient> captor = ArgumentCaptor.forClass(OauthClient.class);
        verify(oauthClientRepository).save(captor.capture());
        OauthClient saved = captor.getValue();
        assertThat(saved.getClientId()).isEqualTo(CIMD_CLIENT_ID);
        assertThat(saved.getClientName()).isEqualTo("Claude");
        assertThat(saved.getRedirectUris()).isEqualTo("https://claude.ai/cb\nhttp://localhost/cb");
        assertThat(saved.getGrantTypes()).isEqualTo("authorization_code refresh_token");
        assertThat(saved.getTokenEndpointAuthMethod()).isEqualTo("none");
        assertThat(saved.getRegistrationType()).isEqualTo(OauthClientRegistrationType.CIMD);
        assertThat(saved.getClientIdIssuedAt()).isNotNull();
    }

    @Test
    void should_update_a_known_metadata_document_client_and_keep_its_issue_date() {
        OauthClientMetadataVo resolved = buildMetadata(CIMD_CLIENT_ID);
        resolved.setClientName("Claude renamed");
        resolved.setGrantTypes(null);
        OauthClient existing = new OauthClient();
        existing.setClientId(CIMD_CLIENT_ID);
        Date issuedAt = DateHelper.substractDays(DateHelper.now(), 3);
        existing.setClientIdIssuedAt(issuedAt);
        when(cimdResolver.looksLikeCimdClientId(CIMD_CLIENT_ID)).thenReturn(true);
        when(cimdResolver.resolve(CIMD_CLIENT_ID)).thenReturn(resolved);
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CIMD_CLIENT_ID)).thenReturn(Optional.of(existing));

        oauthClientService.resolveForAuthorization(CIMD_CLIENT_ID);

        verify(oauthClientRepository).save(existing);
        assertThat(existing.getClientName()).isEqualTo("Claude renamed");
        assertThat(existing.getClientIdIssuedAt()).isEqualTo(issuedAt);
        assertThat(existing.getGrantTypes()).isEqualTo("authorization_code refresh_token");
    }

    @Test
    void should_show_the_host_of_a_metadata_document_client_as_its_display_name() {
        when(cimdResolver.looksLikeCimdClientId(CIMD_CLIENT_ID)).thenReturn(true);

        String displayName = oauthClientService.displayNameFor(CIMD_CLIENT_ID);

        assertThat(displayName).isEqualTo("claude.ai");
    }

    @Test
    void should_show_the_stored_name_of_a_registered_client() {
        OauthClient stored = buildStoredClient();
        when(cimdResolver.looksLikeCimdClientId(CLIENT_ID)).thenReturn(false);
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(Optional.of(stored));

        String displayName = oauthClientService.displayNameFor(CLIENT_ID);

        assertThat(displayName).isEqualTo("Claude");
    }

    @Test
    void should_fall_back_to_the_client_id_when_the_name_is_blank() {
        OauthClient stored = new OauthClient();
        stored.setClientName("  ");
        when(cimdResolver.looksLikeCimdClientId(CLIENT_ID)).thenReturn(false);
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(Optional.of(stored));

        String displayName = oauthClientService.displayNameFor(CLIENT_ID);

        assertThat(displayName).isEqualTo(CLIENT_ID);
    }

    @Test
    void should_fall_back_to_the_client_id_for_an_unknown_client() {
        when(cimdResolver.looksLikeCimdClientId(CLIENT_ID)).thenReturn(false);
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(Optional.empty());

        String displayName = oauthClientService.displayNameFor(CLIENT_ID);

        assertThat(displayName).isEqualTo(CLIENT_ID);
    }

    @Test
    void should_return_the_uri_itself_when_the_host_cannot_be_read() {
        assertThat(oauthClientService.hostOf("https://claude.ai/x")).isEqualTo("claude.ai");
        assertThat(oauthClientService.hostOf("not a uri")).isEqualTo("not a uri");
    }

    @Test
    void should_register_a_dynamic_client() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setSoftwareId("software-1");
        request.setSoftwareVersion("1.0");
        when(oauthClientRepository.save(any(OauthClient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OauthClientMetadataVo registered = oauthClientService.registerDynamicClient(request);

        ArgumentCaptor<OauthClient> captor = ArgumentCaptor.forClass(OauthClient.class);
        verify(oauthClientRepository).save(captor.capture());
        OauthClient saved = captor.getValue();
        assertThat(saved.getClientId()).isNotBlank();
        assertThat(saved.getClientName()).isEqualTo("Claude");
        assertThat(saved.getClientUri()).isEqualTo("https://claude.ai");
        assertThat(saved.getRedirectUris()).isEqualTo("https://claude.ai/cb\nhttp://localhost/cb");
        assertThat(saved.getGrantTypes()).isEqualTo("authorization_code refresh_token");
        assertThat(saved.getTokenEndpointAuthMethod()).isEqualTo("none");
        assertThat(saved.getRegistrationType()).isEqualTo(OauthClientRegistrationType.DCR);
        assertThat(saved.getSoftwareId()).isEqualTo("software-1");
        assertThat(saved.getSoftwareVersion()).isEqualTo("1.0");
        assertThat(saved.getClientIdIssuedAt()).isNotNull();
        assertThat(registered.getClientId()).isEqualTo(saved.getClientId());
        assertThat(registered.getRedirectUris()).containsExactly("https://claude.ai/cb", "http://localhost/cb");
    }

    @Test
    void should_default_the_grant_types_of_a_dynamic_client_when_none_are_requested() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setGrantTypes(List.of());
        when(oauthClientRepository.save(any(OauthClient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OauthClientMetadataVo registered = oauthClientService.registerDynamicClient(request);

        assertThat(registered.getGrantTypes()).containsExactly("authorization_code", "refresh_token");
    }

    @Test
    void should_keep_the_requested_grant_types_of_a_dynamic_client() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setGrantTypes(List.of("authorization_code"));
        when(oauthClientRepository.save(any(OauthClient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OauthClientMetadataVo registered = oauthClientService.registerDynamicClient(request);

        assertThat(registered.getGrantTypes()).containsExactly("authorization_code");
    }

    @Test
    void should_refuse_registration_when_dynamic_registration_is_turned_off() {
        oauthProperties.setDcrEnabled(Boolean.FALSE);

        assertThatThrownBy(() -> oauthClientService.registerDynamicClient(buildMetadata(null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.registration-disabled");
        verify(oauthClientRepository, never()).save(any(OauthClient.class));
    }

    @Test
    void should_refuse_registration_without_redirect_uris() {
        OauthClientMetadataVo missing = buildMetadata(null);
        missing.setRedirectUris(null);
        OauthClientMetadataVo empty = buildMetadata(null);
        empty.setRedirectUris(List.of());

        assertThatThrownBy(() -> oauthClientService.registerDynamicClient(missing))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_REDIRECT_URI);
        assertThatThrownBy(() -> oauthClientService.registerDynamicClient(empty))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_REDIRECT_URI);
    }

    @Test
    void should_refuse_registration_with_a_plain_http_redirect_on_a_public_host() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setRedirectUris(List.of("http://claude.ai/cb"));

        assertThatThrownBy(() -> oauthClientService.registerDynamicClient(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_REDIRECT_URI);
    }

    @Test
    void should_refuse_registration_with_a_custom_scheme_redirect() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setRedirectUris(List.of("myapp://callback"));

        assertThatThrownBy(() -> oauthClientService.registerDynamicClient(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_REDIRECT_URI);
    }

    @Test
    void should_refuse_registration_with_a_redirect_fragment() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setRedirectUris(List.of("https://claude.ai/cb#section"));

        assertThatThrownBy(() -> oauthClientService.registerDynamicClient(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_REDIRECT_URI);
    }

    @Test
    void should_refuse_registration_with_a_redirect_that_is_not_a_uri() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setRedirectUris(List.of("not a uri"));

        assertThatThrownBy(() -> oauthClientService.registerDynamicClient(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_REDIRECT_URI);
    }

    @Test
    void should_refuse_the_whole_registration_when_one_redirect_is_unusable() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setRedirectUris(List.of("https://claude.ai/cb", "http://claude.ai/cb"));

        assertThatThrownBy(() -> oauthClientService.registerDynamicClient(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_REDIRECT_URI);
        verify(oauthClientRepository, never()).save(any(OauthClient.class));
    }

    @Test
    void should_accept_every_loopback_host_over_plain_http() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setRedirectUris(List.of("http://127.0.0.1/cb", "http://localhost/cb"));
        when(oauthClientRepository.save(any(OauthClient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OauthClientMetadataVo registered = oauthClientService.registerDynamicClient(request);

        assertThat(registered.getRedirectUris()).hasSize(2);
    }

    @Test
    @Disabled("JIN-634")
    void should_accept_an_ipv6_loopback_redirect_over_plain_http() {
        OauthClientMetadataVo request = buildMetadata(null);
        request.setRedirectUris(List.of("http://[::1]:8080/cb"));
        when(oauthClientRepository.save(any(OauthClient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OauthClientMetadataVo registered = oauthClientService.registerDynamicClient(request);

        assertThat(registered.getRedirectUris()).containsExactly("http://[::1]:8080/cb");
    }

    @Test
    void should_list_clients_newest_first_as_dtos() {
        OauthClient stored = buildStoredClient();
        OauthClientDto clientDto = new OauthClientDto();
        Pageable pageable = PageRequest.of(0, 100);
        when(oauthClientRepository.findAllByPassiveIdIsNullOrderByCreatedDateDesc(pageable)).thenReturn(new PageImpl<>(List.of(stored), pageable, 1));
        when(oauthDtoConverter.convert(stored)).thenReturn(clientDto);

        Page<OauthClientDto> page = oauthClientService.listClients(pageable);

        assertThat(page.getContent()).containsExactly(clientDto);
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void should_purge_the_unused_dynamic_clients_registered_before_the_cutoff() {
        Date cutoff = DateHelper.now();
        when(oauthClientRepository.deleteUnusedRegisteredBefore(OauthClientRegistrationType.DCR, cutoff)).thenReturn(2);

        int purged = oauthClientService.purgeUnusedDynamicClientsBefore(cutoff);

        assertThat(purged).isEqualTo(2);
    }

    @Test
    void should_revoke_a_client_with_a_passive_record() {
        OauthClient stored = buildStoredClient();
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(Optional.of(stored));
        when(passiveService.createUserActionPassive()).thenReturn("passive-1");

        oauthClientService.revokeClient(CLIENT_ID);

        assertThat(stored.getPassiveId()).isEqualTo("passive-1");
        verify(oauthClientRepository).save(stored);
    }

    @Test
    void should_refuse_revoking_an_unknown_client() {
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthClientService.revokeClient(CLIENT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
        verify(oauthClientRepository, never()).save(any(OauthClient.class));
    }

    @Test
    void should_return_the_redirect_uris_of_the_metadata_or_an_empty_list() {
        OauthClientMetadataVo withRedirects = buildMetadata(CLIENT_ID);
        OauthClientMetadataVo withoutRedirects = new OauthClientMetadataVo();

        assertThat(oauthClientService.redirectUrisOf(withRedirects)).containsExactly("https://claude.ai/cb", "http://localhost/cb");
        assertThat(oauthClientService.redirectUrisOf(withoutRedirects)).isEmpty();
    }

    @Test
    void should_retrieve_a_client_optionally() {
        OauthClient stored = buildStoredClient();
        when(oauthClientRepository.findByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(Optional.of(stored));

        Optional<OauthClient> retrieved = oauthClientService.retrieveOptional(CLIENT_ID);

        assertThat(retrieved).containsSame(stored);
    }

    private OauthClient buildStoredClient() {
        OauthClient client = new OauthClient();
        client.setClientId(CLIENT_ID);
        client.setClientName("Claude");
        client.setClientUri("https://claude.ai");
        client.setLogoUri("https://claude.ai/logo.png");
        client.setPolicyUri("https://claude.ai/policy");
        client.setTosUri("https://claude.ai/tos");
        client.setRedirectUris("https://claude.ai/cb\n  http://localhost/cb \n\n");
        client.setGrantTypes("authorization_code  refresh_token");
        client.setTokenEndpointAuthMethod("none");
        client.setSoftwareId("software-1");
        client.setSoftwareVersion("1.0");
        return client;
    }

    private OauthClientMetadataVo buildMetadata(String clientId) {
        OauthClientMetadataVo metadata = new OauthClientMetadataVo();
        metadata.setClientId(clientId);
        metadata.setClientName("Claude");
        metadata.setClientUri("https://claude.ai");
        metadata.setRedirectUris(List.of("https://claude.ai/cb", "http://localhost/cb"));
        return metadata;
    }
}
