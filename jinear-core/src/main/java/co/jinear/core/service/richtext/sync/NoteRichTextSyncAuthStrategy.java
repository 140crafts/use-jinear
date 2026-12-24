package co.jinear.core.service.richtext.sync;

import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.validator.note.NoteAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NoteRichTextSyncAuthStrategy implements RichTextSyncAuthStrategy {

    private final NoteRetrieveService noteRetrieveService;
    private final NoteAccessValidator noteAccessValidator;

    @Override
    public RichTextType supports() {
        return RichTextType.NOTE;
    }

    @Override
    public void validateCanRead(String accountId, RichText richText) {
        NoteDto noteDto = noteRetrieveService.retrieve(richText.getRelatedObjectId());
        noteAccessValidator.validateCanRead(accountId, noteDto.getWorkspaceId(), noteDto);
    }

    @Override
    public void validateCanWrite(String accountId, RichText richText) {
        NoteDto noteDto = noteRetrieveService.retrieve(richText.getRelatedObjectId());
        noteAccessValidator.validateCanEdit(accountId, noteDto.getWorkspaceId(), noteDto);
    }
}
