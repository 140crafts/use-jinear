import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import TaskCustomFieldPill from "../taskCustomFieldPill/TaskCustomFieldPill";
import {type MemberShownInField, useTaskCustomFieldMemberPicker} from "./useTaskCustomFieldMemberPicker";

interface TaskCustomFieldMemberPillProps {
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedMembers: MemberShownInField[];
    disabled?: boolean;
    onPickedMembersChange: (nextPickedMembers: MemberShownInField[]) => void;
}

const TaskCustomFieldMemberPill: React.FC<TaskCustomFieldMemberPillProps> = ({
                                                                                 projectIdOfTask,
                                                                                 taskCustomField,
                                                                                 pickedMembers,
                                                                                 disabled = false,
                                                                                 onPickedMembersChange
                                                                             }) => {
    const {popMemberPicker, projectMembersAreLoaded} = useTaskCustomFieldMemberPicker({
        projectIdOfTask,
        taskCustomField,
        pickedMembers,
        onPickedMembersChange
    });
    const usernamesOfPickedMembers = pickedMembers.map((pickedMember) => pickedMember.username).join(", ");

    return (
        <TaskCustomFieldPill
            taskCustomField={taskCustomField}
            valueTextOrNullWhenEmpty={pickedMembers.length == 0 ? null : usernamesOfPickedMembers}
            disabled={disabled || !projectMembersAreLoaded}
            onClick={popMemberPicker}
            onClear={() => onPickedMembersChange([])}
        />
    );
};

export default TaskCustomFieldMemberPill;
