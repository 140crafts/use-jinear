import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import InlineEditableValue from "../inlineEditableValue/InlineEditableValue";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";

const MAX_TEXT_VALUE_LENGTH = 1024;

interface TaskCustomFieldTextValueProps {
    taskId: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldTextValue: React.FC<TaskCustomFieldTextValueProps> = ({taskId, taskCustomField, values}) => {
    const {t} = useTranslation();
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedText = values[0]?.textValue ?? "";

    const validateEditTextAndReturnErrorOrNull = (editText: string) =>
        taskCustomField.required && editText.trim().length == 0 ? t("taskCustomFieldValueRequiredCannotBeEmpty") : null;

    const commitEditTextAndReturnSuccess = (editText: string) =>
        saveOrClearAndReturnSuccess(editText.length == 0 ? null : {textValue: editText});

    return (
        <InlineEditableValue
            key={savedText}
            displayTextOrNullWhenEmpty={savedText || null}
            initialEditText={savedText}
            inputMode="text"
            maxLength={MAX_TEXT_VALUE_LENGTH}
            disabled={isSaving}
            validateEditTextAndReturnErrorOrNull={validateEditTextAndReturnErrorOrNull}
            commitEditTextAndReturnSuccess={commitEditTextAndReturnSuccess}
        />
    );
};

export default TaskCustomFieldTextValue;
