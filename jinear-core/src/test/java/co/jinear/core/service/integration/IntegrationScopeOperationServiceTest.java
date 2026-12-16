package co.jinear.core.service.integration;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.integration.IntegrationScope;
import co.jinear.core.model.enumtype.integration.IntegrationScopeType;
import co.jinear.core.repository.IntegrationScopeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

class IntegrationScopeOperationServiceTest extends BaseTest {

    private static final String INTEGRATION_INFO_ID = "integration-info-id";

    @Mock
    private IntegrationScopeRepository integrationScopeRepository;

    private IntegrationScopeOperationService integrationScopeOperationService;

    @BeforeEach
    void setUp() {
        integrationScopeOperationService = new IntegrationScopeOperationService(integrationScopeRepository);
    }

    @Test
    void should_save_the_scope_for_the_integration_info() {
        integrationScopeOperationService.initializeScope(INTEGRATION_INFO_ID, IntegrationScopeType.CALENDAR);

        ArgumentCaptor<IntegrationScope> scopeCaptor = ArgumentCaptor.forClass(IntegrationScope.class);
        verify(integrationScopeRepository).save(scopeCaptor.capture());
        IntegrationScope integrationScope = scopeCaptor.getValue();
        assertThat(integrationScope.getIntegrationInfoId()).isEqualTo(INTEGRATION_INFO_ID);
        assertThat(integrationScope.getScope()).isEqualTo(IntegrationScopeType.CALENDAR);
    }
}
