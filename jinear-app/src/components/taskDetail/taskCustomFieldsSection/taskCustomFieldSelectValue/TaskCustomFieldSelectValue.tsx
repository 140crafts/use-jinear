import type {TaskCustomFieldDto, TaskCustomFieldOptionDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {popTaskCustomFieldOptionPickerModal} from "@/store/slice/modalSlice";
import {OPTION_COLOR_WHEN_NONE_IS_SET} from "@/util/taskCustomFieldOptionColors";
import cn from "classnames";
import React from "react";
import TaskCustomFieldValueButton from "../taskCustomFieldValueButton/TaskCustomFieldValueButton";
import {usePendingValueUntilTaskReloads} from "../usePendingValueUntilTaskReloads";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";
import styles from "./TaskCustomFieldSelectValue.module.css";

interface TaskCustomFieldSelectValueProps {
    taskId: string;
    teamIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldSelectValue: React.FC<TaskCustomFieldSelectValueProps> = ({taskId, teamIdOfTask, taskCustomField, values}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedOptions = values
        .map((value) => value.option)
        .filter((option) => option != null);
    const {shownValue: shownOptions, shownValueIsPending, showPendingValueAndSave} = usePendingValueUntilTaskReloads<TaskCustomFieldOptionDto[]>({
        savedValue: savedOptions,
        savedValueKey: savedOptions.map((option) => option.taskCustomFieldOptionId).join(",")
    });
    const activeOptionIds = new Set(
        (taskCustomField.activeOptions ?? []).map((taskCustomFieldOption) => taskCustomFieldOption.taskCustomFieldOptionId)
    );

    const popOptionPicker = () => {
        const savePickedOptions = (pickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => {
            const pickedOptionIds = pickedOptionsInFieldOrder.map((option) => option.taskCustomFieldOptionId);
            showPendingValueAndSave(pickedOptionsInFieldOrder, () =>
                saveOrClearAndReturnSuccess(pickedOptionIds.length == 0 ? null : {optionIds: pickedOptionIds})
            );
        };
        dispatch(popTaskCustomFieldOptionPickerModal({
            visible: true,
            teamIdOfTask,
            taskCustomFieldId: taskCustomField.taskCustomFieldId,
            initiallyPickedOptionIds: shownOptions.map((option) => option.taskCustomFieldOptionId),
            onSubmitPickedOptions: savePickedOptions
        }));
    };

    return (
        <TaskCustomFieldValueButton shownValueIsEmpty={shownOptions.length == 0} disabled={isSaving} onClick={popOptionPicker}>
            <span className={styles.pickedOptionList}>
                {shownOptions.map((shownOption) => {
                    const optionIsDeleted = !shownValueIsPending && !activeOptionIds.has(shownOption.taskCustomFieldOptionId);
                    return (
                        <span key={shownOption.taskCustomFieldOptionId} className={styles.optionWithDeletedHint}>
                            <span className={cn(styles.optionPill, optionIsDeleted && styles.deletedOptionPill)}>
                                <i
                                    className={styles.optionColorDot}
                                    style={{backgroundColor: `#${shownOption.color ?? OPTION_COLOR_WHEN_NONE_IS_SET}`}}
                                />
                                {shownOption.label}
                            </span>
                            {optionIsDeleted && <span className={styles.deletedHint}>{t("taskCustomFieldValueOptionDeleted")}</span>}
                        </span>
                    );
                })}
            </span>
        </TaskCustomFieldValueButton>
    );
};

export default TaskCustomFieldSelectValue;
