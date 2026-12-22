package co.jinear.core.service.task.comment;

import co.jinear.core.converter.task.CommentDtoConverter;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.entity.task.Comment;
import co.jinear.core.repository.task.CommentRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.session.SessionClientNameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentListingService {

    private static final int PAGE_SIZE = 25;

    private final CommentRepository commentRepository;
    private final CommentDtoConverter commentDtoConverter;
    private final AccountRetrieveService accountRetrieveService;
    private final SessionClientNameService sessionClientNameService;

    public Page<CommentDto> retrieveTaskComments(String taskId, int page) {
        Page<Comment> comments = commentRepository.findAllByTaskIdOrderByCreatedDateAsc(taskId, PageRequest.of(page, PAGE_SIZE));
        List<String> sessionInfoIds = comments.stream()
                .flatMap(this::streamCommentAndQuote)
                .map(Comment::getOwnerSessionId)
                .toList();
        Map<String, String> clientNames = sessionClientNameService.retrieveClientNamesOfConnectionSessions(sessionInfoIds);
        return comments.map(comment -> mapComment(comment, clientNames));
    }

    private Stream<Comment> streamCommentAndQuote(Comment comment) {
        return Stream.of(Optional.of(comment), Optional.ofNullable(comment.getQuote()))
                .flatMap(Optional::stream);
    }

    private CommentDto mapComment(Comment comment, Map<String, String> clientNames) {
        CommentDto commentDto = commentDtoConverter.convertAndAnonymize(comment, accountRetrieveService);
        setClientName(comment, commentDto, clientNames);
        if (Objects.nonNull(comment.getQuote()) && Objects.nonNull(commentDto.getQuote())) {
            setClientName(comment.getQuote(), commentDto.getQuote(), clientNames);
        }
        return commentDto;
    }

    private void setClientName(Comment comment, CommentDto commentDto, Map<String, String> clientNames) {
        Optional.of(comment)
                .filter(notDeleted -> Objects.isNull(notDeleted.getPassiveId()))
                .map(Comment::getOwnerSessionId)
                .map(clientNames::get)
                .ifPresent(commentDto::setViaClientName);
    }
}
