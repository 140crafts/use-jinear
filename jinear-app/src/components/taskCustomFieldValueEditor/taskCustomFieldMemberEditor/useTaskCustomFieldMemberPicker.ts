import type {AccessibleMediaDto, TaskCustomFieldDto, TeamMemberDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {useRetrieveTeamMembersQuery} from "@/store/api/teamMemberApi";
import {popTeamMemberPickerModal} from "@/store/slice/modalSlice";
import {idListsHaveSameIdsInAnyOrder} from "@/util/idListsHaveSameIdsInAnyOrder";
import toast from "react-hot-toast";

export interface MemberShownInField {
    accountId: string;
    username?: string | null;
    profilePicture?: AccessibleMediaDto | null;
}

interface TaskCustomFieldMemberPickerArguments {
    teamIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedMembers: MemberShownInField[];
    onPickedMembersChange: (nextPickedMembers: MemberShownInField[]) => void;
}

export const useTaskCustomFieldMemberPicker = ({
                                                   teamIdOfTask,
                                                   taskCustomField,
                                                   pickedMembers,
                                                   onPickedMembersChange
                                               }: TaskCustomFieldMemberPickerArguments) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {currentData: teamMembersResponse} = useRetrieveTeamMembersQuery({teamId: teamIdOfTask});

    const popMemberPicker = () => {
        const pickedAccountIds = pickedMembers.map((member) => member.accountId);
        const pickedTeamMembers = teamMembersResponse?.data.content.filter(
            (teamMember) => pickedAccountIds.includes(teamMember.accountId)
        ) ?? [];
        const pickedTeamMemberAccountIds = pickedTeamMembers.map((teamMember) => teamMember.accountId);
        const changePickedTeamMembers = (nextPickedTeamMembers: TeamMemberDto[]) => {
            const nextPickedAccountIds = nextPickedTeamMembers.map((teamMember) => teamMember.accountId);
            if (idListsHaveSameIdsInAnyOrder(nextPickedAccountIds, pickedTeamMemberAccountIds)) {
                return;
            }
            if (nextPickedAccountIds.length == 0 && taskCustomField.required) {
                toast(t("taskCustomFieldValueRequiredCannotBeEmpty"));
                return;
            }
            onPickedMembersChange(nextPickedTeamMembers.map((teamMember) => teamMember.account));
        };
        const clearPickedMembers = () => {
            if (pickedAccountIds.length != 0) {
                onPickedMembersChange([]);
            }
        };
        dispatch(popTeamMemberPickerModal({
            visible: true,
            teamId: teamIdOfTask,
            multiple: taskCustomField.allowMultipleValues,
            initialSelectionOnMultiple: pickedTeamMembers,
            currentAccountId: pickedTeamMemberAccountIds[0],
            title: taskCustomField.name,
            onPick: changePickedTeamMembers,
            onRemove: taskCustomField.required ? undefined : clearPickedMembers
        }));
    };

    return {popMemberPicker, teamMembersAreLoaded: teamMembersResponse != null};
};
