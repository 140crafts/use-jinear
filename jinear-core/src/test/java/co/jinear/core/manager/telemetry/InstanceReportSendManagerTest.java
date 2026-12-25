package co.jinear.core.manager.telemetry;

import co.jinear.core.config.properties.FileStorageProperties;
import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.config.properties.MailProperties;
import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.config.properties.NotificationProperties;
import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.config.properties.TelemetryProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.management.InstanceInfoDto;
import co.jinear.core.model.dto.telemetry.InstanceReportResultDto;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.model.request.telemetry.InstanceReportRequest;
import co.jinear.core.model.request.telemetry.InstanceUsageReportRequest;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.management.InstanceFlagService;
import co.jinear.core.service.management.InstanceInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.telemetry.TelemetryApiClient;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InstanceReportSendManagerTest extends BaseTest {

    private static final String INSTANCE_ID = "0d7c7a4e-3b1f-4c2a-9e55-6f1b2a3c4d5e";
    private static final String RELEASE_VERSION = "v0.1.1681";
    private static final String LATEST_VERSION = "v0.1.1690";

    @Mock
    private InstanceInfoService instanceInfoService;
    @Mock
    private InstanceFlagService instanceFlagService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TelemetryApiClient telemetryApiClient;

    private TelemetryProperties telemetryProperties;
    private McpProperties mcpProperties;
    private OauthProperties oauthProperties;
    private NotificationProperties notificationProperties;
    private MailProperties mailProperties;
    private GenericJinearProperties genericJinearProperties;
    private InstanceReportSendManager instanceReportSendManager;

    @BeforeEach
    void setUp() {
        telemetryProperties = new TelemetryProperties();
        telemetryProperties.setVersion(RELEASE_VERSION);
        telemetryProperties.setUpdateCheckEnabled(Boolean.TRUE);
        telemetryProperties.setUsageReportEnabled(Boolean.FALSE);

        FileStorageProperties fileStorageProperties = new FileStorageProperties();
        fileStorageProperties.setActiveFileStorageType(MediaFileProviderType.MINIO);
        mailProperties = new MailProperties();
        mailProperties.setMailHost("localhost");
        mcpProperties = new McpProperties();
        oauthProperties = new OauthProperties();
        notificationProperties = new NotificationProperties();
        genericJinearProperties = new GenericJinearProperties();

        instanceReportSendManager = new InstanceReportSendManager(
                telemetryProperties,
                mcpProperties,
                oauthProperties,
                notificationProperties,
                fileStorageProperties,
                mailProperties,
                genericJinearProperties,
                instanceInfoService,
                instanceFlagService,
                accountRetrieveService,
                workspaceRetrieveService,
                projectRetrieveService,
                taskRetrieveService,
                telemetryApiClient
        );
    }

    @Test
    void should_send_nothing_when_do_not_track_is_set_to_one() {
        telemetryProperties.setDoNotTrack("1");

        instanceReportSendManager.sendReport();

        verifyNoInteractions(telemetryApiClient, instanceInfoService);
    }

    @Test
    void should_send_nothing_when_do_not_track_is_set_to_true() {
        telemetryProperties.setDoNotTrack("TRUE");

        instanceReportSendManager.sendReport();

        verifyNoInteractions(telemetryApiClient, instanceInfoService);
    }

    @Test
    void should_send_nothing_when_both_tiers_are_off() {
        telemetryProperties.setUpdateCheckEnabled(Boolean.FALSE);

        instanceReportSendManager.sendReport();

        verifyNoInteractions(telemetryApiClient, instanceInfoService);
    }

    @Test
    void should_send_nothing_from_a_branch_build() {
        telemetryProperties.setVersion("ab5df1ab");

        instanceReportSendManager.sendReport();

        verifyNoInteractions(telemetryApiClient, instanceInfoService);
    }

    @Test
    void should_send_only_the_id_and_version_when_the_usage_report_is_off() {
        givenInstanceInfo();
        givenReportResult(LATEST_VERSION);

        instanceReportSendManager.sendReport();

        InstanceReportRequest sent = captureSent();
        assertThat(sent.getInstanceId()).isEqualTo(INSTANCE_ID);
        assertThat(sent.getVersion()).isEqualTo(RELEASE_VERSION);
        assertThat(sent.getUsage()).isNull();
        verify(instanceInfoService).recordCheck(LATEST_VERSION);
        verifyNoInteractions(instanceFlagService, accountRetrieveService, workspaceRetrieveService, projectRetrieveService, taskRetrieveService);
    }

    @Test
    void should_record_check_without_latest_version_when_the_receiver_answers_nothing() {
        givenInstanceInfo();
        when(telemetryApiClient.sendReport(any(InstanceReportRequest.class))).thenReturn(Optional.empty());

        instanceReportSendManager.sendReport();

        verify(instanceInfoService).recordCheck(null);
    }

    @Test
    void should_send_bucketed_usage_when_the_usage_report_is_on() {
        telemetryProperties.setUpdateCheckEnabled(Boolean.FALSE);
        telemetryProperties.setUsageReportEnabled(Boolean.TRUE);
        givenInstanceInfo();
        givenReportResult(LATEST_VERSION);
        givenUsageSources();

        instanceReportSendManager.sendReport();

        InstanceUsageReportRequest usage = captureSent().getUsage();
        assertThat(usage).isNotNull();
        assertThat(usage.getStorageProvider()).isEqualTo(MediaFileProviderType.MINIO);
        assertThat(usage.getEnabledInstanceFlags()).isEqualTo(List.of(InstanceFlagType.MCP_SERVER));
        assertThat(usage.getMailConfigured()).isFalse();
        assertThat(usage.getAccounts()).isEqualTo(SizeBucket.TWO_TO_FIVE);
        assertThat(usage.getWorkspaces()).isEqualTo(SizeBucket.ONE);
        assertThat(usage.getProjects()).isEqualTo(SizeBucket.TWENTY_SIX_TO_HUNDRED);
        assertThat(usage.getTasksCreatedLast30Days()).isEqualTo(SizeBucket.ZERO);
        assertThat(usage.getJavaVersion()).isNotBlank();
        assertThat(usage.getPostgresVersion()).isEqualTo("16");
        assertThat(usage.getOsArch()).isEqualTo(System.getProperty("os.arch"));
    }

    @Test
    void should_report_feature_switches_as_enabled_when_properties_are_on() {
        telemetryProperties.setUpdateCheckEnabled(Boolean.FALSE);
        telemetryProperties.setUsageReportEnabled(Boolean.TRUE);
        mcpProperties.setEnabled(Boolean.TRUE);
        oauthProperties.setEnabled(Boolean.TRUE);
        notificationProperties.setFirebaseEnabled(Boolean.TRUE);
        genericJinearProperties.setManagementEnabled(Boolean.TRUE);
        mailProperties.setMailHost("smtp.mailer.test");
        mailProperties.setMailUserName("sender");
        givenInstanceInfo();
        givenReportResult(LATEST_VERSION);
        givenUsageSources();

        instanceReportSendManager.sendReport();

        InstanceUsageReportRequest usage = captureSent().getUsage();
        assertThat(usage.getMcpEnabled()).isTrue();
        assertThat(usage.getOauthEnabled()).isTrue();
        assertThat(usage.getPushNotificationsEnabled()).isTrue();
        assertThat(usage.getManagementEnabled()).isTrue();
        assertThat(usage.getMailConfigured()).isTrue();
    }

    @Test
    void should_report_feature_switches_as_disabled_when_properties_are_off() {
        telemetryProperties.setUpdateCheckEnabled(Boolean.FALSE);
        telemetryProperties.setUsageReportEnabled(Boolean.TRUE);
        givenInstanceInfo();
        givenReportResult(LATEST_VERSION);
        givenUsageSources();

        instanceReportSendManager.sendReport();

        InstanceUsageReportRequest usage = captureSent().getUsage();
        assertThat(usage.getMcpEnabled()).isFalse();
        assertThat(usage.getOauthEnabled()).isFalse();
        assertThat(usage.getPushNotificationsEnabled()).isFalse();
        assertThat(usage.getManagementEnabled()).isFalse();
    }

    private void givenInstanceInfo() {
        InstanceInfoDto instanceInfoDto = new InstanceInfoDto();
        instanceInfoDto.setTelemetryInstanceId(INSTANCE_ID);
        when(instanceInfoService.retrieve()).thenReturn(instanceInfoDto);
    }

    private void givenReportResult(String latestVersion) {
        InstanceReportResultDto instanceReportResultDto = new InstanceReportResultDto();
        instanceReportResultDto.setLatestVersion(latestVersion);
        when(telemetryApiClient.sendReport(any(InstanceReportRequest.class))).thenReturn(Optional.of(instanceReportResultDto));
    }

    private void givenUsageSources() {
        Map<InstanceFlagType, Object> flags = new LinkedHashMap<>();
        flags.put(InstanceFlagType.MCP_SERVER, Boolean.TRUE);
        flags.put(InstanceFlagType.FORGOT_PASSWORD, Boolean.FALSE);
        when(instanceFlagService.retrieveAll()).thenReturn(flags);
        when(accountRetrieveService.approximateActiveAccounts()).thenReturn(SizeBucket.TWO_TO_FIVE);
        when(workspaceRetrieveService.approximateActiveWorkspaces()).thenReturn(SizeBucket.ONE);
        when(projectRetrieveService.approximateActiveProjects()).thenReturn(SizeBucket.TWENTY_SIX_TO_HUNDRED);
        when(taskRetrieveService.approximateTasksCreatedAfter(any(Date.class))).thenReturn(SizeBucket.ZERO);
        when(instanceInfoService.retrieveDatabaseMajorVersion()).thenReturn("16");
    }

    private InstanceReportRequest captureSent() {
        ArgumentCaptor<InstanceReportRequest> captor = ArgumentCaptor.forClass(InstanceReportRequest.class);
        verify(telemetryApiClient).sendReport(captor.capture());
        return captor.getValue();
    }
}
