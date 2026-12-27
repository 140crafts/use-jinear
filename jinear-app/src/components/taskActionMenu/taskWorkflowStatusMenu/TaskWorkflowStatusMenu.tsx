import CircularLoading from "@/components/circularLoading/CircularLoading";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuMessage from "@/components/dropdownMenu/DropdownMenuMessage";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import useTranslation from "@/locales/useTranslation";
import type {ProjectWorkflowStateGroup, ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import {useUpdateTaskWorkflowStatusMutation} from "@/store/api/taskWorkflowStatusApi";
import React from "react";
import {LuCheck} from "react-icons/lu";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import {useUpdateTaskOptimistically} from "@/hooks/useUpdateTaskOptimistically";

const STATE_GROUPS_IN_ORDER: ProjectWorkflowStateGroup[] = ["BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED"];
const STATE_GROUPS_THAT_REMOVE_REMINDERS: ProjectWorkflowStateGroup[] = ["COMPLETED", "CANCELLED"];

const TaskWorkflowStatusMenu: React.FC<TaskActionMenuProps> = ({task, anchor, onClose}) => {
    const {t} = useTranslation();
    const updateTaskOptimistically = useUpdateTaskOptimistically(task);
    const [updateTaskWorkflowStatus] = useUpdateTaskWorkflowStatusMutation();
    const {currentData: workflowStatusesResponse} = useRetrieveAllFromProjectQuery({projectId: task.projectId});

    const groupedWorkflowStatuses = workflowStatusesResponse?.data.groupedProjectWorkflowStatuses;
    const workflowStatuses = STATE_GROUPS_IN_ORDER.flatMap((stateGroup) => groupedWorkflowStatuses?.[stateGroup] ?? []);

    const isCurrent = (workflowStatus: ProjectWorkflowStatusDto) =>
        workflowStatus.projectWorkflowStatusId == task.workflowStatus.projectWorkflowStatusId;

    const removesReminders = (workflowStatus: ProjectWorkflowStatusDto) =>
        !isCurrent(workflowStatus) && STATE_GROUPS_THAT_REMOVE_REMINDERS.includes(workflowStatus.workflowStateGroup);

    const changeWorkflowStatus = (workflowStatus: ProjectWorkflowStatusDto) => {
        if (isCurrent(workflowStatus)) {
            return;
        }
        const workflowStatusId = workflowStatus.projectWorkflowStatusId;
        updateTaskOptimistically(
            {workflowStatusId, workflowStatus},
            () => updateTaskWorkflowStatus({taskId: task.taskId, workflowStatusId})
        );
    };

    return (
        <DropdownMenuPanel label={t("changeTaskWorkflowStatusModalTitle")} anchor={anchor} onClose={onClose}>
            {!workflowStatusesResponse && <DropdownMenuMessage><CircularLoading size={14}/></DropdownMenuMessage>}
            {workflowStatuses.map((workflowStatus) => (
                <DropdownMenuItem
                    key={workflowStatus.projectWorkflowStatusId}
                    icon={<WorkflowStatusIcon workflowStatus={workflowStatus} size={17}/>}
                    label={workflowStatus.name}
                    title={removesReminders(workflowStatus) ? t("taskStatusChangeModalRemovesRemindersTooltip") : undefined}
                    isCurrent={isCurrent(workflowStatus)}
                    endIcon={isCurrent(workflowStatus) && <LuCheck/>}
                    onSelect={() => changeWorkflowStatus(workflowStatus)}
                />
            ))}
        </DropdownMenuPanel>
    );
};

export default TaskWorkflowStatusMenu;
