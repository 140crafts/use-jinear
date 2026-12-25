import type {TaskCustomFieldDto, TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {OPTION_COLOR_WHEN_NONE_IS_SET} from "@/util/taskCustomFieldOptionColors";
import cn from "classnames";
import React from "react";
import TaskCustomFieldValueButton from "../taskCustomFieldValueButton/TaskCustomFieldValueButton";
import styles from "./TaskCustomFieldSelectEditor.module.css";
import {usePopTaskCustomFieldOptionPicker} from "./usePopTaskCustomFieldOptionPicker";

interface TaskCustomFieldSelectEditorProps {
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedOptions: TaskCustomFieldOptionDto[];
    markOptionsMissingFromFieldAsDeleted: boolean;
    disabled: boolean;
    onPickedOptionsChange: (nextPickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => void;
}

const TaskCustomFieldSelectEditor: React.FC<TaskCustomFieldSelectEditorProps> = ({
                                                                                     projectIdOfTask,
                                                                                     taskCustomField,
                                                                                     pickedOptions,
                                                                                     markOptionsMissingFromFieldAsDeleted,
                                                                                     disabled,
                                                                                     onPickedOptionsChange
                                                                                 }) => {
    const {t} = useTranslation();
    const popOptionPicker = usePopTaskCustomFieldOptionPicker({projectIdOfTask, taskCustomField, pickedOptions, onPickedOptionsChange});
    const activeOptionIds = new Set(
        (taskCustomField.activeOptions ?? []).map((taskCustomFieldOption) => taskCustomFieldOption.taskCustomFieldOptionId)
    );

    return (
        <TaskCustomFieldValueButton shownValueIsEmpty={pickedOptions.length == 0} disabled={disabled} onClick={popOptionPicker}>
            <span className={styles.pickedOptionList}>
                {pickedOptions.map((pickedOption) => {
                    const optionIsDeleted = markOptionsMissingFromFieldAsDeleted
                        && !activeOptionIds.has(pickedOption.taskCustomFieldOptionId);
                    return (
                        <span key={pickedOption.taskCustomFieldOptionId} className={styles.optionWithDeletedHint}>
                            <span className={cn(styles.optionBox, optionIsDeleted && styles.deletedOptionBox)}>
                                <i
                                    className={styles.optionColorDot}
                                    style={{backgroundColor: `#${pickedOption.color ?? OPTION_COLOR_WHEN_NONE_IS_SET}`}}
                                />
                                {pickedOption.label}
                            </span>
                            {optionIsDeleted && <span className={styles.deletedHint}>{t("taskCustomFieldValueOptionDeleted")}</span>}
                        </span>
                    );
                })}
            </span>
        </TaskCustomFieldValueButton>
    );
};

export default TaskCustomFieldSelectEditor;
