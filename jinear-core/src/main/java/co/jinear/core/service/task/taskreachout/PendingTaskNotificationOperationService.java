package co.jinear.core.service.task.taskreachout;

import co.jinear.core.converter.task.PendingTaskNotificationConverter;
import co.jinear.core.model.entity.task.PendingTaskNotification;
import co.jinear.core.model.vo.task.InitializePendingTaskNotificationVo;
import co.jinear.core.repository.task.PendingTaskNotificationRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PendingTaskNotificationOperationService {

    private final PendingTaskNotificationRepository pendingTaskNotificationRepository;
    private final PendingTaskNotificationConverter pendingTaskNotificationConverter;

    public void initializeAll(List<InitializePendingTaskNotificationVo> initializePendingTaskNotificationVos) {
        log.info("Initialize pending task notifications has started. initializePendingTaskNotificationVos: {}", initializePendingTaskNotificationVos);
        List<PendingTaskNotification> pendingTaskNotifications = initializePendingTaskNotificationVos.stream()
                .map(pendingTaskNotificationConverter::map)
                .toList();
        pendingTaskNotificationRepository.saveAll(pendingTaskNotifications);
    }

    @Transactional
    public void deleteAll(List<String> pendingTaskNotificationIds) {
        log.info("Delete pending task notifications has started. pendingTaskNotificationIds: {}", pendingTaskNotificationIds);
        pendingTaskNotificationRepository.deleteAllWithIds(pendingTaskNotificationIds);
    }
}
