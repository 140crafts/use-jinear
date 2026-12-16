package co.jinear.core.converter.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.material.MaterialAccessDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.material.MaterialAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class MaterialAccessDtoConverterTest extends BaseTest {

    private static final String MATERIAL_ACCESS_ID = "material-access-1";
    private static final String MATERIAL_ID = "material-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private PlainAccountProfileDtoConverter plainAccountProfileDtoConverter;

    private MaterialAccessDtoConverter materialAccessDtoConverter;

    @BeforeEach
    void setUp() {
        materialAccessDtoConverter = new MaterialAccessDtoConverterImpl();
        ReflectionTestUtils.setField(materialAccessDtoConverter, "plainAccountProfileDtoConverter", plainAccountProfileDtoConverter);
    }

    @Test
    void should_map_access_with_the_profile_of_the_account() {
        Date createdDate = new Date(1_000L);
        Account account = new Account();
        PlainAccountProfileDto accountProfileDto = new PlainAccountProfileDto();
        MaterialAccess materialAccess = new MaterialAccess();
        materialAccess.setMaterialAccessId(MATERIAL_ACCESS_ID);
        materialAccess.setMaterialId(MATERIAL_ID);
        materialAccess.setAccountId(ACCOUNT_ID);
        materialAccess.setCreatedDate(createdDate);
        materialAccess.setPassiveId(PASSIVE_ID);
        materialAccess.setAccount(account);
        when(plainAccountProfileDtoConverter.map(account)).thenReturn(accountProfileDto);

        MaterialAccessDto result = materialAccessDtoConverter.map(materialAccess);

        assertThat(result.getMaterialAccessId()).isEqualTo(MATERIAL_ACCESS_ID);
        assertThat(result.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(result.getAccount()).isSameAs(accountProfileDto);
    }

    @Test
    void should_map_null_access_to_null() {
        MaterialAccessDto result = materialAccessDtoConverter.map(null);

        assertThat(result).isNull();
    }
}
