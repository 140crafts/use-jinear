package co.jinear.core.service.servicelog;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.servicelog.ServiceLog;
import co.jinear.core.repository.ServiceLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ServiceLogCreateServiceTest extends BaseTest {

    @Mock
    private ServiceLogRepository serviceLogRepository;

    private ServiceLogCreateService serviceLogCreateService;

    @BeforeEach
    void setUp() {
        serviceLogCreateService = new ServiceLogCreateService(serviceLogRepository);
    }

    @Test
    void should_save_the_log_and_answer_the_saved_entity_as_a_completed_future() throws ExecutionException, InterruptedException {
        ServiceLog toSave = new ServiceLog();
        ServiceLog saved = new ServiceLog();
        saved.setServiceLogId("log-1");
        when(serviceLogRepository.save(toSave)).thenReturn(saved);

        Future<ServiceLog> future = serviceLogCreateService.create(toSave);

        assertThat(future.isDone()).isTrue();
        assertThat(future.get()).isSameAs(saved);
    }
}
