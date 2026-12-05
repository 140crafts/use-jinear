import TaskCustomFieldTextEditor from "@/components/taskCustomFieldValueEditor/taskCustomFieldTextEditor/TaskCustomFieldTextEditor";
import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import React from "react";
import {usePendingValueUntilTaskReloads} from "../usePendingValueUntilTaskReloads";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";

interface TaskCustomFieldTextValueProps {
    taskId: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldTextValue: React.FC<TaskCustomFieldTextValueProps> = ({taskId, taskCustomField, values}) => {
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedTextOrNull = values[0]?.textValue ?? null;
    const {shownValue: shownTextOrNull, shownValueIsPending, showPendingValueAndSave} = usePendingValueUntilTaskReloads({
        savedValue: savedTextOrNull,
        savedValueKey: savedTextOrNull ?? ""
    });

    const saveText = (nextTextOrNull: string | null) => {
        showPendingValueAndSave(nextTextOrNull, () =>
            saveOrClearAndReturnSuccess(nextTextOrNull == null ? null : {textValue: nextTextOrNull})
        );
    };

    return (
        <TaskCustomFieldTextEditor
            taskCustomField={taskCustomField}
            textOrNull={shownTextOrNull}
            disabled={isSaving || shownValueIsPending}
            onTextChange={saveText}
        />
    );
};

export default TaskCustomFieldTextValue;
