package co.jinear.core.service.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.management.InstanceInfoDtoConverter;
import co.jinear.core.model.dto.management.InstanceInfoDto;
import co.jinear.core.model.entity.management.InstanceInfo;
import co.jinear.core.repository.management.InstanceInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.dao.DataAccessResourceFailureException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InstanceInfoServiceTest extends BaseTest {

    private static final String TELEMETRY_INSTANCE_ID = "0d7c7a4e-3b1f-4c2a-9e55-6f1b2a3c4d5e";

    @Mock
    private InstanceInfoRepository instanceInfoRepository;
    @Mock
    private InstanceInfoDtoConverter instanceInfoDtoConverter;

    private InstanceInfoService instanceInfoService;

    @BeforeEach
    void setUp() {
        instanceInfoService = new InstanceInfoService(instanceInfoRepository, instanceInfoDtoConverter);
    }

    @Test
    void should_retrieve_stored_instance_info() {
        InstanceInfo instanceInfo = givenStoredLatestVersion("v0.1.9999");
        InstanceInfoDto instanceInfoDto = new InstanceInfoDto();
        when(instanceInfoDtoConverter.map(instanceInfo)).thenReturn(instanceInfoDto);

        InstanceInfoDto retrieved = instanceInfoService.retrieve();

        assertThat(retrieved).isSameAs(instanceInfoDto);
        verify(instanceInfoRepository, never()).save(any(InstanceInfo.class));
    }

    @Test
    void should_initialize_instance_info_with_random_telemetry_id_when_none_is_stored() {
        when(instanceInfoRepository.findFirstByPassiveIdIsNullOrderByCreatedDateAsc()).thenReturn(Optional.empty());
        when(instanceInfoRepository.save(any(InstanceInfo.class))).thenAnswer(invocation -> invocation.getArgument(0));
        InstanceInfoDto instanceInfoDto = new InstanceInfoDto();
        when(instanceInfoDtoConverter.map(any(InstanceInfo.class))).thenReturn(instanceInfoDto);

        InstanceInfoDto retrieved = instanceInfoService.retrieve();

        ArgumentCaptor<InstanceInfo> captor = ArgumentCaptor.forClass(InstanceInfo.class);
        verify(instanceInfoRepository).save(captor.capture());
        InstanceInfo saved = captor.getValue();
        assertThat(retrieved).isSameAs(instanceInfoDto);
        assertThat(UUID.fromString(saved.getTelemetryInstanceId())).isNotNull();
        assertThat(saved.getLatestKnownVersion()).isNull();
    }

    @Test
    void should_keep_the_last_release_while_running_a_branch_build() {
        givenStoredLatestVersion("v0.1.9999");

        String latestKnownVersion = instanceInfoService.recordReleaseVersion("ab5df1ab");

        assertThat(latestKnownVersion).isEqualTo("v0.1.9999");
        verify(instanceInfoRepository, never()).save(any(InstanceInfo.class));
    }

    @Test
    void should_return_null_when_it_has_never_run_a_release() {
        InstanceInfo initialized = new InstanceInfo();
        when(instanceInfoRepository.findFirstByPassiveIdIsNullOrderByCreatedDateAsc()).thenReturn(Optional.empty());
        when(instanceInfoRepository.save(any(InstanceInfo.class))).thenReturn(initialized);

        String latestKnownVersion = instanceInfoService.recordReleaseVersion("ab5df1ab");

        assertThat(latestKnownVersion).isNull();
    }

    @Test
    void should_keep_the_highest_release_after_a_rollback() {
        givenStoredLatestVersion("v0.1.9999");

        String latestKnownVersion = instanceInfoService.recordReleaseVersion("v0.1.9998");

        assertThat(latestKnownVersion).isEqualTo("v0.1.9999");
        verify(instanceInfoRepository, never()).save(any(InstanceInfo.class));
    }

    @Test
    void should_store_a_newer_release() {
        InstanceInfo instanceInfo = givenStoredLatestVersion("v0.1.9999");

        String latestKnownVersion = instanceInfoService.recordReleaseVersion("v0.1.10000");

        assertThat(latestKnownVersion).isEqualTo("v0.1.10000");
        verify(instanceInfoRepository).save(instanceInfo);
    }

    @Test
    void should_store_a_release_when_the_known_version_is_not_a_release() {
        InstanceInfo instanceInfo = givenStoredLatestVersion("dev");

        String latestKnownVersion = instanceInfoService.recordReleaseVersion("v0.1.1");

        assertThat(latestKnownVersion).isEqualTo("v0.1.1");
        verify(instanceInfoRepository).save(instanceInfo);
    }

    @Test
    void should_ignore_null_branch_and_older_latest_versions_when_recording_a_check() {
        InstanceInfo instanceInfo = givenStoredLatestVersion("v0.1.9999");

        instanceInfoService.recordCheck(null);
        instanceInfoService.recordCheck("ab5df1ab");
        instanceInfoService.recordCheck("v0.1.9000");

        assertThat(instanceInfo.getLatestKnownVersion()).isEqualTo("v0.1.9999");
        assertThat(instanceInfo.getLastCheckDate()).isNotNull();
    }

    @Test
    void should_store_a_newer_latest_version_when_recording_a_check() {
        InstanceInfo instanceInfo = givenStoredLatestVersion("v0.1.9999");

        instanceInfoService.recordCheck("v0.1.10001");

        assertThat(instanceInfo.getLatestKnownVersion()).isEqualTo("v0.1.10001");
        assertThat(instanceInfo.getLastCheckDate()).isNotNull();
        verify(instanceInfoRepository).save(instanceInfo);
    }

    @Test
    void should_retrieve_database_major_version_from_server_version_number() {
        when(instanceInfoRepository.retrieveServerVersionNumber()).thenReturn("160004");

        String majorVersion = instanceInfoService.retrieveDatabaseMajorVersion();

        assertThat(majorVersion).isEqualTo("16");
    }

    @Test
    void should_return_null_major_version_when_the_server_version_is_not_a_number() {
        when(instanceInfoRepository.retrieveServerVersionNumber()).thenReturn("unknown");

        String majorVersion = instanceInfoService.retrieveDatabaseMajorVersion();

        assertThat(majorVersion).isNull();
    }

    @Test
    void should_return_null_major_version_when_the_database_cannot_answer() {
        when(instanceInfoRepository.retrieveServerVersionNumber()).thenThrow(new DataAccessResourceFailureException("down"));

        String majorVersion = instanceInfoService.retrieveDatabaseMajorVersion();

        assertThat(majorVersion).isNull();
    }

    private InstanceInfo givenStoredLatestVersion(String latestKnownVersion) {
        InstanceInfo instanceInfo = new InstanceInfo();
        instanceInfo.setTelemetryInstanceId(TELEMETRY_INSTANCE_ID);
        instanceInfo.setLatestKnownVersion(latestKnownVersion);
        when(instanceInfoRepository.findFirstByPassiveIdIsNullOrderByCreatedDateAsc()).thenReturn(Optional.of(instanceInfo));
        return instanceInfo;
    }
}
