package co.jinear.core.manager.management;

import co.jinear.core.config.properties.TelemetryProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.management.InstanceInfoDto;
import co.jinear.core.model.dto.management.InstanceStatusDto;
import co.jinear.core.model.response.management.InstanceInfoResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.management.InstanceInfoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class InstanceInfoRetrieveManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final ZonedDateTime LAST_CHECK_DATE = ZonedDateTime.parse("2026-01-01T10:00:00Z");

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private InstanceInfoService instanceInfoService;

    private TelemetryProperties telemetryProperties;
    private InstanceInfoRetrieveManager instanceInfoRetrieveManager;

    @BeforeEach
    void setUp() {
        telemetryProperties = new TelemetryProperties();
        telemetryProperties.setVersion("v0.1.100");
        telemetryProperties.setUpdateCheckEnabled(Boolean.TRUE);
        telemetryProperties.setUsageReportEnabled(Boolean.TRUE);
        instanceInfoRetrieveManager = new InstanceInfoRetrieveManager(sessionInfoService, instanceInfoService, telemetryProperties);
    }

    @Test
    void should_report_an_update_when_the_latest_known_version_is_newer() {
        givenInstanceInfo("v0.1.200");

        InstanceInfoResponse response = instanceInfoRetrieveManager.retrieve();

        InstanceStatusDto status = response.getInstanceStatusDto();
        assertThat(status.getVersion()).isEqualTo("v0.1.100");
        assertThat(status.getLatestVersion()).isEqualTo("v0.1.200");
        assertThat(status.getUpdateAvailable()).isTrue();
        assertThat(status.getUpdateCheckEnabled()).isTrue();
        assertThat(status.getUsageReportEnabled()).isTrue();
        assertThat(status.getLastCheckDate()).isEqualTo(LAST_CHECK_DATE);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, instanceInfoService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(instanceInfoService).retrieve();
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_report_no_update_when_the_latest_known_version_is_the_running_version() {
        givenInstanceInfo("v0.1.100");

        InstanceInfoResponse response = instanceInfoRetrieveManager.retrieve();

        assertThat(response.getInstanceStatusDto().getUpdateAvailable()).isFalse();
    }

    @Test
    void should_report_no_update_when_the_running_version_is_a_branch_build() {
        telemetryProperties.setVersion("ab5df1ab");
        givenInstanceInfo("v0.1.200");

        InstanceInfoResponse response = instanceInfoRetrieveManager.retrieve();

        assertThat(response.getInstanceStatusDto().getUpdateAvailable()).isFalse();
    }

    @Test
    void should_report_no_update_when_no_latest_version_is_known() {
        givenInstanceInfo(null);

        InstanceInfoResponse response = instanceInfoRetrieveManager.retrieve();

        assertThat(response.getInstanceStatusDto().getUpdateAvailable()).isFalse();
        assertThat(response.getInstanceStatusDto().getLatestVersion()).isNull();
    }

    @Test
    void should_report_disabled_tiers_when_they_are_off() {
        telemetryProperties.setUpdateCheckEnabled(Boolean.FALSE);
        telemetryProperties.setUsageReportEnabled(null);
        givenInstanceInfo("v0.1.100");

        InstanceInfoResponse response = instanceInfoRetrieveManager.retrieve();

        assertThat(response.getInstanceStatusDto().getUpdateCheckEnabled()).isFalse();
        assertThat(response.getInstanceStatusDto().getUsageReportEnabled()).isFalse();
    }

    @Test
    void should_report_disabled_tiers_when_do_not_track_is_requested() {
        telemetryProperties.setDoNotTrack("true");
        givenInstanceInfo("v0.1.100");

        InstanceInfoResponse response = instanceInfoRetrieveManager.retrieve();

        assertThat(response.getInstanceStatusDto().getUpdateCheckEnabled()).isFalse();
        assertThat(response.getInstanceStatusDto().getUsageReportEnabled()).isFalse();
    }

    private void givenInstanceInfo(String latestKnownVersion) {
        InstanceInfoDto instanceInfoDto = new InstanceInfoDto();
        instanceInfoDto.setLatestKnownVersion(latestKnownVersion);
        instanceInfoDto.setLastCheckDate(LAST_CHECK_DATE);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(instanceInfoService.retrieve()).thenReturn(instanceInfoDto);
    }
}
