package co.jinear.core.converter.token;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.entity.token.Token;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.vo.token.GenerateTokenVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class TokenConverterTest extends BaseTest {

    private static final String TOKEN_ID = "token-1";
    private static final String RELATED_OBJECT = "user@jinear.test";
    private static final String UNIQUE_TOKEN = "unique-token-1";
    private static final String COMMON_TOKEN = "123456";
    private static final String ADDITIONAL_DATA = "{\"key\":\"value\"}";
    private static final Long EXPIRES_AT = 4_102_444_800_000L;
    private static final String PASSIVE_ID = "passive-1";
    private static final Date CREATED_DATE = new Date(1_767_261_600_000L);
    private static final Date LAST_UPDATED_DATE = new Date(1_767_265_200_000L);

    private final TokenConverter tokenConverter = Mappers.getMapper(TokenConverter.class);

    @Test
    void should_map_generate_token_vo_without_expiry() {
        GenerateTokenVo generateTokenVo = GenerateTokenVo.builder()
                .relatedObject(RELATED_OBJECT)
                .tokenType(TokenType.RESET_PASSWORD)
                .uniqueToken(UNIQUE_TOKEN)
                .commonToken(COMMON_TOKEN)
                .additionalData(ADDITIONAL_DATA)
                .ttl(1000L)
                .build();

        Token token = tokenConverter.map(generateTokenVo);

        assertThat(token.getRelatedObject()).isEqualTo(RELATED_OBJECT);
        assertThat(token.getTokenType()).isEqualTo(TokenType.RESET_PASSWORD);
        assertThat(token.getUniqueToken()).isEqualTo(UNIQUE_TOKEN);
        assertThat(token.getCommonToken()).isEqualTo(COMMON_TOKEN);
        assertThat(token.getAdditionalData()).isEqualTo(ADDITIONAL_DATA);
        assertThat(token.getTokenId()).isNull();
        assertThat(token.getExpiresAt()).isNull();
    }

    @Test
    void should_map_token_entity() {
        Token token = new Token();
        token.setTokenId(TOKEN_ID);
        token.setRelatedObject(RELATED_OBJECT);
        token.setTokenType(TokenType.EMAIL_LOGIN);
        token.setUniqueToken(UNIQUE_TOKEN);
        token.setCommonToken(COMMON_TOKEN);
        token.setAdditionalData(ADDITIONAL_DATA);
        token.setExpiresAt(EXPIRES_AT);
        token.setCreatedDate(CREATED_DATE);
        token.setLastUpdatedDate(LAST_UPDATED_DATE);
        token.setPassiveId(PASSIVE_ID);

        TokenDto tokenDto = tokenConverter.map(token);

        assertThat(tokenDto.getTokenId()).isEqualTo(TOKEN_ID);
        assertThat(tokenDto.getRelatedObject()).isEqualTo(RELATED_OBJECT);
        assertThat(tokenDto.getTokenType()).isEqualTo(TokenType.EMAIL_LOGIN);
        assertThat(tokenDto.getUniqueToken()).isEqualTo(UNIQUE_TOKEN);
        assertThat(tokenDto.getCommonToken()).isEqualTo(COMMON_TOKEN);
        assertThat(tokenDto.getAdditionalData()).isEqualTo(ADDITIONAL_DATA);
        assertThat(tokenDto.getExpiresAt()).isEqualTo(EXPIRES_AT);
        assertThat(tokenDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(tokenDto.getLastUpdatedDate()).isEqualTo(LAST_UPDATED_DATE);
        assertThat(tokenDto.getPassiveId()).isEqualTo(PASSIVE_ID);
    }
}
