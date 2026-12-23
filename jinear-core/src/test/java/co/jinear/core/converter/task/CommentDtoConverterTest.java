package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.converter.richtext.RichTextConverter;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.entity.task.Comment;
import co.jinear.core.service.account.AccountRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

class CommentDtoConverterTest extends BaseTest {

    @Mock
    private RichTextConverter richTextConverter;
    @Mock
    private PlainAccountProfileDtoConverter plainAccountProfileDtoConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private CommentDtoConverter converter;

    @BeforeEach
    void setUp() {
        converter = new CommentDtoConverterImpl(richTextConverter, plainAccountProfileDtoConverter);
    }

    @Test
    void should_map_fields_rich_text_and_owner_profile() {
        Date createdDate = new Date(1000L);
        RichText richText = new RichText();
        RichTextDto richTextDto = new RichTextDto();
        PlainAccountProfileDto owner = new PlainAccountProfileDto();
        Comment comment = comment("comment-1", "owner-1", createdDate);
        comment.setRichText(richText);
        when(richTextConverter.map(richText)).thenReturn(richTextDto);
        when(accountRetrieveService.retrievePlainAccountProfile("owner-1")).thenReturn(owner);

        CommentDto result = converter.convert(comment, accountRetrieveService);

        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getPassiveId()).isNull();
        assertThat(result.getCommentId()).isEqualTo("comment-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getRichTextId()).isEqualTo("rich-1");
        assertThat(result.getRichText()).isSameAs(richTextDto);
        assertThat(result.getOwner()).isSameAs(owner);
        assertThat(result.getQuote()).isNull();
    }

    @Test
    void should_map_quote_and_resolve_quote_owner_when_quote_is_deleted() {
        Comment quote = comment("comment-0", "owner-2", new Date(500L));
        quote.setPassiveId("passive-quote");
        Comment comment = comment("comment-1", "owner-1", new Date(1000L));
        comment.setQuote(quote);
        PlainAccountProfileDto owner = new PlainAccountProfileDto();
        PlainAccountProfileDto quoteOwner = new PlainAccountProfileDto();
        when(accountRetrieveService.retrievePlainAccountProfile("owner-1")).thenReturn(owner);
        when(accountRetrieveService.retrievePlainAccountProfile("owner-2")).thenReturn(quoteOwner);

        CommentDto result = converter.convert(comment, accountRetrieveService);

        assertThat(result.getQuote().getCommentId()).isEqualTo("comment-0");
        assertThat(result.getQuote().getPassiveId()).isEqualTo("passive-quote");
        assertThat(result.getQuote().getOwner()).isSameAs(quoteOwner);
    }

    @Test
    void should_not_resolve_quote_owner_when_quote_is_active() {
        Comment quote = comment("comment-0", "owner-2", new Date(500L));
        Comment comment = comment("comment-1", "owner-1", new Date(1000L));
        comment.setQuote(quote);
        lenient().when(accountRetrieveService.retrievePlainAccountProfile("owner-1")).thenReturn(new PlainAccountProfileDto());

        CommentDto result = converter.convert(comment, accountRetrieveService);

        assertThat(result.getQuote().getOwner()).isNull();
    }

    @Test
    void should_clear_content_when_anonymizing_deleted_comment() {
        Comment comment = comment("comment-1", "owner-1", new Date(1000L));
        comment.setPassiveId("passive-1");
        comment.setQuote(comment("comment-0", "owner-2", new Date(500L)));
        lenient().when(accountRetrieveService.retrievePlainAccountProfile("owner-1")).thenReturn(new PlainAccountProfileDto());

        CommentDto result = converter.convertAndAnonymize(comment, accountRetrieveService);

        assertThat(result.getCommentId()).isEqualTo("comment-1");
        assertThat(result.getPassiveId()).isEqualTo("passive-1");
        assertThat(result.getRichTextId()).isNull();
        assertThat(result.getRichText()).isNull();
        assertThat(result.getQuote()).isNull();
    }

    @Test
    void should_anonymize_deleted_quote_of_active_comment() {
        Comment quote = comment("comment-0", "owner-2", new Date(500L));
        quote.setPassiveId("passive-quote");
        Comment comment = comment("comment-1", "owner-1", new Date(1000L));
        comment.setQuote(quote);
        lenient().when(accountRetrieveService.retrievePlainAccountProfile("owner-1")).thenReturn(new PlainAccountProfileDto());
        lenient().when(accountRetrieveService.retrievePlainAccountProfile("owner-2")).thenReturn(new PlainAccountProfileDto());

        CommentDto result = converter.convertAndAnonymize(comment, accountRetrieveService);

        assertThat(result.getRichTextId()).isEqualTo("rich-1");
        assertThat(result.getQuote().getCommentId()).isEqualTo("comment-0");
        assertThat(result.getQuote().getRichTextId()).isNull();
        assertThat(result.getQuote().getRichText()).isNull();
    }

    @Test
    void should_keep_active_quote_content_when_anonymizing_active_comment() {
        Comment quote = comment("comment-0", "owner-2", new Date(500L));
        Comment comment = comment("comment-1", "owner-1", new Date(1000L));
        comment.setQuote(quote);
        lenient().when(accountRetrieveService.retrievePlainAccountProfile("owner-1")).thenReturn(new PlainAccountProfileDto());
        lenient().when(accountRetrieveService.retrievePlainAccountProfile("owner-2")).thenReturn(new PlainAccountProfileDto());

        CommentDto result = converter.convertAndAnonymize(comment, accountRetrieveService);

        assertThat(result.getQuote().getRichTextId()).isEqualTo("rich-1");
    }

    @Test
    void should_map_the_client_name_of_the_comment_and_of_its_quote() {
        Comment quote = comment("comment-0", "owner-2", new Date(500L));
        quote.setOwnerSession(session("Claude"));
        Comment comment = comment("comment-1", "owner-1", new Date(1000L));
        comment.setOwnerSession(session("ChatGPT"));
        comment.setQuote(quote);

        CommentDto result = converter.convertAndAnonymize(comment, accountRetrieveService);

        assertThat(result.getViaClientName()).isEqualTo("ChatGPT");
        assertThat(result.getQuote().getViaClientName()).isEqualTo("Claude");
    }

    @Test
    void should_not_show_the_client_name_of_a_deleted_comment_or_a_deleted_quote() {
        Comment deletedComment = comment("comment-0", "owner-2", new Date(500L));
        deletedComment.setPassiveId("passive-1");
        deletedComment.setOwnerSession(session("Claude"));
        Comment comment = comment("comment-1", "owner-1", new Date(1000L));
        comment.setQuote(deletedComment);

        CommentDto deletedResult = converter.convertAndAnonymize(deletedComment, accountRetrieveService);
        CommentDto result = converter.convertAndAnonymize(comment, accountRetrieveService);

        assertThat(deletedResult.getViaClientName()).isNull();
        assertThat(result.getQuote().getViaClientName()).isNull();
    }

    @Test
    void should_return_null_when_anonymizing_null_comment() {
        CommentDto result = converter.convertAndAnonymize(null, accountRetrieveService);

        assertThat(result).isNull();
    }

    private SessionInfo session(String clientName) {
        SessionInfo sessionInfo = new SessionInfo();
        sessionInfo.setClientName(clientName);
        return sessionInfo;
    }

    private Comment comment(String commentId, String ownerId, Date createdDate) {
        Comment comment = new Comment();
        comment.setCreatedDate(createdDate);
        comment.setCommentId(commentId);
        comment.setTaskId("task-1");
        comment.setOwnerId(ownerId);
        comment.setRichTextId("rich-1");
        return comment;
    }
}
