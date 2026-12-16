package co.jinear.core.service.note.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notebook.NotebookMemberDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.notebook.NotebookMemberDto;
import co.jinear.core.model.entity.note.NotebookMember;
import co.jinear.core.repository.notebook.NotebookMemberRepository;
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

class NotebookMemberRetrieveServiceTest extends BaseTest {

    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final int PAGE = 1;
    private static final Pageable PAGEABLE = PageRequest.of(PAGE, 50);

    @Mock
    private NotebookMemberRepository notebookMemberRepository;
    @Mock
    private NotebookMemberDtoConverter notebookMemberDtoConverter;

    private NotebookMemberRetrieveService notebookMemberRetrieveService;

    @BeforeEach
    void setUp() {
        notebookMemberRetrieveService = new NotebookMemberRetrieveService(
                notebookMemberRepository,
                notebookMemberDtoConverter
        );
    }

    @Test
    void should_retrieve_active_membership_entity() {
        NotebookMember notebookMember = new NotebookMember();
        when(notebookMemberRepository.findFirstByAccountIdAndNotebookIdAndPassiveIdIsNull(ACCOUNT_ID, NOTEBOOK_ID)).thenReturn(Optional.of(notebookMember));

        NotebookMember result = notebookMemberRetrieveService.retrieveEntity(ACCOUNT_ID, NOTEBOOK_ID);

        assertThat(result).isSameAs(notebookMember);
    }

    @Test
    void should_throw_exception_when_account_is_not_a_member() {
        when(notebookMemberRepository.findFirstByAccountIdAndNotebookIdAndPassiveIdIsNull(ACCOUNT_ID, NOTEBOOK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notebookMemberRetrieveService.retrieveEntity(ACCOUNT_ID, NOTEBOOK_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_tell_whether_account_is_an_active_member() {
        when(notebookMemberRepository.existsByAccountIdAndNotebookIdAndPassiveIdIsNull(ACCOUNT_ID, NOTEBOOK_ID)).thenReturn(true);

        boolean isMember = notebookMemberRetrieveService.isNotebookMember(ACCOUNT_ID, NOTEBOOK_ID);

        assertThat(isMember).isTrue();
    }

    @Test
    void should_retrieve_active_members_page_of_fifty() {
        NotebookMember notebookMember = new NotebookMember();
        NotebookMemberDto notebookMemberDto = new NotebookMemberDto();
        Page<NotebookMember> notebookMemberPage = new PageImpl<>(List.of(notebookMember), PAGEABLE, 51);
        when(notebookMemberRepository.findAllByNotebookIdAndPassiveIdIsNull(NOTEBOOK_ID, PAGEABLE)).thenReturn(notebookMemberPage);
        when(notebookMemberDtoConverter.convert(notebookMember)).thenReturn(notebookMemberDto);

        Page<NotebookMemberDto> result = notebookMemberRetrieveService.retrieveNotebookMembers(NOTEBOOK_ID, PAGE);

        assertThat(result.getContent()).containsExactly(notebookMemberDto);
        assertThat(result.getTotalElements()).isEqualTo(51L);
    }
}
