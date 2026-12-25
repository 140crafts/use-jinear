import type {AccessibleMediaDto, TaskCustomFieldDto, ProjectMemberDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {useRetrieveProjectMembersQuery} from "@/store/api/projectMemberApi";
import {popProjectMemberPickerModal} from "@/store/slice/modalSlice";
import {idListsHaveSameIdsInAnyOrder} from "@/util/idListsHaveSameIdsInAnyOrder";
import toast from "react-hot-toast";

export interface MemberShownInField {
    accountId: string;
    username?: string | null;
    profilePicture?: AccessibleMediaDto | null;
}

interface TaskCustomFieldMemberPickerArguments {
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedMembers: MemberShownInField[];
    onPickedMembersChange: (nextPickedMembers: MemberShownInField[]) => void;
}

export const useTaskCustomFieldMemberPicker = ({
                                                   projectIdOfTask,
                                                   taskCustomField,
                                                   pickedMembers,
                                                   onPickedMembersChange
                                               }: TaskCustomFieldMemberPickerArguments) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {currentData: projectMembersResponse} = useRetrieveProjectMembersQuery({projectId: projectIdOfTask});

    const popMemberPicker = () => {
        const pickedAccountIds = pickedMembers.map((member) => member.accountId);
        const pickedProjectMembers = projectMembersResponse?.data.content.filter(
            (projectMember) => pickedAccountIds.includes(projectMember.accountId)
        ) ?? [];
        const pickedProjectMemberAccountIds = pickedProjectMembers.map((projectMember) => projectMember.accountId);
        const changePickedProjectMembers = (nextPickedProjectMembers: ProjectMemberDto[]) => {
            const nextPickedAccountIds = nextPickedProjectMembers.map((projectMember) => projectMember.accountId);
            if (idListsHaveSameIdsInAnyOrder(nextPickedAccountIds, pickedProjectMemberAccountIds)) {
                return;
            }
            if (nextPickedAccountIds.length == 0 && taskCustomField.required) {
                toast(t("taskCustomFieldValueRequiredCannotBeEmpty"));
                return;
            }
            onPickedMembersChange(nextPickedProjectMembers.map((projectMember) => projectMember.account));
        };
        const clearPickedMembers = () => {
            if (pickedAccountIds.length != 0) {
                onPickedMembersChange([]);
            }
        };
        dispatch(popProjectMemberPickerModal({
            visible: true,
            projectId: projectIdOfTask,
            multiple: taskCustomField.allowMultipleValues,
            initialSelectionOnMultiple: pickedProjectMembers,
            currentAccountId: pickedProjectMemberAccountIds[0],
            title: taskCustomField.name,
            onPick: changePickedProjectMembers,
            onRemove: taskCustomField.required ? undefined : clearPickedMembers
        }));
    };

    return {popMemberPicker, projectMembersAreLoaded: projectMembersResponse != null};
};
