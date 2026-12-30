import CircularLoading from "@/components/circularLoading/CircularLoading";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuMessage from "@/components/dropdownMenu/DropdownMenuMessage";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import useTranslation from "@/locales/useTranslation";
import type {ProjectWorkflowStateGroup, ProjectWorkflowStatusDto, TaskDto} from "@/model/be/jinear-core";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import {useUpdateWorkflowStatusOfTasksMutation} from "@/store/api/taskBatchUpdateApi";
import React from "react";
import {LuCheck} from "react-icons/lu";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import usePlayEffectOfCompletedTasks from "@/hooks/usePlayEffectOfCompletedTasks";
import {useUpdateTasksOptimistically} from "@/hooks/useUpdateTaskOptimistically";

const STATE_GROUPS_IN_ORDER: ProjectWorkflowStateGroup[] = ["BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED"];
const STATE_GROUPS_THAT_REMOVE_REMINDERS: ProjectWorkflowStateGroup[] = ["COMPLETED", "CANCELLED"];

const TaskWorkflowStatusMenu: React.FC<TaskActionMenuProps> = ({tasks, anchor, onClose}) => {
    const {t} = useTranslation();
    const updateTasksOptimistically = useUpdateTasksOptimistically();
    const playEffectOfCompletedTasks = usePlayEffectOfCompletedTasks();
    const [updateWorkflowStatusOfTasks] = useUpdateWorkflowStatusOfTasksMutation();
    const {currentData: workflowStatusesResponse} = useRetrieveAllFromProjectQuery({projectId: tasks[0].projectId});

    const groupedWorkflowStatuses = workflowStatusesResponse?.data.groupedProjectWorkflowStatuses;
    const workflowStatuses = STATE_GROUPS_IN_ORDER.flatMap((stateGroup) => groupedWorkflowStatuses?.[stateGroup] ?? []);

    const taskHasWorkflowStatus = (task: TaskDto, workflowStatus: ProjectWorkflowStatusDto) =>
        workflowStatus.projectWorkflowStatusId == task.workflowStatus.projectWorkflowStatusId;

    const isCurrent = (workflowStatus: ProjectWorkflowStatusDto) =>
        tasks.every((task) => taskHasWorkflowStatus(task, workflowStatus));

    const removesReminders = (workflowStatus: ProjectWorkflowStatusDto) =>
        !isCurrent(workflowStatus) && STATE_GROUPS_THAT_REMOVE_REMINDERS.includes(workflowStatus.workflowStateGroup);

    const changeWorkflowStatus = async (workflowStatus: ProjectWorkflowStatusDto) => {
        const workflowStatusId = workflowStatus.projectWorkflowStatusId;
        const tasksToChange = tasks.filter((task) => !taskHasWorkflowStatus(task, workflowStatus));
        const updated = await updateTasksOptimistically(
            tasksToChange,
            () => ({workflowStatusId, workflowStatus}),
            () => updateWorkflowStatusOfTasks({workspaceId: tasks[0].workspaceId, taskIds: tasksToChange.map(({taskId}) => taskId), workflowStatusId})
        );
        if (updated) {
            playEffectOfCompletedTasks(tasksToChange, workflowStatus.workflowStateGroup);
        }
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
