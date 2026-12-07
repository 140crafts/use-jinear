import type {TaskCustomFieldDto, TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {
    scopeOfTaskCustomField,
    useInitializeCustomFieldOptionMutation,
    useRemoveCustomFieldOptionKeepingTaskValuesMutation,
    useReorderCustomFieldOptionsMutation,
    useUpdateCustomFieldOptionLabelAndColorMutation
} from "@/store/api/taskCustomFieldApi";
import {closeDialogModal, popDialogModal} from "@/store/slice/modalSlice";
import {OPTION_COLOR_WHEN_NONE_IS_SET, pickColorOfNewOptionAtPosition} from "@/util/taskCustomFieldOptionColors";
import React from "react";
import TaskCustomFieldOptionListEditor, {
    type EditableTaskCustomFieldOption
} from "../taskCustomFieldOptionListEditor/TaskCustomFieldOptionListEditor";

interface SavedOptionsOfExistingFieldEditorProps {
    taskCustomField: TaskCustomFieldDto;
}

const mapSavedOptionToEditableOption = (taskCustomFieldOption: TaskCustomFieldOptionDto): EditableTaskCustomFieldOption => ({
    optionKey: taskCustomFieldOption.taskCustomFieldOptionId,
    label: taskCustomFieldOption.label,
    color: taskCustomFieldOption.color ?? OPTION_COLOR_WHEN_NONE_IS_SET
});

const SavedOptionsOfExistingFieldEditor: React.FC<SavedOptionsOfExistingFieldEditorProps> = ({taskCustomField}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const taskCustomFieldId = taskCustomField.taskCustomFieldId;
    const taskCustomFieldScope = scopeOfTaskCustomField(taskCustomField);
    const savedOptions = taskCustomField.activeOptions ?? [];

    const [initializeCustomFieldOption] = useInitializeCustomFieldOptionMutation();
    const [updateCustomFieldOptionLabelAndColor] = useUpdateCustomFieldOptionLabelAndColorMutation();
    const [removeCustomFieldOptionKeepingTaskValues, {isLoading: isRemoveOptionLoading}] = useRemoveCustomFieldOptionKeepingTaskValuesMutation();
    const [reorderCustomFieldOptions] = useReorderCustomFieldOptionsMutation();

    const addSavedOption = (label: string) => {
        initializeCustomFieldOption({
            taskCustomFieldScope,
            taskCustomFieldId,
            taskCustomFieldOptionRequest: {label, color: pickColorOfNewOptionAtPosition(savedOptions.length)}
        });
    };

    const updateSavedOption = (taskCustomFieldOptionId: string, changedValues: { label?: string; color?: string }) => {
        const savedOption = savedOptions.find((option) => option.taskCustomFieldOptionId == taskCustomFieldOptionId);
        if (!savedOption) {
            return;
        }
        updateCustomFieldOptionLabelAndColor({
            taskCustomFieldScope,
            taskCustomFieldId,
            taskCustomFieldOptionId,
            taskCustomFieldOptionRequest: {
                label: changedValues.label ?? savedOption.label,
                color: changedValues.color ?? savedOption.color
            }
        });
    };

    const removeSavedOptionKeepingTaskValues = (taskCustomFieldOptionId: string) => {
        removeCustomFieldOptionKeepingTaskValues({taskCustomFieldScope, taskCustomFieldId, taskCustomFieldOptionId});
        dispatch(closeDialogModal());
    };

    const popRemoveSavedOptionDialog = (taskCustomFieldOptionId: string) => {
        dispatch(
            popDialogModal({
                visible: true,
                title: t("taskCustomFieldOptionRemoveAreYouSureTitle"),
                content: t("taskCustomFieldOptionRemoveAreYouSureText"),
                confirmButtonLabel: t("taskCustomFieldOptionRemoveAreYouSureConfirmLabel"),
                onConfirm: () => removeSavedOptionKeepingTaskValues(taskCustomFieldOptionId)
            })
        );
    };

    const submitOrderedSavedOptionIds = (orderedTaskCustomFieldOptionIds: string[]) => {
        reorderCustomFieldOptions({
            taskCustomFieldScope,
            taskCustomFieldId,
            taskCustomFieldOptionReorderRequest: {orderedTaskCustomFieldOptionIds}
        });
    };

    return (
        <TaskCustomFieldOptionListEditor
            options={savedOptions.map(mapSavedOptionToEditableOption)}
            disabled={isRemoveOptionLoading}
            addOption={addSavedOption}
            changeOptionLabel={(taskCustomFieldOptionId, label) => updateSavedOption(taskCustomFieldOptionId, {label})}
            changeOptionColor={(taskCustomFieldOptionId, color) => updateSavedOption(taskCustomFieldOptionId, {color})}
            removeOption={popRemoveSavedOptionDialog}
            submitOrderedOptionKeys={submitOrderedSavedOptionIds}
        />
    );
};

export default SavedOptionsOfExistingFieldEditor;
