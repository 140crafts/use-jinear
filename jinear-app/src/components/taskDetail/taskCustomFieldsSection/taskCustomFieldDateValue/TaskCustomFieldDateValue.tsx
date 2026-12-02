import TaskCustomFieldDateEditor from "@/components/taskCustomFieldValueEditor/taskCustomFieldDateEditor/TaskCustomFieldDateEditor";
import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import React from "react";
import {usePendingValueUntilTaskReloads} from "../usePendingValueUntilTaskReloads";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";

interface TaskCustomFieldDateValueProps {
    taskId: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldDateValue: React.FC<TaskCustomFieldDateValueProps> = ({taskId, taskCustomField, values}) => {
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedLocalDateOrNull = values[0]?.dateValue ?? null;
    const {shownValue: shownLocalDateOrNull, shownValueIsPending, showPendingValueAndSave} = usePendingValueUntilTaskReloads({
        savedValue: savedLocalDateOrNull,
        savedValueKey: savedLocalDateOrNull ?? ""
    });

    const saveLocalDate = (nextLocalDateOrNull: string | null) => {
        showPendingValueAndSave(nextLocalDateOrNull, () =>
            saveOrClearAndReturnSuccess(nextLocalDateOrNull == null ? null : {dateValue: nextLocalDateOrNull})
        );
    };

    return (
        <TaskCustomFieldDateEditor
            taskCustomField={taskCustomField}
            localDateOrNull={shownLocalDateOrNull}
            disabled={isSaving || shownValueIsPending}
            onLocalDateChange={saveLocalDate}
        />
    );
};

export default TaskCustomFieldDateValue;
