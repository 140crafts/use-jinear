package co.jinear.core.service.integration;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.integration.IntegrationScopeDtoConverter;
import co.jinear.core.model.dto.integration.IntegrationScopeDto;
import co.jinear.core.model.entity.integration.IntegrationScope;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.model.enumtype.integration.IntegrationScopeType;
import co.jinear.core.repository.IntegrationScopeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class IntegrationScopeRetrieveServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-id";
    private static final String RELATED_OBJECT_ID = "google-user-info-id";
    private static final IntegrationProvider PROVIDER = IntegrationProvider.GOOGLE;
    private static final IntegrationScopeType SCOPE = IntegrationScopeType.CALENDAR;

    @Mock
    private IntegrationScopeRepository integrationScopeRepository;
    @Mock
    private IntegrationScopeDtoConverter integrationScopeDtoConverter;

    private IntegrationScopeRetrieveService integrationScopeRetrieveService;

    @BeforeEach
    void setUp() {
        integrationScopeRetrieveService = new IntegrationScopeRetrieveService(integrationScopeRepository, integrationScopeDtoConverter);
    }

    @Test
    void should_return_the_scope_dto_when_the_account_has_the_scope() {
        IntegrationScope integrationScope = new IntegrationScope();
        IntegrationScopeDto dto = new IntegrationScopeDto();
        when(integrationScopeRepository.findByIntegrationInfo_AccountIdAndIntegrationInfo_ProviderAndIntegrationInfo_RelatedObjectIdAndIntegrationInfo_PassiveIdIsNullAndScopeAndPassiveIdIsNull(ACCOUNT_ID, PROVIDER, RELATED_OBJECT_ID, SCOPE)).thenReturn(Optional.of(integrationScope));
        when(integrationScopeDtoConverter.map(integrationScope)).thenReturn(dto);

        Optional<IntegrationScopeDto> result = integrationScopeRetrieveService.retrieveIntegrationWithScope(ACCOUNT_ID, PROVIDER, RELATED_OBJECT_ID, SCOPE);

        assertThat(result).containsSame(dto);
    }

    @Test
    void should_return_empty_when_the_account_does_not_have_the_scope() {
        when(integrationScopeRepository.findByIntegrationInfo_AccountIdAndIntegrationInfo_ProviderAndIntegrationInfo_RelatedObjectIdAndIntegrationInfo_PassiveIdIsNullAndScopeAndPassiveIdIsNull(ACCOUNT_ID, PROVIDER, RELATED_OBJECT_ID, SCOPE)).thenReturn(Optional.empty());

        Optional<IntegrationScopeDto> result = integrationScopeRetrieveService.retrieveIntegrationWithScope(ACCOUNT_ID, PROVIDER, RELATED_OBJECT_ID, SCOPE);

        assertThat(result).isEmpty();
    }
}
