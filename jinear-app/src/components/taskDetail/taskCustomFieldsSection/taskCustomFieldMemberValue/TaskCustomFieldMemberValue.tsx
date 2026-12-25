import TaskCustomFieldMemberEditor from "@/components/taskCustomFieldValueEditor/taskCustomFieldMemberEditor/TaskCustomFieldMemberEditor";
import type {MemberShownInField} from "@/components/taskCustomFieldValueEditor/taskCustomFieldMemberEditor/useTaskCustomFieldMemberPicker";
import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import React from "react";
import {usePendingValueUntilTaskReloads} from "../usePendingValueUntilTaskReloads";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";

interface TaskCustomFieldMemberValueProps {
    taskId: string;
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldMemberValue: React.FC<TaskCustomFieldMemberValueProps> = ({taskId, projectIdOfTask, taskCustomField, values}) => {
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedMembers: MemberShownInField[] = values
        .map((value) => value.account)
        .filter((account) => account != null);
    const {shownValue: shownMembers, shownValueIsPending, showPendingValueAndSave} = usePendingValueUntilTaskReloads({
        savedValue: savedMembers,
        savedValueKey: savedMembers.map((member) => member.accountId).join(",")
    });

    const savePickedMembers = (nextPickedMembers: MemberShownInField[]) => {
        const nextPickedAccountIds = nextPickedMembers.map((member) => member.accountId);
        showPendingValueAndSave(nextPickedMembers, () =>
            saveOrClearAndReturnSuccess(nextPickedAccountIds.length == 0 ? null : {accountIds: nextPickedAccountIds})
        );
    };

    return (
        <TaskCustomFieldMemberEditor
            projectIdOfTask={projectIdOfTask}
            taskCustomField={taskCustomField}
            pickedMembers={shownMembers}
            disabled={isSaving || shownValueIsPending}
            onPickedMembersChange={savePickedMembers}
        />
    );
};

export default TaskCustomFieldMemberValue;
