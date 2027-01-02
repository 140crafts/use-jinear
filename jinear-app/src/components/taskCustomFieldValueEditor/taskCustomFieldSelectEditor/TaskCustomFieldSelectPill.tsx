import TaskCustomFieldOptionLabelsWithColorDots
    from "@/components/taskCustomFieldOptionLabelsWithColorDots/TaskCustomFieldOptionLabelsWithColorDots";
import useTranslation from "@/locales/useTranslation";
import type {TaskCustomFieldDto, TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import React from "react";
import TaskCustomFieldPill from "../taskCustomFieldPill/TaskCustomFieldPill";
import {usePopTaskCustomFieldOptionPicker} from "./usePopTaskCustomFieldOptionPicker";

interface TaskCustomFieldSelectPillProps {
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedOptions: TaskCustomFieldOptionDto[];
    markOptionsMissingFromFieldAsDeleted?: boolean;
    disabled?: boolean;
    onPickedOptionsChange: (nextPickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => void;
}

const TaskCustomFieldSelectPill: React.FC<TaskCustomFieldSelectPillProps> = ({
                                                                                 projectIdOfTask,
                                                                                 taskCustomField,
                                                                                 pickedOptions,
                                                                                 markOptionsMissingFromFieldAsDeleted = false,
                                                                                 disabled,
                                                                                 onPickedOptionsChange
                                                                             }) => {
    const {t} = useTranslation();
    const popOptionPicker = usePopTaskCustomFieldOptionPicker({projectIdOfTask, taskCustomField, pickedOptions, onPickedOptionsChange});
    const activeOptionIds = (taskCustomField.activeOptions ?? []).map((activeOption) => activeOption.taskCustomFieldOptionId);
    const deletedOptionIds = markOptionsMissingFromFieldAsDeleted
        ? pickedOptions
            .map((pickedOption) => pickedOption.taskCustomFieldOptionId)
            .filter((pickedOptionId) => !activeOptionIds.includes(pickedOptionId))
        : [];

    const describeOption = ({taskCustomFieldOptionId, label}: TaskCustomFieldOptionDto) =>
        deletedOptionIds.includes(taskCustomFieldOptionId) ? `${label} (${t("taskCustomFieldValueOptionDeleted")})` : label;

    return (
        <TaskCustomFieldPill
            taskCustomField={taskCustomField}
            valueTextOrNullWhenEmpty={pickedOptions.length == 0 ? null : pickedOptions.map(describeOption).join(", ")}
            shownValue={<TaskCustomFieldOptionLabelsWithColorDots options={pickedOptions} deletedOptionIds={deletedOptionIds}/>}
            disabled={disabled}
            onClick={popOptionPicker}
            onClear={() => onPickedOptionsChange([])}
        />
    );
};

export default TaskCustomFieldSelectPill;
