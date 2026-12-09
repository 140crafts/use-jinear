package co.jinear.core.service.integration;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.dto.integration.IntegrationScopeDto;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.model.enumtype.integration.IntegrationScopeType;
import co.jinear.core.model.vo.integration.InitializeIntegrationVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class IntegrationHandleServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-id";
    private static final String RELATED_OBJECT_ID = "google-user-info-id";
    private static final String INTEGRATION_INFO_ID = "integration-info-id";
    private static final String NEW_INTEGRATION_INFO_ID = "new-integration-info-id";
    private static final IntegrationProvider PROVIDER = IntegrationProvider.GOOGLE;
    private static final IntegrationScopeType SCOPE = IntegrationScopeType.CALENDAR;

    @Mock
    private IntegrationInfoRetrieveService integrationInfoRetrieveService;
    @Mock
    private IntegrationInfoOperationService integrationInfoOperationService;
    @Mock
    private IntegrationScopeRetrieveService integrationScopeRetrieveService;
    @Mock
    private IntegrationScopeOperationService integrationScopeOperationService;

    private IntegrationHandleService integrationHandleService;

    @BeforeEach
    void setUp() {
        integrationHandleService = new IntegrationHandleService(
                integrationInfoRetrieveService,
                integrationInfoOperationService,
                integrationScopeRetrieveService,
                integrationScopeOperationService
        );
    }

    @Test
    void should_return_existing_integration_info_id_when_scope_already_exists() {
        IntegrationScopeDto integrationScopeDto = new IntegrationScopeDto();
        integrationScopeDto.setIntegrationInfoId(INTEGRATION_INFO_ID);
        when(integrationScopeRetrieveService.retrieveIntegrationWithScope(ACCOUNT_ID, PROVIDER, RELATED_OBJECT_ID, SCOPE)).thenReturn(Optional.of(integrationScopeDto));

        String result = integrationHandleService.initializeOrUpdateInfo(ACCOUNT_ID, PROVIDER, SCOPE, RELATED_OBJECT_ID);

        assertThat(result).isEqualTo(INTEGRATION_INFO_ID);
        verifyNoInteractions(integrationInfoRetrieveService, integrationInfoOperationService, integrationScopeOperationService);
    }

    @Test
    void should_add_scope_to_existing_integration_info_when_scope_is_missing() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        integrationInfoDto.setIntegrationInfoId(INTEGRATION_INFO_ID);
        when(integrationScopeRetrieveService.retrieveIntegrationWithScope(ACCOUNT_ID, PROVIDER, RELATED_OBJECT_ID, SCOPE)).thenReturn(Optional.empty());
        when(integrationInfoRetrieveService.retrieveIntegrationWithProvider(ACCOUNT_ID, PROVIDER, RELATED_OBJECT_ID)).thenReturn(Optional.of(integrationInfoDto));

        String result = integrationHandleService.initializeOrUpdateInfo(ACCOUNT_ID, PROVIDER, SCOPE, RELATED_OBJECT_ID);

        assertThat(result).isEqualTo(INTEGRATION_INFO_ID);
        verify(integrationScopeOperationService).initializeScope(INTEGRATION_INFO_ID, SCOPE);
        verify(integrationInfoOperationService, never()).initializeIntegration(any(InitializeIntegrationVo.class));
    }

    @Test
    void should_create_integration_info_and_scope_when_nothing_exists() {
        IntegrationInfoDto createdInfoDto = new IntegrationInfoDto();
        createdInfoDto.setIntegrationInfoId(NEW_INTEGRATION_INFO_ID);
        when(integrationScopeRetrieveService.retrieveIntegrationWithScope(ACCOUNT_ID, PROVIDER, RELATED_OBJECT_ID, SCOPE)).thenReturn(Optional.empty());
        when(integrationInfoRetrieveService.retrieveIntegrationWithProvider(ACCOUNT_ID, PROVIDER, RELATED_OBJECT_ID)).thenReturn(Optional.empty());
        when(integrationInfoOperationService.initializeIntegration(any(InitializeIntegrationVo.class))).thenReturn(createdInfoDto);

        String result = integrationHandleService.initializeOrUpdateInfo(ACCOUNT_ID, PROVIDER, SCOPE, RELATED_OBJECT_ID);

        ArgumentCaptor<InitializeIntegrationVo> voCaptor = ArgumentCaptor.forClass(InitializeIntegrationVo.class);
        verify(integrationInfoOperationService).initializeIntegration(voCaptor.capture());
        InitializeIntegrationVo initializeIntegrationVo = voCaptor.getValue();
        assertThat(result).isEqualTo(NEW_INTEGRATION_INFO_ID);
        assertThat(initializeIntegrationVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(initializeIntegrationVo.getProvider()).isEqualTo(PROVIDER);
        assertThat(initializeIntegrationVo.getRelatedObjectId()).isEqualTo(RELATED_OBJECT_ID);
        verify(integrationScopeOperationService).initializeScope(NEW_INTEGRATION_INFO_ID, SCOPE);
    }
}
