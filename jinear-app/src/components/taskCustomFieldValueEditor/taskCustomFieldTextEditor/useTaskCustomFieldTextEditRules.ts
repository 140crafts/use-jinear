import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import type {InlineTextEditRules} from "../inlineEditableValue/useInlineTextEditing";

const MAX_TEXT_VALUE_LENGTH = 1024;

interface TaskCustomFieldTextEditRulesArguments {
    taskCustomField: TaskCustomFieldDto;
    textOrNull: string | null;
    onTextChange: (nextTextOrNull: string | null) => void;
}

export const useTaskCustomFieldTextEditRules = ({
                                                    taskCustomField,
                                                    textOrNull,
                                                    onTextChange
                                                }: TaskCustomFieldTextEditRulesArguments): InlineTextEditRules => {
    const {t} = useTranslation();

    return {
        displayTextOrNullWhenEmpty: textOrNull || null,
        initialEditText: textOrNull ?? "",
        inputMode: "text",
        maxLength: MAX_TEXT_VALUE_LENGTH,
        validateEditTextAndReturnErrorOrNull: (editText) =>
            taskCustomField.required && editText.trim().length == 0 ? t("taskCustomFieldValueRequiredCannotBeEmpty") : null,
        commitTrimmedEditText: (trimmedEditText) => onTextChange(trimmedEditText.length == 0 ? null : trimmedEditText)
    };
};
