import CircularLoading from "@/components/circularLoading/CircularLoading";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuMessage from "@/components/dropdownMenu/DropdownMenuMessage";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import DropdownMenuSearchInput from "@/components/dropdownMenu/DropdownMenuSearchInput";
import useTranslation from "@/locales/useTranslation";
import type {ProjectMemberDto} from "@/model/be/jinear-core";
import {useUpdateTaskAssigneeMutation} from "@/store/api/taskUpdateApi";
import React from "react";
import {LuCheck, LuCircleSlash} from "react-icons/lu";
import ProjectMemberPhoto from "../ProjectMemberPhoto";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import {toPlainAccountProfile} from "../toPlainAccountProfile";
import {useProjectMemberSearch} from "../useProjectMemberSearch";
import {useUpdateTaskOptimistically} from "@/hooks/useUpdateTaskOptimistically";

const TaskAssigneeMenu: React.FC<TaskActionMenuProps> = ({task, anchor, onClose}) => {
    const {t} = useTranslation();
    const updateTaskOptimistically = useUpdateTaskOptimistically(task);
    const [updateTaskAssignee] = useUpdateTaskAssigneeMutation();
    const {searchedUsername, setSearchedUsername, membersWithSearchedUsername} = useProjectMemberSearch(task.projectId);
    const currentAssigneeId = task.assignedTo ?? null;

    const changeAssignee = (newAssignee: ProjectMemberDto | null) => {
        const assigneeId = newAssignee?.accountId ?? null;
        if (assigneeId == currentAssigneeId) {
            return;
        }
        updateTaskOptimistically(
            {assignedTo: newAssignee?.accountId, assignedToAccount: newAssignee && toPlainAccountProfile(newAssignee)},
            () => updateTaskAssignee({taskId: task.taskId, body: {assigneeId}})
        );
    };

    return (
        <DropdownMenuPanel label={t("changeTaskAssigneeModalTitle")} anchor={anchor} onClose={onClose}>
            <DropdownMenuSearchInput
                placeholder={t("projectMemberPickerModalFilterPlaceholder")}
                value={searchedUsername}
                onChange={setSearchedUsername}
            />
            {!searchedUsername && (
                <DropdownMenuItem
                    icon={<LuCircleSlash/>}
                    label={t("taskDetailAssignToAccount")}
                    isCurrent={currentAssigneeId == null}
                    endIcon={currentAssigneeId == null && <LuCheck/>}
                    onSelect={() => changeAssignee(null)}
                />
            )}
            {!membersWithSearchedUsername && <DropdownMenuMessage><CircularLoading size={14}/></DropdownMenuMessage>}
            {membersWithSearchedUsername?.map((member) => (
                <DropdownMenuItem
                    key={member.projectMemberId}
                    icon={<ProjectMemberPhoto member={member}/>}
                    label={member.account.username ?? ""}
                    isCurrent={member.accountId == currentAssigneeId}
                    endIcon={member.accountId == currentAssigneeId && <LuCheck/>}
                    onSelect={() => changeAssignee(member)}
                />
            ))}
            {membersWithSearchedUsername?.length == 0 && (
                <DropdownMenuMessage>{t("projectMemberPickerModalEmptyState")}</DropdownMenuMessage>
            )}
        </DropdownMenuPanel>
    );
};

export default TaskAssigneeMenu;
