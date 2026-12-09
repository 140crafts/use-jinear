package co.jinear.core.converter.integration;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.GoogleUserInfoToDtoConverter;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.entity.google.GoogleUserInfo;
import co.jinear.core.model.entity.integration.IntegrationInfo;
import co.jinear.core.model.entity.integration.IntegrationScope;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.model.enumtype.integration.IntegrationScopeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationInfoDtoConverterTest extends BaseTest {

    private IntegrationInfoDtoConverter integrationInfoDtoConverter;

    @BeforeEach
    void setUp() {
        GoogleUserInfoToDtoConverter googleUserInfoToDtoConverter = Mappers.getMapper(GoogleUserInfoToDtoConverter.class);
        integrationInfoDtoConverter = new IntegrationInfoDtoConverterImpl(googleUserInfoToDtoConverter);
    }

    @Test
    void should_map_fields_scope_types_and_google_user_info() {
        IntegrationScope calendarScope = new IntegrationScope();
        calendarScope.setScope(IntegrationScopeType.CALENDAR);
        GoogleUserInfo googleUserInfo = new GoogleUserInfo();
        googleUserInfo.setEmail("user@jinear.test");
        IntegrationInfo integrationInfo = new IntegrationInfo();
        integrationInfo.setIntegrationInfoId("integration-info-id");
        integrationInfo.setProvider(IntegrationProvider.GOOGLE);
        integrationInfo.setAccountId("account-id");
        integrationInfo.setRelatedObjectId("google-user-info-id");
        integrationInfo.setScopes(Set.of(calendarScope));
        integrationInfo.setGoogleUserInfo(googleUserInfo);

        IntegrationInfoDto result = integrationInfoDtoConverter.map(integrationInfo);

        assertThat(result.getIntegrationInfoId()).isEqualTo("integration-info-id");
        assertThat(result.getProvider()).isEqualTo(IntegrationProvider.GOOGLE);
        assertThat(result.getAccountId()).isEqualTo("account-id");
        assertThat(result.getRelatedObjectId()).isEqualTo("google-user-info-id");
        assertThat(result.getScopes()).containsExactly(IntegrationScopeType.CALENDAR);
        assertThat(result.getGoogleUserInfo().getEmail()).isEqualTo("user@jinear.test");
    }

    @Test
    void should_leave_scopes_empty_when_the_entity_has_no_scopes() {
        IntegrationInfo integrationInfo = new IntegrationInfo();
        integrationInfo.setIntegrationInfoId("integration-info-id");

        IntegrationInfoDto result = integrationInfoDtoConverter.map(integrationInfo);

        assertThat(result.getScopes()).isNull();
    }
}
