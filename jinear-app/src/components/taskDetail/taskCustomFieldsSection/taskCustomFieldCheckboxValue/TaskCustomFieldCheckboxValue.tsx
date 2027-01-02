import TaskCustomFieldCheckboxPill from "@/components/taskCustomFieldValueEditor/taskCustomFieldCheckboxEditor/TaskCustomFieldCheckboxPill";
import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import React from "react";
import {usePendingValueUntilTaskReloads} from "../usePendingValueUntilTaskReloads";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";

interface TaskCustomFieldCheckboxValueProps {
    taskId: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldCheckboxValue: React.FC<TaskCustomFieldCheckboxValueProps> = ({taskId, taskCustomField, values}) => {
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedChecked = values[0]?.booleanValue == true;
    const {shownValue: shownChecked, shownValueIsPending, showPendingValueAndSave} = usePendingValueUntilTaskReloads({
        savedValue: savedChecked,
        savedValueKey: `${savedChecked}`
    });

    const saveChecked = (nextChecked: boolean) => {
        showPendingValueAndSave(nextChecked, () => saveOrClearAndReturnSuccess(nextChecked ? {booleanValue: true} : null));
    };

    return (
        <TaskCustomFieldCheckboxPill
            taskCustomField={taskCustomField}
            checked={shownChecked}
            disabled={isSaving || shownValueIsPending}
            onCheckedChange={saveChecked}
        />
    );
};

export default TaskCustomFieldCheckboxValue;
