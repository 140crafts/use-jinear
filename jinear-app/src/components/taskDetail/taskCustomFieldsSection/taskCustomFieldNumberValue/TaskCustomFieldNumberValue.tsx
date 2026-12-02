import TaskCustomFieldNumberEditor
    from "@/components/taskCustomFieldValueEditor/taskCustomFieldNumberEditor/TaskCustomFieldNumberEditor";
import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import React from "react";
import {usePendingValueUntilTaskReloads} from "../usePendingValueUntilTaskReloads";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";

interface TaskCustomFieldNumberValueProps {
    taskId: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldNumberValue: React.FC<TaskCustomFieldNumberValueProps> = ({taskId, taskCustomField, values}) => {
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedNumberOrNull = values[0]?.numberValue ?? null;
    const {shownValue: shownNumberOrNull, shownValueIsPending, showPendingValueAndSave} = usePendingValueUntilTaskReloads({
        savedValue: savedNumberOrNull,
        savedValueKey: `${savedNumberOrNull ?? ""}`
    });

    const saveNumber = (nextNumberOrNull: number | null) => {
        showPendingValueAndSave(nextNumberOrNull, () =>
            saveOrClearAndReturnSuccess(nextNumberOrNull == null ? null : {numberValue: nextNumberOrNull})
        );
    };

    return (
        <TaskCustomFieldNumberEditor
            taskCustomField={taskCustomField}
            numberOrNull={shownNumberOrNull}
            disabled={isSaving || shownValueIsPending}
            onNumberChange={saveNumber}
        />
    );
};

export default TaskCustomFieldNumberValue;
