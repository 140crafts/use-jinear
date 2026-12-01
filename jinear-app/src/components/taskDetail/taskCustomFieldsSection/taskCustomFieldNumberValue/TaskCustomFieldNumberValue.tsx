import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {MAX_DECIMAL_PLACES_OF_NUMBER_FIELD} from "@/util/taskCustomFieldTypeRules";
import React from "react";
import InlineEditableValue from "../inlineEditableValue/InlineEditableValue";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";

const NUMBER_WITH_POINT_AS_DECIMAL_SEPARATOR = /^-?\d+(\.\d+)?$/;

interface TaskCustomFieldNumberValueProps {
    taskId: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const replaceCommaWithPointAndTrim = (editText: string) => editText.trim().replace(",", ".");

const countDecimalPlaces = (numberTextWithPoint: string) => numberTextWithPoint.split(".")[1]?.length ?? 0;

const patternOfTextThatCanBecomeANumberWhileTyping = (allowedDecimalPlaces: number) =>
    allowedDecimalPlaces == 0 ? /^-?\d*$/ : new RegExp(`^-?\\d*([.,]\\d{0,${allowedDecimalPlaces}})?$`);

const TaskCustomFieldNumberValue: React.FC<TaskCustomFieldNumberValueProps> = ({taskId, taskCustomField, values}) => {
    const {t, language} = useTranslation();
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedNumberOrNull = values[0]?.numberValue ?? null;
    const allowedDecimalPlaces = taskCustomField.maxDecimalPlaces ?? 0;
    const textThatCanBecomeANumberWhileTyping = patternOfTextThatCanBecomeANumberWhileTyping(allowedDecimalPlaces);
    const savedNumberAsEditText = savedNumberOrNull == null ? "" : `${savedNumberOrNull}`;
    const savedNumberFormattedForLanguage = savedNumberOrNull?.toLocaleString(language, {
        maximumFractionDigits: MAX_DECIMAL_PLACES_OF_NUMBER_FIELD
    }) ?? null;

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

    const commitEditTextAndReturnSuccess = (editText: string) => {
        const numberTextWithPoint = replaceCommaWithPointAndTrim(editText);
        return saveOrClearAndReturnSuccess(numberTextWithPoint.length == 0 ? null : {numberValue: Number(numberTextWithPoint)});
    };

    return (
        <InlineEditableValue
            key={savedNumberAsEditText}
            displayTextOrNullWhenEmpty={savedNumberFormattedForLanguage}
            initialEditText={savedNumberAsEditText}
            inputMode="decimal"
            disabled={isSaving}
            typedEditTextIsAccepted={(typedEditText) => textThatCanBecomeANumberWhileTyping.test(typedEditText)}
            validateEditTextAndReturnErrorOrNull={validateEditTextAndReturnErrorOrNull}
            commitEditTextAndReturnSuccess={commitEditTextAndReturnSuccess}
        />
    );
};

export default TaskCustomFieldNumberValue;
