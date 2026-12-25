package co.jinear.core.converter.account;

import co.jinear.core.model.enumtype.account.AccountFlagType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class AccountFlagTypeConverter implements AttributeConverter<AccountFlagType, Integer> {

    @Override
    public Integer convertToDatabaseColumn(AccountFlagType accountFlagType) {
        return Optional.ofNullable(accountFlagType).map(AccountFlagType::getValue).orElse(null);
    }

    @Override
    public AccountFlagType convertToEntityAttribute(Integer integer) {
        return Arrays.stream(AccountFlagType.values())
                .filter(accountFlagType -> Objects.equals(accountFlagType.getValue(), integer))
                .findFirst()
                .orElse(null);
    }
}
