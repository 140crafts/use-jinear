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
import {useUpdateTasksOptimistically} from "@/hooks/useUpdateTaskOptimistically";

const TaskAssigneeMenu: React.FC<TaskActionMenuProps> = ({tasks, anchor, onClose}) => {
    const {t} = useTranslation();
    const updateTasksOptimistically = useUpdateTasksOptimistically();
    const [updateTaskAssignee] = useUpdateTaskAssigneeMutation();
    const {searchedUsername, setSearchedUsername, membersWithSearchedUsername} = useProjectMemberSearch(tasks[0].projectId);

    const isAssigneeOfEveryTask = (assigneeId: string | null) => tasks.every((task) => (task.assignedTo ?? null) == assigneeId);

    const changeAssignee = (newAssignee: ProjectMemberDto | null) => {
        const assigneeId = newAssignee?.accountId ?? null;
        updateTasksOptimistically(
            tasks.filter((task) => (task.assignedTo ?? null) != assigneeId),
            () => ({assignedTo: newAssignee?.accountId, assignedToAccount: newAssignee && toPlainAccountProfile(newAssignee)}),
            ({taskId}, anotherTaskUpdateFollows) => updateTaskAssignee({taskId, body: {assigneeId}, anotherTaskUpdateFollows})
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
                    isCurrent={isAssigneeOfEveryTask(null)}
                    endIcon={isAssigneeOfEveryTask(null) && <LuCheck/>}
                    onSelect={() => changeAssignee(null)}
                />
            )}
            {!membersWithSearchedUsername && <DropdownMenuMessage><CircularLoading size={14}/></DropdownMenuMessage>}
            {membersWithSearchedUsername?.map((member) => (
                <DropdownMenuItem
                    key={member.projectMemberId}
                    icon={<ProjectMemberPhoto member={member}/>}
                    label={member.account.username ?? ""}
                    isCurrent={isAssigneeOfEveryTask(member.accountId)}
                    endIcon={isAssigneeOfEveryTask(member.accountId) && <LuCheck/>}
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
