package co.jinear.core.validator.richtext;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.richtext.RichTextImageDto;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.service.richtext.RichTextRetrieveService;
import co.jinear.core.service.task.comment.CommentRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class RichTextTaskImageAccessValidator {

    private final RichTextRetrieveService richTextRetrieveService;
    private final CommentRetrieveService commentRetrieveService;
    private final TaskAccessValidator taskAccessValidator;

    public void validateTaskImageAccess(String accountId, RichTextImageDto richTextImageDto) {
        if (Objects.isNull(richTextImageDto.getOwnerRichTextId())) {
            validateImageIsUploadedByAccount(accountId, richTextImageDto);
            return;
        }
        String taskId = retrieveTaskIdOfRichText(richTextImageDto.getOwnerRichTextId());
        taskAccessValidator.validateTaskAccess(accountId, taskId);
    }

    private void validateImageIsUploadedByAccount(String accountId, RichTextImageDto richTextImageDto) {
        if (!Objects.equals(accountId, richTextImageDto.getUploadedByAccountId())) {
            log.info("Image is not saved in a task yet and is uploaded by another account. accountId: {}", accountId);
            throw new NoAccessException();
        }
    }

    private String retrieveTaskIdOfRichText(String richTextId) {
        RichTextDto richTextDto = richTextRetrieveService.retrieveIncludingPassivesOptional(richTextId)
                .orElseThrow(NotFoundException::new);
        if (RichTextType.TASK_DETAIL.equals(richTextDto.getType())) {
            return richTextDto.getRelatedObjectId();
        }
        if (RichTextType.TASK_COMMENT.equals(richTextDto.getType())) {
            return commentRetrieveService.retrieveComment(richTextDto.getRelatedObjectId()).getTaskId();
        }
        throw new NoAccessException();
    }
}
