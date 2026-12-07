import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import TaskCustomFieldPill from "../taskCustomFieldPill/TaskCustomFieldPill";
import {type MemberShownInField, useTaskCustomFieldMemberPicker} from "./useTaskCustomFieldMemberPicker";

interface TaskCustomFieldMemberPillProps {
    teamIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedMembers: MemberShownInField[];
    onPickedMembersChange: (nextPickedMembers: MemberShownInField[]) => void;
}

const TaskCustomFieldMemberPill: React.FC<TaskCustomFieldMemberPillProps> = ({
                                                                                 teamIdOfTask,
                                                                                 taskCustomField,
                                                                                 pickedMembers,
                                                                                 onPickedMembersChange
                                                                             }) => {
    const {popMemberPicker, teamMembersAreLoaded} = useTaskCustomFieldMemberPicker({
        teamIdOfTask,
        taskCustomField,
        pickedMembers,
        onPickedMembersChange
    });
    const usernamesOfPickedMembers = pickedMembers.map((pickedMember) => pickedMember.username).join(", ");

    return (
        <TaskCustomFieldPill
            taskCustomField={taskCustomField}
            shownValueOrNullWhenEmpty={pickedMembers.length == 0 ? null : usernamesOfPickedMembers}
            disabled={!teamMembersAreLoaded}
            onClick={popMemberPicker}
            onClear={() => onPickedMembersChange([])}
        />
    );
};

export default TaskCustomFieldMemberPill;
