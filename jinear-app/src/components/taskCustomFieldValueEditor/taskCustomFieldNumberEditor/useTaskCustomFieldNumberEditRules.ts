import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {MAX_DECIMAL_PLACES_OF_NUMBER_FIELD} from "@/util/taskCustomFieldTypeRules";
import type {InlineTextEditRules} from "../inlineEditableValue/useInlineTextEditing";

const NUMBER_WITH_POINT_AS_DECIMAL_SEPARATOR = /^-?\d+(\.\d+)?$/;

interface TaskCustomFieldNumberEditRulesArguments {
    taskCustomField: TaskCustomFieldDto;
    numberOrNull: number | null;
    onNumberChange: (nextNumberOrNull: number | null) => void;
}

const replaceCommaWithPointAndTrim = (editText: string) => editText.trim().replace(",", ".");

const countDecimalPlaces = (numberTextWithPoint: string) => numberTextWithPoint.split(".")[1]?.length ?? 0;

const patternOfTextThatCanBecomeANumberWhileTyping = (allowedDecimalPlaces: number) =>
    allowedDecimalPlaces == 0 ? /^-?\d*$/ : new RegExp(`^-?\\d*([.,]\\d{0,${allowedDecimalPlaces}})?$`);

export const useTaskCustomFieldNumberEditRules = ({
                                                      taskCustomField,
                                                      numberOrNull,
                                                      onNumberChange
                                                  }: TaskCustomFieldNumberEditRulesArguments): InlineTextEditRules => {
    const {t, language} = useTranslation();
    const allowedDecimalPlaces = taskCustomField.maxDecimalPlaces ?? 0;
    const textThatCanBecomeANumberWhileTyping = patternOfTextThatCanBecomeANumberWhileTyping(allowedDecimalPlaces);

    const validateEditTextAndReturnErrorOrNull = (editText: string) => {
        const numberTextWithPoint = replaceCommaWithPointAndTrim(editText);
        if (numberTextWithPoint.length == 0) {
            return taskCustomField.required ? t("taskCustomFieldValueRequiredCannotBeEmpty") : null;
        }
        if (!NUMBER_WITH_POINT_AS_DECIMAL_SEPARATOR.test(numberTextWithPoint)) {
            return t("taskCustomFieldValueNotANumber");
        }
        if (countDecimalPlaces(numberTextWithPoint) > allowedDecimalPlaces) {
            return allowedDecimalPlaces == 0
                ? t("taskCustomFieldValueWholeNumberOnly")
                : t("taskCustomFieldValueTooManyDecimalPlaces").replace("${count}", `${allowedDecimalPlaces}`);
        }
        return null;
    };

    const commitTrimmedEditText = (trimmedEditText: string) => {
        const numberTextWithPoint = replaceCommaWithPointAndTrim(trimmedEditText);
        const nextNumberOrNull = numberTextWithPoint.length == 0 ? null : Number(numberTextWithPoint);
        if (nextNumberOrNull != numberOrNull) {
            onNumberChange(nextNumberOrNull);
        }
    };

    return {
        displayTextOrNullWhenEmpty: numberOrNull?.toLocaleString(language, {
            maximumFractionDigits: MAX_DECIMAL_PLACES_OF_NUMBER_FIELD
        }) ?? null,
        initialEditText: numberOrNull == null ? "" : `${numberOrNull}`,
        inputMode: "decimal",
        typedEditTextIsAccepted: (typedEditText) => textThatCanBecomeANumberWhileTyping.test(typedEditText),
        validateEditTextAndReturnErrorOrNull,
        commitTrimmedEditText
    };
};
