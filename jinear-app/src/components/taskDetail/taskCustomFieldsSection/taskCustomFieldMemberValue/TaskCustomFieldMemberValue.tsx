import ProfilePhoto from "@/components/profilePhoto";
import type {AccessibleMediaDto, TaskCustomFieldDto, TaskCustomFieldValueDto, TeamMemberDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {useRetrieveTeamMembersQuery} from "@/store/api/teamMemberApi";
import {popTeamMemberPickerModal} from "@/store/slice/modalSlice";
import {idListsHaveSameIdsInAnyOrder} from "@/util/idListsHaveSameIdsInAnyOrder";
import React from "react";
import toast from "react-hot-toast";
import TaskCustomFieldValueButton from "../taskCustomFieldValueButton/TaskCustomFieldValueButton";
import {usePendingValueUntilTaskReloads} from "../usePendingValueUntilTaskReloads";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";
import styles from "./TaskCustomFieldMemberValue.module.css";

interface TaskCustomFieldMemberValueProps {
    taskId: string;
    teamIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

interface MemberShownInField {
    accountId: string;
    username?: string | null;
    profilePicture?: AccessibleMediaDto | null;
}

const TaskCustomFieldMemberValue: React.FC<TaskCustomFieldMemberValueProps> = ({taskId, teamIdOfTask, taskCustomField, values}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const {currentData: teamMembersResponse} = useRetrieveTeamMembersQuery({teamId: teamIdOfTask});
    const savedMembers: MemberShownInField[] = values
        .map((value) => value.account)
        .filter((account) => account != null);
    const {shownValue: shownMembers, showPendingValueAndSave} = usePendingValueUntilTaskReloads({
        savedValue: savedMembers,
        savedValueKey: savedMembers.map((member) => member.accountId).join(",")
    });

    const popMemberPicker = () => {
        const shownAccountIds = shownMembers.map((member) => member.accountId);
        const savePickedMembers = (pickedTeamMembers: TeamMemberDto[]) => {
            const pickedAccountIds = pickedTeamMembers.map((teamMember) => teamMember.accountId);
            if (idListsHaveSameIdsInAnyOrder(pickedAccountIds, shownAccountIds)) {
                return;
            }
            if (pickedAccountIds.length == 0 && taskCustomField.required) {
                toast(t("taskCustomFieldValueRequiredCannotBeEmpty"));
                return;
            }
            showPendingValueAndSave(pickedTeamMembers.map((teamMember) => teamMember.account), () =>
                saveOrClearAndReturnSuccess(pickedAccountIds.length == 0 ? null : {accountIds: pickedAccountIds})
            );
        };
        const clearMembers = () => {
            if (shownAccountIds.length != 0) {
                showPendingValueAndSave([], () => saveOrClearAndReturnSuccess(null));
            }
        };
        dispatch(popTeamMemberPickerModal({
            visible: true,
            teamId: teamIdOfTask,
            multiple: taskCustomField.allowMultipleValues,
            initialSelectionOnMultiple: teamMembersResponse?.data.content.filter(
                (teamMember) => shownAccountIds.includes(teamMember.accountId)
            ),
            title: taskCustomField.name,
            onPick: savePickedMembers,
            onRemove: taskCustomField.required ? undefined : clearMembers
        }));
    };

    return (
        <TaskCustomFieldValueButton
            shownValueIsEmpty={shownMembers.length == 0}
            disabled={isSaving || teamMembersResponse == null}
            onClick={popMemberPicker}
        >
            <span className={styles.memberList}>
                {shownMembers.map((shownMember) => (
                    <span key={shownMember.accountId} className={styles.member}>
                        <ProfilePhoto
                            boringAvatarKey={shownMember.accountId}
                            url={shownMember.profilePicture?.url}
                            wrapperClassName={styles.profilePhoto}
                        />
                        <b>{shownMember.username}</b>
                    </span>
                ))}
            </span>
        </TaskCustomFieldValueButton>
    );
};

export default TaskCustomFieldMemberValue;
