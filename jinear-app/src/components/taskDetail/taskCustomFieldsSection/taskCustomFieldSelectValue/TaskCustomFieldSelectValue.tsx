import TaskCustomFieldSelectEditor
    from "@/components/taskCustomFieldValueEditor/taskCustomFieldSelectEditor/TaskCustomFieldSelectEditor";
import type {TaskCustomFieldDto, TaskCustomFieldOptionDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import React from "react";
import {usePendingValueUntilTaskReloads} from "../usePendingValueUntilTaskReloads";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";

interface TaskCustomFieldSelectValueProps {
    taskId: string;
    teamIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldSelectValue: React.FC<TaskCustomFieldSelectValueProps> = ({taskId, teamIdOfTask, taskCustomField, values}) => {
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

    const savePickedOptions = (nextPickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => {
        const nextPickedOptionIds = nextPickedOptionsInFieldOrder.map((option) => option.taskCustomFieldOptionId);
        showPendingValueAndSave(nextPickedOptionsInFieldOrder, () =>
            saveOrClearAndReturnSuccess(nextPickedOptionIds.length == 0 ? null : {optionIds: nextPickedOptionIds})
        );
    };

    return (
        <TaskCustomFieldSelectEditor
            teamIdOfTask={teamIdOfTask}
            taskCustomField={taskCustomField}
            pickedOptions={shownOptions}
            markOptionsMissingFromFieldAsDeleted={!shownValueIsPending}
            disabled={isSaving || shownValueIsPending}
            onPickedOptionsChange={savePickedOptions}
        />
    );
};

export default TaskCustomFieldSelectValue;
