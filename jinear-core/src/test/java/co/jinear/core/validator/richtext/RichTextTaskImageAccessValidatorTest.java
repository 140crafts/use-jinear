package co.jinear.core.validator.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.richtext.RichTextImageDto;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.service.richtext.RichTextRetrieveService;
import co.jinear.core.service.task.comment.CommentRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RichTextTaskImageAccessValidatorTest extends BaseTest {

    private static final String UPLOADER_ACCOUNT_ID = "account-uploader";
    private static final String READER_ACCOUNT_ID = "account-reader";
    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String TASK_ID = "task-1";
    private static final String COMMENT_ID = "comment-1";

    @Mock
    private RichTextRetrieveService richTextRetrieveService;
    @Mock
    private CommentRetrieveService commentRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;

    private RichTextTaskImageAccessValidator richTextTaskImageAccessValidator;

    @BeforeEach
    void setUp() {
        richTextTaskImageAccessValidator = new RichTextTaskImageAccessValidator(richTextRetrieveService, commentRetrieveService, taskAccessValidator);
    }

    @Test
    void should_let_only_the_uploader_open_an_image_that_is_not_saved_in_a_task_yet() {
        RichTextImageDto image = buildImage(null);

        assertThatCode(() -> richTextTaskImageAccessValidator.validateTaskImageAccess(UPLOADER_ACCOUNT_ID, image)).doesNotThrowAnyException();
        assertThatThrownBy(() -> richTextTaskImageAccessValidator.validateTaskImageAccess(READER_ACCOUNT_ID, image)).isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskAccessValidator);
    }

    @Test
    void should_check_access_to_the_task_of_the_description() {
        whenRichTextIs(RichTextType.TASK_DETAIL, TASK_ID);

        richTextTaskImageAccessValidator.validateTaskImageAccess(READER_ACCOUNT_ID, buildImage(RICH_TEXT_ID));

        verify(taskAccessValidator).validateTaskAccess(READER_ACCOUNT_ID, TASK_ID);
    }

    @Test
    void should_check_access_to_the_task_of_the_comment() {
        CommentDto commentDto = new CommentDto();
        commentDto.setTaskId(TASK_ID);
        whenRichTextIs(RichTextType.TASK_COMMENT, COMMENT_ID);
        when(commentRetrieveService.retrieveComment(COMMENT_ID)).thenReturn(commentDto);

        richTextTaskImageAccessValidator.validateTaskImageAccess(READER_ACCOUNT_ID, buildImage(RICH_TEXT_ID));

        verify(taskAccessValidator).validateTaskAccess(READER_ACCOUNT_ID, TASK_ID);
    }

    @Test
    void should_refuse_the_uploader_too_when_the_uploader_can_not_open_the_task_anymore() {
        whenRichTextIs(RichTextType.TASK_DETAIL, TASK_ID);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(UPLOADER_ACCOUNT_ID, TASK_ID);

        assertThatThrownBy(() -> richTextTaskImageAccessValidator.validateTaskImageAccess(UPLOADER_ACCOUNT_ID, buildImage(RICH_TEXT_ID)))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_not_found_when_the_comment_of_the_image_is_deleted() {
        whenRichTextIs(RichTextType.TASK_COMMENT, COMMENT_ID);
        when(commentRetrieveService.retrieveComment(COMMENT_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> richTextTaskImageAccessValidator.validateTaskImageAccess(READER_ACCOUNT_ID, buildImage(RICH_TEXT_ID)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_refuse_an_image_of_another_rich_text_type() {
        whenRichTextIs(RichTextType.NOTE, "note-1");

        assertThatThrownBy(() -> richTextTaskImageAccessValidator.validateTaskImageAccess(READER_ACCOUNT_ID, buildImage(RICH_TEXT_ID)))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskAccessValidator);
    }

    private void whenRichTextIs(RichTextType type, String relatedObjectId) {
        RichTextDto richTextDto = new RichTextDto();
        richTextDto.setType(type);
        richTextDto.setRelatedObjectId(relatedObjectId);
        when(richTextRetrieveService.retrieveIncludingPassivesOptional(RICH_TEXT_ID)).thenReturn(Optional.of(richTextDto));
    }

    private RichTextImageDto buildImage(String ownerRichTextId) {
        RichTextImageDto richTextImageDto = new RichTextImageDto();
        richTextImageDto.setUploadedByAccountId(UPLOADER_ACCOUNT_ID);
        richTextImageDto.setOwnerRichTextId(ownerRichTextId);
        return richTextImageDto;
    }
}
