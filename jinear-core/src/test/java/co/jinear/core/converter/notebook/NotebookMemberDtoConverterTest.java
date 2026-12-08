package co.jinear.core.converter.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.notebook.NotebookMemberDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.note.NotebookMember;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class NotebookMemberDtoConverterTest extends BaseTest {

    private NotebookMemberDtoConverter notebookMemberDtoConverter;

    @BeforeEach
    void setUp() {
        PlainAccountProfileDtoConverter plainAccountProfileDtoConverter = Mappers.getMapper(PlainAccountProfileDtoConverter.class);
        notebookMemberDtoConverter = Mappers.getMapper(NotebookMemberDtoConverter.class);
        ReflectionTestUtils.setField(notebookMemberDtoConverter, "plainAccountProfileDtoConverter", plainAccountProfileDtoConverter);
    }

    @Test
    void should_map() {
        Account account = new Account();
        account.setAccountId("account-1");
        account.setEmail("member@jinear.co");
        NotebookMember notebookMember = new NotebookMember();
        notebookMember.setNotebookMemberId("notebook-member-1");
        notebookMember.setNotebookId("notebook-1");
        notebookMember.setAccountId("account-1");
        notebookMember.setWorkspaceId("workspace-1");
        notebookMember.setAccount(account);

        NotebookMemberDto notebookMemberDto = notebookMemberDtoConverter.convert(notebookMember);

        assertThat(notebookMemberDto.getNotebookMemberId()).isEqualTo("notebook-member-1");
        assertThat(notebookMemberDto.getNotebookId()).isEqualTo("notebook-1");
        assertThat(notebookMemberDto.getAccountId()).isEqualTo("account-1");
        assertThat(notebookMemberDto.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(notebookMemberDto.getAccount().getAccountId()).isEqualTo("account-1");
        assertThat(notebookMemberDto.getAccount().getEmail()).isEqualTo("member@jinear.co");
    }
}
