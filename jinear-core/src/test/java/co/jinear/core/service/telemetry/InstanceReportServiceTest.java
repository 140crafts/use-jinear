package co.jinear.core.service.telemetry;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.telemetry.InstanceReport;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.model.vo.telemetry.InstanceReportVo;
import co.jinear.core.model.vo.telemetry.InstanceUsageReportVo;
import co.jinear.core.repository.telemetry.InstanceReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InstanceReportServiceTest extends BaseTest {

    private static final String INSTANCE_ID = "0d7c7a4e-3b1f-4c2a-9e55-6f1b2a3c4d5e";

    @Mock
    private InstanceReportRepository instanceReportRepository;

    private InstanceReportService instanceReportService;

    @BeforeEach
    void setUp() {
        instanceReportService = new InstanceReportService(instanceReportRepository);
    }

    @Test
    void should_clear_usage_columns_when_the_instance_stops_sharing_usage() {
        InstanceReport existing = new InstanceReport();
        existing.setInstanceId(INSTANCE_ID);
        existing.setUsageShared(Boolean.TRUE);
        existing.setMcpEnabled(Boolean.TRUE);
        existing.setAccountsBucket(SizeBucket.ONE);
        existing.setEnabledInstanceFlags("MCP_SERVER");
        when(instanceReportRepository.findByInstanceIdAndPassiveIdIsNull(INSTANCE_ID)).thenReturn(Optional.of(existing));

        instanceReportService.upsert(report(null));

        InstanceReport saved = captureSaved();
        assertThat(saved).isSameAs(existing);
        assertThat(saved.getVersion()).isEqualTo("v0.1.2");
        assertThat(saved.getLastReportDate()).isNotNull();
        assertThat(saved.getUsageShared()).isFalse();
        assertThat(saved.getMcpEnabled()).isNull();
        assertThat(saved.getAccountsBucket()).isNull();
        assertThat(saved.getEnabledInstanceFlags()).isNull();
    }

    @Test
    void should_store_shared_usage_on_a_first_report() {
        when(instanceReportRepository.findByInstanceIdAndPassiveIdIsNull(INSTANCE_ID)).thenReturn(Optional.empty());
        InstanceUsageReportVo usage = new InstanceUsageReportVo();
        usage.setStorageProvider(MediaFileProviderType.MINIO);
        usage.setEnabledInstanceFlags(List.of(InstanceFlagType.MCP_SERVER, InstanceFlagType.ATTACH_GOOGLE_CALENDAR));
        usage.setMcpEnabled(Boolean.TRUE);
        usage.setAccounts(SizeBucket.SIX_TO_TWENTY_FIVE);

        instanceReportService.upsert(report(usage));

        InstanceReport saved = captureSaved();
        assertThat(saved.getInstanceId()).isEqualTo(INSTANCE_ID);
        assertThat(saved.getUsageShared()).isTrue();
        assertThat(saved.getStorageProvider()).isEqualTo(MediaFileProviderType.MINIO);
        assertThat(saved.getEnabledInstanceFlags()).isEqualTo("ATTACH_GOOGLE_CALENDAR,MCP_SERVER");
        assertThat(saved.getAccountsBucket()).isEqualTo(SizeBucket.SIX_TO_TWENTY_FIVE);
    }

    @Test
    void should_copy_every_usage_field_to_the_report() {
        when(instanceReportRepository.findByInstanceIdAndPassiveIdIsNull(INSTANCE_ID)).thenReturn(Optional.empty());
        InstanceUsageReportVo usage = new InstanceUsageReportVo();
        usage.setStorageProvider(MediaFileProviderType.GCLOUD);
        usage.setEnabledInstanceFlags(List.of());
        usage.setMcpEnabled(Boolean.TRUE);
        usage.setOauthEnabled(Boolean.FALSE);
        usage.setPushNotificationsEnabled(Boolean.TRUE);
        usage.setMailConfigured(Boolean.FALSE);
        usage.setManagementEnabled(Boolean.TRUE);
        usage.setAccounts(SizeBucket.ONE);
        usage.setWorkspaces(SizeBucket.TWO_TO_FIVE);
        usage.setProjects(SizeBucket.SIX_TO_TWENTY_FIVE);
        usage.setTasksCreatedLast30Days(SizeBucket.OVER_FIVE_HUNDRED);
        usage.setJavaVersion("25");
        usage.setPostgresVersion("16");
        usage.setOsArch("aarch64");

        instanceReportService.upsert(report(usage));

        InstanceReport saved = captureSaved();
        assertThat(saved.getStorageProvider()).isEqualTo(MediaFileProviderType.GCLOUD);
        assertThat(saved.getEnabledInstanceFlags()).isEmpty();
        assertThat(saved.getMcpEnabled()).isTrue();
        assertThat(saved.getOauthEnabled()).isFalse();
        assertThat(saved.getPushNotificationsEnabled()).isTrue();
        assertThat(saved.getMailConfigured()).isFalse();
        assertThat(saved.getManagementEnabled()).isTrue();
        assertThat(saved.getAccountsBucket()).isEqualTo(SizeBucket.ONE);
        assertThat(saved.getWorkspacesBucket()).isEqualTo(SizeBucket.TWO_TO_FIVE);
        assertThat(saved.getProjectsBucket()).isEqualTo(SizeBucket.SIX_TO_TWENTY_FIVE);
        assertThat(saved.getTasksCreatedLast30DaysBucket()).isEqualTo(SizeBucket.OVER_FIVE_HUNDRED);
        assertThat(saved.getJavaVersion()).isEqualTo("25");
        assertThat(saved.getPostgresVersion()).isEqualTo("16");
        assertThat(saved.getOsArch()).isEqualTo("aarch64");
    }

    private InstanceReportVo report(InstanceUsageReportVo usage) {
        InstanceReportVo instanceReportVo = new InstanceReportVo();
        instanceReportVo.setInstanceId(INSTANCE_ID);
        instanceReportVo.setVersion("v0.1.2");
        instanceReportVo.setUsage(usage);
        return instanceReportVo;
    }

    private InstanceReport captureSaved() {
        ArgumentCaptor<InstanceReport> captor = ArgumentCaptor.forClass(InstanceReport.class);
        verify(instanceReportRepository).save(captor.capture());
        return captor.getValue();
    }
}
