package co.jinear.core.service.task.taskreachout;

import co.jinear.core.converter.task.PendingTaskNotificationConverter;
import co.jinear.core.model.dto.task.PendingTaskNotificationDto;
import co.jinear.core.repository.task.PendingTaskNotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PendingTaskNotificationRetrieveService {

    private final PendingTaskNotificationRepository pendingTaskNotificationRepository;
    private final PendingTaskNotificationConverter pendingTaskNotificationConverter;

    public List<PendingTaskNotificationDto> retrieveAllOfTasksLastChangedBeforeOrFirstChangedBefore(Date lastChangedBefore, Date firstChangedBefore) {
        log.debug("Retrieve pending task notifications has started. lastChangedBefore: {}, firstChangedBefore: {}", lastChangedBefore, firstChangedBefore);
        return pendingTaskNotificationRepository.findAllOfTasksLastChangedBeforeOrFirstChangedBefore(lastChangedBefore, firstChangedBefore)
                .stream()
                .map(pendingTaskNotificationConverter::map)
                .toList();
    }
}
