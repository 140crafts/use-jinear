package co.jinear.core.converter.telemetry;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.management.InstanceInfoDtoConverter;
import co.jinear.core.model.dto.management.InstanceInfoDto;
import co.jinear.core.model.entity.management.InstanceInfo;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.model.request.telemetry.InstanceReportRequest;
import co.jinear.core.model.request.telemetry.InstanceUsageReportRequest;
import co.jinear.core.model.vo.telemetry.InstanceReportVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InstanceReportVoConverterTest extends BaseTest {

    private final InstanceReportVoConverter reportConverter = Mappers.getMapper(InstanceReportVoConverter.class);
    private final InstanceInfoDtoConverter infoConverter = Mappers.getMapper(InstanceInfoDtoConverter.class);

    @Test
    void should_convert_a_report_request_with_usage() {
        InstanceUsageReportRequest usage = new InstanceUsageReportRequest();
        usage.setStorageProvider(MediaFileProviderType.MINIO);
        usage.setEnabledInstanceFlags(List.of(InstanceFlagType.MCP_SERVER));
        usage.setMcpEnabled(Boolean.TRUE);
        usage.setAccounts(SizeBucket.TWO_TO_FIVE);
        usage.setJavaVersion("25");
        usage.setPostgresVersion("17");
        usage.setOsArch("aarch64");
        InstanceReportRequest request = new InstanceReportRequest();
        request.setInstanceId("0b6f6a3e-5a16-4f43-8f31-6a2f6f52e0a1");
        request.setVersion("v0.1.100");
        request.setUsage(usage);

        InstanceReportVo vo = reportConverter.map(request);

        assertThat(vo.getInstanceId()).isEqualTo("0b6f6a3e-5a16-4f43-8f31-6a2f6f52e0a1");
        assertThat(vo.getVersion()).isEqualTo("v0.1.100");
        assertThat(vo.getUsage().getStorageProvider()).isEqualTo(MediaFileProviderType.MINIO);
        assertThat(vo.getUsage().getEnabledInstanceFlags()).containsExactly(InstanceFlagType.MCP_SERVER);
        assertThat(vo.getUsage().getMcpEnabled()).isTrue();
        assertThat(vo.getUsage().getAccounts()).isEqualTo(SizeBucket.TWO_TO_FIVE);
        assertThat(vo.getUsage().getJavaVersion()).isEqualTo("25");
        assertThat(vo.getUsage().getPostgresVersion()).isEqualTo("17");
        assertThat(vo.getUsage().getOsArch()).isEqualTo("aarch64");
    }

    @Test
    void should_convert_a_report_request_without_usage() {
        InstanceReportRequest request = new InstanceReportRequest();
        request.setInstanceId("0b6f6a3e-5a16-4f43-8f31-6a2f6f52e0a1");
        request.setVersion("v0.1.100");

        InstanceReportVo vo = reportConverter.map(request);

        assertThat(vo.getUsage()).isNull();
    }

    @Test
    void should_convert_instance_info_entity_to_dto() {
        ZonedDateTime lastCheckDate = ZonedDateTime.parse("2026-01-01T10:00:00Z");
        InstanceInfo instanceInfo = new InstanceInfo();
        instanceInfo.setInstanceInfoId("info-1");
        instanceInfo.setTelemetryInstanceId("telemetry-1");
        instanceInfo.setLatestKnownVersion("v0.1.200");
        instanceInfo.setLastCheckDate(lastCheckDate);

        InstanceInfoDto dto = infoConverter.map(instanceInfo);

        assertThat(dto.getInstanceInfoId()).isEqualTo("info-1");
        assertThat(dto.getTelemetryInstanceId()).isEqualTo("telemetry-1");
        assertThat(dto.getLatestKnownVersion()).isEqualTo("v0.1.200");
        assertThat(dto.getLastCheckDate()).isEqualTo(lastCheckDate);
    }
}
