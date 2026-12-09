package co.jinear.core.service.telemetry;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.telemetry.InstanceReportResultDto;
import co.jinear.core.model.request.telemetry.InstanceReportRequest;
import co.jinear.core.model.request.telemetry.InstanceUsageReportRequest;
import co.jinear.core.model.response.telemetry.InstanceReportResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class TelemetryApiClientTest extends BaseTest {

    private static final String INSTANCE_REPORT_PATH = "/v1/instance-report";

    @Mock
    private RestTemplate telemetryRestTemplate;

    private TelemetryApiClient telemetryApiClient;

    @BeforeEach
    void setUp() {
        telemetryApiClient = new TelemetryApiClient(telemetryRestTemplate);
    }

    @Test
    void should_post_the_report_and_answer_the_result() {
        InstanceReportRequest request = new InstanceReportRequest();
        InstanceReportResultDto resultDto = new InstanceReportResultDto();
        resultDto.setLatestVersion("v0.1.200");
        InstanceReportResponse response = new InstanceReportResponse();
        response.setInstanceReportResultDto(resultDto);
        when(telemetryRestTemplate.postForObject(INSTANCE_REPORT_PATH, request, InstanceReportResponse.class)).thenReturn(response);

        Optional<InstanceReportResultDto> result = telemetryApiClient.sendReport(request);

        assertThat(result).containsSame(resultDto);
    }

    @Test
    void should_post_a_report_that_shares_usage() {
        InstanceReportRequest request = new InstanceReportRequest();
        request.setUsage(new InstanceUsageReportRequest());
        when(telemetryRestTemplate.postForObject(INSTANCE_REPORT_PATH, request, InstanceReportResponse.class)).thenReturn(new InstanceReportResponse());

        Optional<InstanceReportResultDto> result = telemetryApiClient.sendReport(request);

        assertThat(result).isEmpty();
    }

    @Test
    void should_answer_empty_when_the_receiver_sends_no_body() {
        InstanceReportRequest request = new InstanceReportRequest();
        when(telemetryRestTemplate.postForObject(INSTANCE_REPORT_PATH, request, InstanceReportResponse.class)).thenReturn(null);

        Optional<InstanceReportResultDto> result = telemetryApiClient.sendReport(request);

        assertThat(result).isEmpty();
    }

    @Test
    void should_pass_a_network_failure_to_the_caller() {
        InstanceReportRequest request = new InstanceReportRequest();
        when(telemetryRestTemplate.postForObject(INSTANCE_REPORT_PATH, request, InstanceReportResponse.class)).thenThrow(new ResourceAccessException("timeout"));

        assertThatThrownBy(() -> telemetryApiClient.sendReport(request))
                .isInstanceOf(ResourceAccessException.class);
    }
}
