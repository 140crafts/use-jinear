package co.jinear.core.manager.telemetry;

import co.jinear.core.config.properties.TelemetryProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.telemetry.InstanceReportVoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.request.telemetry.InstanceReportRequest;
import co.jinear.core.model.response.telemetry.InstanceReportResponse;
import co.jinear.core.model.vo.telemetry.InstanceReportVo;
import co.jinear.core.service.management.InstanceInfoService;
import co.jinear.core.service.telemetry.InstanceReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InstanceReportReceiveManagerTest extends BaseTest {

    private static final String RECEIVER_VERSION = "v0.1.7000";
    private static final String LATEST_VERSION = "v0.1.7001";

    @Mock
    private InstanceReportService instanceReportService;
    @Mock
    private InstanceInfoService instanceInfoService;
    @Mock
    private InstanceReportVoConverter instanceReportVoConverter;

    private TelemetryProperties telemetryProperties;
    private InstanceReportReceiveManager instanceReportReceiveManager;

    @BeforeEach
    void setUp() {
        telemetryProperties = new TelemetryProperties();
        telemetryProperties.setVersion(RECEIVER_VERSION);
        instanceReportReceiveManager = new InstanceReportReceiveManager(
                telemetryProperties,
                instanceReportService,
                instanceInfoService,
                instanceReportVoConverter
        );
    }

    @Test
    void should_store_report_and_answer_the_latest_known_version_when_receiver_is_enabled() {
        telemetryProperties.setReceiverEnabled(Boolean.TRUE);
        InstanceReportRequest request = new InstanceReportRequest();
        request.setVersion("v0.1.5000");
        InstanceReportVo instanceReportVo = new InstanceReportVo();
        when(instanceReportVoConverter.map(request)).thenReturn(instanceReportVo);
        when(instanceInfoService.recordReleaseVersion(RECEIVER_VERSION)).thenReturn(LATEST_VERSION);

        InstanceReportResponse response = instanceReportReceiveManager.receive(request);

        assertThat(response.getInstanceReportResultDto().getLatestVersion()).isEqualTo(LATEST_VERSION);
        InOrder inOrder = Mockito.inOrder(instanceReportVoConverter, instanceReportService, instanceInfoService);
        inOrder.verify(instanceReportVoConverter).map(request);
        inOrder.verify(instanceReportService).upsert(instanceReportVo);
        inOrder.verify(instanceInfoService).recordReleaseVersion(RECEIVER_VERSION);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_answer_not_found_when_receiver_is_disabled() {
        telemetryProperties.setReceiverEnabled(Boolean.FALSE);
        InstanceReportRequest request = new InstanceReportRequest();
        request.setVersion("v0.1.5000");

        assertThatThrownBy(() -> instanceReportReceiveManager.receive(request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(instanceReportVoConverter, instanceReportService, instanceInfoService);
    }

    @Test
    void should_answer_not_found_when_receiver_flag_is_null() {
        telemetryProperties.setReceiverEnabled(null);
        InstanceReportRequest request = new InstanceReportRequest();
        request.setVersion("v0.1.5000");

        assertThatThrownBy(() -> instanceReportReceiveManager.receive(request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(instanceReportService);
    }
}
