package co.jinear.core.service.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.richtext.RichTextConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import co.jinear.core.model.enumtype.richtext.RichTextSourceStack;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.model.vo.richtext.InitializeRichTextVo;
import co.jinear.core.model.vo.richtext.UpdateRichTextVo;
import co.jinear.core.repository.RichTextRepository;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RichTextInitializeServiceTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String NEW_RICH_TEXT_ID = "rich-text-2";
    private static final String RELATED_OBJECT_ID = "note-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String RAW_HTML = "<p>Hello</p><script>alert(1)</script>";
    private static final String SANITIZED_HTML = "<p>Hello</p>";
    private static final String CRDT_STATE = "AQID";
    private static final byte[] CRDT_STATE_BYTES = {1, 2, 3};

    @Mock
    private RichTextRepository richTextRepository;
    @Mock
    private RichTextRetrieveService richTextRetrieveService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private RichTextConverter richTextConverter;
    @Mock
    private HtmlSanitizeService htmlSanitizeService;
    @Mock
    private MediaOperationService mediaOperationService;

    private RichTextInitializeService richTextInitializeService;

    @BeforeEach
    void setUp() {
        richTextInitializeService = new RichTextInitializeService(
                richTextRepository,
                richTextRetrieveService,
                passiveService,
                richTextConverter,
                htmlSanitizeService,
                mediaOperationService
        );
    }

    @Test
    void should_save_sanitized_legacy_rich_text_with_tiptap_source_stack() {
        InitializeRichTextVo initializeRichTextVo = buildInitializeVo(RAW_HTML, null);
        RichText richText = buildRichText(RAW_HTML);
        RichTextDto richTextDto = new RichTextDto();
        when(richTextConverter.map(initializeRichTextVo)).thenReturn(richText);
        when(htmlSanitizeService.sanitizeHTML(RAW_HTML)).thenReturn(SANITIZED_HTML);
        when(richTextRepository.save(richText)).thenReturn(richText);
        when(richTextConverter.map(richText)).thenReturn(richTextDto);

        RichTextDto result = richTextInitializeService.initializeRichText(initializeRichTextVo);

        assertThat(result).isSameAs(richTextDto);
        assertThat(richText.getValue()).isEqualTo(SANITIZED_HTML);
        assertThat(richText.getSourceStack()).isEqualTo(RichTextSourceStack.TIPTAP);
        assertThat(richText.getFormat()).isEqualTo(RichTextFormat.LEGACY);
        assertThat(richText.getYjsState()).isNull();
        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_save_rich_text_in_crdt_format_when_crdt_state_is_given() {
        InitializeRichTextVo initializeRichTextVo = buildInitializeVo(RAW_HTML, CRDT_STATE);
        RichText richText = buildRichText(RAW_HTML);
        when(richTextConverter.map(initializeRichTextVo)).thenReturn(richText);
        when(htmlSanitizeService.sanitizeHTML(RAW_HTML)).thenReturn(SANITIZED_HTML);
        when(richTextRepository.save(richText)).thenReturn(richText);
        when(richTextConverter.map(richText)).thenReturn(new RichTextDto());

        richTextInitializeService.initializeRichText(initializeRichTextVo);

        assertThat(richText.getFormat()).isEqualTo(RichTextFormat.CRDT);
        assertThat(richText.getYjsState()).isEqualTo(CRDT_STATE_BYTES);
    }

    @Test
    void should_keep_legacy_format_when_crdt_state_is_blank() {
        InitializeRichTextVo initializeRichTextVo = buildInitializeVo(RAW_HTML, "  ");
        RichText richText = buildRichText(RAW_HTML);
        when(richTextConverter.map(initializeRichTextVo)).thenReturn(richText);
        when(htmlSanitizeService.sanitizeHTML(RAW_HTML)).thenReturn(SANITIZED_HTML);
        when(richTextRepository.save(richText)).thenReturn(richText);
        when(richTextConverter.map(richText)).thenReturn(new RichTextDto());

        richTextInitializeService.initializeRichText(initializeRichTextVo);

        assertThat(richText.getFormat()).isEqualTo(RichTextFormat.LEGACY);
        assertThat(richText.getYjsState()).isNull();
    }

    @Test
    void should_assign_ownership_of_uploaded_rich_text_images_to_the_saved_rich_text() {
        String html = "<p><img src=\"https://cdn.jinear.co/FILE_STORAGE/RICH_TEXT/workspace-1/folder-1/media-key-1\"><img src=\"https://example.com/cat.png\"></p>";
        InitializeRichTextVo initializeRichTextVo = buildInitializeVo(html, null);
        RichText richText = buildRichText(html);
        when(richTextConverter.map(initializeRichTextVo)).thenReturn(richText);
        when(htmlSanitizeService.sanitizeHTML(html)).thenReturn(html);
        when(richTextRepository.save(richText)).thenReturn(richText);
        when(richTextConverter.map(richText)).thenReturn(new RichTextDto());

        richTextInitializeService.initializeRichText(initializeRichTextVo);

        verify(mediaOperationService).updateLateOwnerIdAndOwnershipStatus("workspace-1", "media-key-1", RICH_TEXT_ID);
        Mockito.verifyNoMoreInteractions(mediaOperationService);
    }

    @ParameterizedTest
    @EnumSource(value = RichTextType.class, names = {"TASK_DETAIL", "TASK_COMMENT"})
    void should_assign_each_task_image_to_the_saved_task_rich_text_once(RichTextType type) {
        String html = "<p><img src=\"https://api.jinear.co/v1/rich-text/image/task-image/image1\">text<img src=\"http://localhost:8085/v1/rich-text/image/task-image/image2\">"
                + "<img src=\"https://api.jinear.co/v1/rich-text/image/task-image/image1\"><img src=\"https://example.com/cat.png\"></p>";

        initializeRichTextOfType(html, type);

        verify(mediaOperationService).assignPrivateRichTextImageToFirstRichText("image1", RICH_TEXT_ID);
        verify(mediaOperationService).assignPrivateRichTextImageToFirstRichText("image2", RICH_TEXT_ID);
        Mockito.verifyNoMoreInteractions(mediaOperationService);
    }

    @Test
    void should_not_assign_task_image_to_a_note() {
        initializeRichTextOfType("<p><img src=\"https://api.jinear.co/v1/rich-text/image/task-image/image1\"></p>", RichTextType.NOTE);

        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_save_rich_text_when_rich_text_image_url_is_malformed() {
        String html = "<p><img src=\"https://cdn.jinear.co/FILE_STORAGE/RICH_TEXT/workspace-1\"></p>";
        InitializeRichTextVo initializeRichTextVo = buildInitializeVo(html, null);
        RichText richText = buildRichText(html);
        RichTextDto richTextDto = new RichTextDto();
        when(richTextConverter.map(initializeRichTextVo)).thenReturn(richText);
        when(htmlSanitizeService.sanitizeHTML(html)).thenReturn(html);
        when(richTextRepository.save(richText)).thenReturn(richText);
        when(richTextConverter.map(richText)).thenReturn(richTextDto);

        RichTextDto result = richTextInitializeService.initializeRichText(initializeRichTextVo);

        assertThat(result).isSameAs(richTextDto);
        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_passivize_old_rich_text_and_initialize_a_new_one_for_the_same_object() {
        UpdateRichTextVo updateRichTextVo = new UpdateRichTextVo();
        updateRichTextVo.setRichTextId(RICH_TEXT_ID);
        updateRichTextVo.setValue(RAW_HTML);
        RichText oldRichText = buildRichText("<p>Old</p>");
        oldRichText.setType(RichTextType.TASK_DETAIL);
        RichText newRichText = buildRichText(RAW_HTML);
        newRichText.setRichTextId(NEW_RICH_TEXT_ID);
        RichTextDto newRichTextDto = new RichTextDto();
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(oldRichText);
        when(passiveService.createSystemActionPassive()).thenReturn(PASSIVE_ID);
        when(richTextRepository.save(oldRichText)).thenReturn(oldRichText);
        when(richTextConverter.map(any(InitializeRichTextVo.class))).thenReturn(newRichText);
        when(htmlSanitizeService.sanitizeHTML(RAW_HTML)).thenReturn(SANITIZED_HTML);
        when(richTextRepository.save(newRichText)).thenReturn(newRichText);
        when(richTextConverter.map(newRichText)).thenReturn(newRichTextDto);

        RichTextDto result = richTextInitializeService.historicallyUpdateRichTextBody(updateRichTextVo);

        assertThat(result).isSameAs(newRichTextDto);
        assertThat(oldRichText.getPassiveId()).isEqualTo(PASSIVE_ID);
        ArgumentCaptor<InitializeRichTextVo> initializeVoCaptor = ArgumentCaptor.forClass(InitializeRichTextVo.class);
        verify(richTextConverter).map(initializeVoCaptor.capture());
        InitializeRichTextVo initializeRichTextVo = initializeVoCaptor.getValue();
        assertThat(initializeRichTextVo.getRelatedObjectId()).isEqualTo(RELATED_OBJECT_ID);
        assertThat(initializeRichTextVo.getType()).isEqualTo(RichTextType.TASK_DETAIL);
        assertThat(initializeRichTextVo.getValue()).isEqualTo(RAW_HTML);
        InOrder inOrder = Mockito.inOrder(richTextRepository);
        inOrder.verify(richTextRepository).save(oldRichText);
        inOrder.verify(richTextRepository).save(newRichText);
    }

    @Test
    void should_throw_exception_when_historically_updated_rich_text_does_not_exist() {
        UpdateRichTextVo updateRichTextVo = new UpdateRichTextVo();
        updateRichTextVo.setRichTextId(RICH_TEXT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> richTextInitializeService.historicallyUpdateRichTextBody(updateRichTextVo))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(passiveService, richTextRepository);
    }

    @Test
    void should_update_related_object_id() {
        RichText richText = buildRichText(SANITIZED_HTML);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);

        richTextInitializeService.updateRelatedObjectId(RICH_TEXT_ID, "note-2");

        assertThat(richText.getRelatedObjectId()).isEqualTo("note-2");
        verify(richTextRepository).save(richText);
    }

    private void initializeRichTextOfType(String html, RichTextType type) {
        InitializeRichTextVo initializeRichTextVo = buildInitializeVo(html, null);
        RichText richText = buildRichText(html);
        richText.setType(type);
        when(richTextConverter.map(initializeRichTextVo)).thenReturn(richText);
        when(htmlSanitizeService.sanitizeHTML(html)).thenReturn(html);
        when(richTextRepository.save(richText)).thenReturn(richText);
        when(richTextConverter.map(richText)).thenReturn(new RichTextDto());

        richTextInitializeService.initializeRichText(initializeRichTextVo);
    }

    private InitializeRichTextVo buildInitializeVo(String value, String crdtState) {
        InitializeRichTextVo initializeRichTextVo = new InitializeRichTextVo();
        initializeRichTextVo.setRelatedObjectId(RELATED_OBJECT_ID);
        initializeRichTextVo.setType(RichTextType.NOTE);
        initializeRichTextVo.setValue(value);
        initializeRichTextVo.setCrdtState(crdtState);
        return initializeRichTextVo;
    }

    private RichText buildRichText(String value) {
        RichText richText = new RichText();
        richText.setRichTextId(RICH_TEXT_ID);
        richText.setRelatedObjectId(RELATED_OBJECT_ID);
        richText.setType(RichTextType.NOTE);
        richText.setValue(value);
        return richText;
    }
}
