import ProfilePhoto from "@/components/profilePhoto";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import TaskCustomFieldValueButton from "../taskCustomFieldValueButton/TaskCustomFieldValueButton";
import styles from "./TaskCustomFieldMemberEditor.module.css";
import {type MemberShownInField, useTaskCustomFieldMemberPicker} from "./useTaskCustomFieldMemberPicker";

interface TaskCustomFieldMemberEditorProps {
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedMembers: MemberShownInField[];
    disabled: boolean;
    onPickedMembersChange: (nextPickedMembers: MemberShownInField[]) => void;
}

const TaskCustomFieldMemberEditor: React.FC<TaskCustomFieldMemberEditorProps> = ({
                                                                                     projectIdOfTask,
                                                                                     taskCustomField,
                                                                                     pickedMembers,
                                                                                     disabled,
                                                                                     onPickedMembersChange
                                                                                 }) => {
    const {popMemberPicker, projectMembersAreLoaded} = useTaskCustomFieldMemberPicker({
        projectIdOfTask,
        taskCustomField,
        pickedMembers,
        onPickedMembersChange
    });

    return (
        <TaskCustomFieldValueButton
            shownValueIsEmpty={pickedMembers.length == 0}
            disabled={disabled || !projectMembersAreLoaded}
            onClick={popMemberPicker}
        >
            <span className={styles.memberList}>
                {pickedMembers.map((pickedMember) => (
                    <span key={pickedMember.accountId} className={styles.member}>
                        <ProfilePhoto
                            boringAvatarKey={pickedMember.accountId}
                            url={pickedMember.profilePicture?.url}
                            wrapperClassName={styles.profilePhoto}
                        />
                        <b>{pickedMember.username}</b>
                    </span>
                ))}
            </span>
        </TaskCustomFieldValueButton>
    );
};

export default TaskCustomFieldMemberEditor;
