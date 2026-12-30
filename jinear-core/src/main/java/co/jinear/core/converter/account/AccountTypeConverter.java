package co.jinear.core.converter.account;

import co.jinear.core.model.enumtype.account.AccountType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class AccountTypeConverter implements AttributeConverter<AccountType, Integer> {

    @Override
    public Integer convertToDatabaseColumn(AccountType accountType) {
        return Optional.ofNullable(accountType).map(AccountType::getValue).orElse(null);
    }

    @Override
    public AccountType convertToEntityAttribute(Integer integer) {
        return Arrays.stream(AccountType.values())
                .filter(accountType -> Objects.equals(accountType.getValue(), integer))
                .findFirst()
                .orElse(null);
    }
}
