import CircularLoading from "@/components/circularLoading/CircularLoading";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuMessage from "@/components/dropdownMenu/DropdownMenuMessage";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import DropdownMenuSearchInput from "@/components/dropdownMenu/DropdownMenuSearchInput";
import useTranslation from "@/locales/useTranslation";
import type {TaskCollaboratorDto} from "@/model/be/jinear-core";
import {useUpdateTaskCollaboratorsMutation} from "@/store/api/taskUpdateApi";
import React, {useState} from "react";
import ProjectMemberPhoto from "../ProjectMemberPhoto";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import {toPlainAccountProfile} from "../toPlainAccountProfile";
import {useProjectMemberSearch} from "../useProjectMemberSearch";
import {useUpdateTaskOptimistically} from "@/hooks/useUpdateTaskOptimistically";

const TaskCollaboratorsMenu: React.FC<TaskActionMenuProps> = ({tasks: [task], anchor, onClose}) => {
    const {t} = useTranslation();
    const updateTaskOptimistically = useUpdateTaskOptimistically(task);
    const [updateTaskCollaborators] = useUpdateTaskCollaboratorsMutation();
    const {
        searchedUsername,
        setSearchedUsername,
        allMembers,
        membersWithSearchedUsername
    } = useProjectMemberSearch(task.projectId);
    const currentAccountIds = task.taskCollaborators?.map((collaborator) => collaborator.accountId) ?? [];
    const [selectedAccountIds, setSelectedAccountIds] = useState(currentAccountIds);

    const toggleSelected = (accountId: string) => {
        setSelectedAccountIds(
            selectedAccountIds.includes(accountId)
                ? selectedAccountIds.filter((selectedAccountId) => selectedAccountId != accountId)
                : [...selectedAccountIds, accountId]
        );
    };

    // One request for the whole selection: each request adds an activity and notifies the subscribers.
    const saveSelectionAndClose = () => {
        const selectionChanged = selectedAccountIds.length != currentAccountIds.length
            || selectedAccountIds.some((accountId) => !currentAccountIds.includes(accountId));
        if (allMembers && selectionChanged) {
            const selectedMembers = allMembers.filter((member) => selectedAccountIds.includes(member.accountId));
            const collaboratorIds = selectedMembers.map((member) => member.accountId);
            const taskCollaborators = selectedMembers.map((member) => ({
                taskId: task.taskId,
                accountId: member.accountId,
                collaborator: toPlainAccountProfile(member)
            } as TaskCollaboratorDto));
            updateTaskOptimistically(
                {taskCollaborators},
                () => updateTaskCollaborators({taskId: task.taskId, body: {collaboratorIds}})
            );
        }
        onClose();
    };

    return (
        <DropdownMenuPanel label={t("taskDetailCollaborators")} anchor={anchor} onClose={saveSelectionAndClose}>
            <DropdownMenuSearchInput
                placeholder={t("projectMemberPickerModalFilterPlaceholder")}
                value={searchedUsername}
                onChange={setSearchedUsername}
            />
            {!membersWithSearchedUsername && <DropdownMenuMessage><CircularLoading size={14}/></DropdownMenuMessage>}
            {membersWithSearchedUsername?.map((member) => (
                <DropdownMenuItem
                    key={member.projectMemberId}
                    icon={<ProjectMemberPhoto member={member}/>}
                    label={member.account.username ?? ""}
                    isChecked={selectedAccountIds.includes(member.accountId)}
                    onSelect={() => toggleSelected(member.accountId)}
                />
            ))}
            {membersWithSearchedUsername?.length == 0 && (
                <DropdownMenuMessage>{t("projectMemberPickerModalEmptyState")}</DropdownMenuMessage>
            )}
        </DropdownMenuPanel>
    );
};

export default TaskCollaboratorsMenu;
