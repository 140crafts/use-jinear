package co.jinear.core.converter.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.note.Notebook;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class NotebookDtoConverterTest extends BaseTest {

    private static final Date CREATED_DATE = new Date(1_700_000_000_000L);

    private NotebookDtoConverter notebookDtoConverter;

    @BeforeEach
    void setUp() {
        PlainAccountProfileDtoConverter plainAccountProfileDtoConverter = Mappers.getMapper(PlainAccountProfileDtoConverter.class);
        notebookDtoConverter = Mappers.getMapper(NotebookDtoConverter.class);
        ReflectionTestUtils.setField(notebookDtoConverter, "plainAccountProfileDtoConverter", plainAccountProfileDtoConverter);
    }

    @Test
    void should_map() {
        Account owner = new Account();
        owner.setAccountId("account-1");
        Notebook notebook = new Notebook();
        notebook.setNotebookId("notebook-1");
        notebook.setWorkspaceId("workspace-1");
        notebook.setOwnerId("account-1");
        notebook.setTitle("Product");
        notebook.setDescription("Product notes");
        notebook.setVisibility(NotebookVisibilityType.SHARED);
        notebook.setCreatedDate(CREATED_DATE);
        notebook.setOwner(owner);

        NotebookDto notebookDto = notebookDtoConverter.convert(notebook);

        assertThat(notebookDto.getNotebookId()).isEqualTo("notebook-1");
        assertThat(notebookDto.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(notebookDto.getOwnerId()).isEqualTo("account-1");
        assertThat(notebookDto.getTitle()).isEqualTo("Product");
        assertThat(notebookDto.getDescription()).isEqualTo("Product notes");
        assertThat(notebookDto.getVisibility()).isEqualTo(NotebookVisibilityType.SHARED);
        assertThat(notebookDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(notebookDto.getOwner().getAccountId()).isEqualTo("account-1");
    }
}
