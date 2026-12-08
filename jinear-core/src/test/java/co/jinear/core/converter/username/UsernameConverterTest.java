package co.jinear.core.converter.username;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.username.UsernameDto;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.username.UsernameRelatedObjectType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class UsernameConverterTest extends BaseTest {

    private final UsernameConverter usernameConverter = Mappers.getMapper(UsernameConverter.class);

    @Test
    void should_map() {
        Username username = new Username();
        username.setUsernameId("username-1");
        username.setUsername("user");
        username.setRelatedObjectId("account-1");
        username.setRelatedObjectType(UsernameRelatedObjectType.ACCOUNT);

        UsernameDto usernameDto = usernameConverter.map(username);

        assertThat(usernameDto.getUsername()).isEqualTo("user");
        assertThat(usernameDto.getRelatedObjectId()).isEqualTo("account-1");
        assertThat(usernameDto.getRelatedObjectType()).isEqualTo(UsernameRelatedObjectType.ACCOUNT);
    }
}
