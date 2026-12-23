package co.jinear.core.service.mention;

import co.jinear.core.converter.mention.MentionConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.mention.Mention;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.vo.mention.InitializeMentionVo;
import co.jinear.core.repository.MentionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MentionOperationService {

    private final MentionRepository mentionRepository;
    private final MentionConverter mentionConverter;

    public void initializeMention(InitializeMentionVo initializeMentionVo) {
        log.info("Initialize mention has started. initializeMentionVo: {}", initializeMentionVo);
        Mention mention = mentionConverter.map(initializeMentionVo);
        Mention saved = mentionRepository.save(mention);
        log.info("Initialize mention has completed. mentionId: {}", saved.getMentionId());
    }

    public void updateNotificationState(String mentionId, MentionNotificationState notificationState) {
        log.info("Update mention notification state has started. mentionId: {}, notificationState: {}", mentionId, notificationState);
        Mention mention = mentionRepository.findByMentionIdAndPassiveIdIsNull(mentionId)
                .orElseThrow(NotFoundException::new);
        mention.setNotificationState(notificationState);
        mentionRepository.save(mention);
    }
}
