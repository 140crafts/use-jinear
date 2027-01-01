import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {MAX_DECIMAL_PLACES_OF_NUMBER_FIELD} from "@/util/taskCustomFieldTypeRules";
import type {InlineTextEditRules} from "../inlineEditableValue/useInlineTextEditing";
import {convertNumberTextToNumberOrNull, useNumberTextRules} from "./useNumberTextRules";

interface TaskCustomFieldNumberEditRulesArguments {
    taskCustomField: TaskCustomFieldDto;
    numberOrNull: number | null;
    onNumberChange: (nextNumberOrNull: number | null) => void;
}

export const useTaskCustomFieldNumberEditRules = ({
                                                      taskCustomField,
                                                      numberOrNull,
                                                      onNumberChange
                                                  }: TaskCustomFieldNumberEditRulesArguments): InlineTextEditRules => {
    const {language} = useTranslation();
    const initialEditText = numberOrNull == null ? "" : `${numberOrNull}`;
    const {isTypedTextAccepted, validateAndReturnErrorOrNull} = useNumberTextRules({
        allowedDecimalPlaces: taskCustomField.maxDecimalPlaces ?? 0,
        initialText: initialEditText,
        isRequired: taskCustomField.required
    });

    const commitTrimmedEditText = (trimmedEditText: string) => {
        const nextNumberOrNull = convertNumberTextToNumberOrNull(trimmedEditText);
        if (nextNumberOrNull != numberOrNull) {
            onNumberChange(nextNumberOrNull);
        }
    };

    return {
        displayTextOrNullWhenEmpty: numberOrNull?.toLocaleString(language, {
            maximumFractionDigits: MAX_DECIMAL_PLACES_OF_NUMBER_FIELD
        }) ?? null,
        initialEditText,
        inputMode: "decimal",
        typedEditTextIsAccepted: isTypedTextAccepted,
        validateEditTextAndReturnErrorOrNull: validateAndReturnErrorOrNull,
        commitTrimmedEditText
    };
};
