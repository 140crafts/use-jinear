package co.jinear.core.service.note.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notebook.NotebookDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.entity.note.Notebook;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.repository.notebook.NotebookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class NotebookRetrieveServiceTest extends BaseTest {

    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final int PAGE = 2;
    private static final Pageable PAGEABLE = PageRequest.of(PAGE, 250);

    @Mock
    private NotebookRepository notebookRepository;
    @Mock
    private NotebookDtoConverter notebookDtoConverter;

    private NotebookRetrieveService notebookRetrieveService;

    @BeforeEach
    void setUp() {
        notebookRetrieveService = new NotebookRetrieveService(
                notebookRepository,
                notebookDtoConverter
        );
    }

    @Test
    void should_retrieve_active_notebook() {
        Notebook notebook = new Notebook();
        NotebookDto notebookDto = new NotebookDto();
        when(notebookRepository.findByNotebookIdAndPassiveIdIsNull(NOTEBOOK_ID)).thenReturn(Optional.of(notebook));
        when(notebookDtoConverter.convert(notebook)).thenReturn(notebookDto);

        NotebookDto result = notebookRetrieveService.retrieve(NOTEBOOK_ID);

        assertThat(result).isSameAs(notebookDto);
    }

    @Test
    void should_throw_exception_when_notebook_does_not_exist() {
        when(notebookRepository.findByNotebookIdAndPassiveIdIsNull(NOTEBOOK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notebookRetrieveService.retrieve(NOTEBOOK_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_optional_when_notebook_does_not_exist() {
        when(notebookRepository.findByNotebookIdAndPassiveIdIsNull(NOTEBOOK_ID)).thenReturn(Optional.empty());

        Optional<NotebookDto> result = notebookRetrieveService.retrieveOptional(NOTEBOOK_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_return_optional_notebook_when_it_exists() {
        Notebook notebook = new Notebook();
        NotebookDto notebookDto = new NotebookDto();
        when(notebookRepository.findByNotebookIdAndPassiveIdIsNull(NOTEBOOK_ID)).thenReturn(Optional.of(notebook));
        when(notebookDtoConverter.convert(notebook)).thenReturn(notebookDto);

        Optional<NotebookDto> result = notebookRetrieveService.retrieveOptional(NOTEBOOK_ID);

        assertThat(result).containsSame(notebookDto);
    }

    @Test
    void should_retrieve_active_notebook_entity() {
        Notebook notebook = new Notebook();
        when(notebookRepository.findByNotebookIdAndPassiveIdIsNull(NOTEBOOK_ID)).thenReturn(Optional.of(notebook));

        Notebook result = notebookRetrieveService.retrieveEntity(NOTEBOOK_ID);

        assertThat(result).isSameAs(notebook);
    }

    @Test
    void should_throw_exception_when_notebook_entity_does_not_exist() {
        when(notebookRepository.findByNotebookIdAndPassiveIdIsNull(NOTEBOOK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notebookRetrieveService.retrieveEntity(NOTEBOOK_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_tell_whether_notebook_is_active_in_workspace() {
        when(notebookRepository.existsByNotebookIdAndWorkspaceIdAndPassiveIdIsNull(NOTEBOOK_ID, WORKSPACE_ID)).thenReturn(true);

        boolean exists = notebookRetrieveService.existsByNotebookIdAndWorkspaceId(NOTEBOOK_ID, WORKSPACE_ID);

        assertThat(exists).isTrue();
    }

    @Test
    void should_retrieve_every_workspace_notebook_newest_first() {
        Notebook notebook = new Notebook();
        NotebookDto notebookDto = new NotebookDto();
        Page<Notebook> notebookPage = new PageImpl<>(List.of(notebook), PAGEABLE, 501);
        when(notebookRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PAGEABLE)).thenReturn(notebookPage);
        when(notebookDtoConverter.convert(notebook)).thenReturn(notebookDto);

        Page<NotebookDto> result = notebookRetrieveService.retrieveWorkspaceNotebooks(WORKSPACE_ID, PAGE);

        assertThat(result.getContent()).containsExactly(notebookDto);
        assertThat(result.getTotalElements()).isEqualTo(501L);
    }

    @Test
    void should_retrieve_notebooks_accessible_through_ownership_public_visibility_or_membership() {
        Notebook notebook = new Notebook();
        NotebookDto notebookDto = new NotebookDto();
        Page<Notebook> notebookPage = new PageImpl<>(List.of(notebook), PAGEABLE, 501);
        when(notebookRepository.findAccessibleNotebooks(WORKSPACE_ID, ACCOUNT_ID, NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE, PAGEABLE)).thenReturn(notebookPage);
        when(notebookDtoConverter.convert(notebook)).thenReturn(notebookDto);

        Page<NotebookDto> result = notebookRetrieveService.retrieveAccessibleNotebooks(WORKSPACE_ID, ACCOUNT_ID, PAGE);

        assertThat(result.getContent()).containsExactly(notebookDto);
    }
}
