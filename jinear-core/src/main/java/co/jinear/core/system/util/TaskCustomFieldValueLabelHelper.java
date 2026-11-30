package co.jinear.core.system.util;

import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import lombok.experimental.UtilityClass;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

@UtilityClass
public class TaskCustomFieldValueLabelHelper {

    public static String optionIdOrAccountIdOf(TaskCustomFieldValueDto value) {
        return Optional.ofNullable(value.getOptionId()).orElse(value.getAccountId());
    }

    public static String labelOf(TaskCustomFieldValueDto value) {
        if (Objects.nonNull(value.getOptionId())) {
            return Optional.ofNullable(value.getOption()).map(TaskCustomFieldOptionDto::getLabel).orElse(null);
        }
        if (Objects.nonNull(value.getAccountId())) {
            return Optional.ofNullable(value.getAccount()).map(PlainAccountProfileDto::getUsername).orElse(null);
        }
        if (Objects.nonNull(value.getNumberValue())) {
            return numberLabel(value.getNumberValue());
        }
        if (Objects.nonNull(value.getDateValue())) {
            return dateLabel(value.getDateValue());
        }
        if (Objects.nonNull(value.getBooleanValue())) {
            return String.valueOf(value.getBooleanValue());
        }
        return value.getTextValue();
    }

    public static boolean isOptionDeleted(TaskCustomFieldValueDto value) {
        return Optional.ofNullable(value.getOption())
                .map(TaskCustomFieldOptionDto::getPassiveId)
                .isPresent();
    }

    private static String numberLabel(BigDecimal number) {
        return number.stripTrailingZeros().toPlainString();
    }

    private static String dateLabel(LocalDate date) {
        return date.toString();
    }
}
