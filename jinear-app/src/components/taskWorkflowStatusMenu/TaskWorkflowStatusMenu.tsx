import CircularLoading from "@/components/circularLoading/CircularLoading";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import useTranslation from "@/locales/useTranslation";
import type {ProjectWorkflowStateGroup, ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import {useAppDispatch, useTypedSelector} from "@/store";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import {useUpdateTaskWorkflowStatusMutation} from "@/store/api/taskWorkflowStatusApi";
import {
    changeLoadingModalVisibility,
    closeTaskWorkflowStatusMenu,
    selectTaskWorkflowStatusMenu
} from "@/store/slice/modalSlice";
import React, {useCallback} from "react";
import {LuCheck} from "react-icons/lu";
import styles from "./TaskWorkflowStatusMenu.module.css";

const STATE_GROUPS_IN_ORDER: ProjectWorkflowStateGroup[] = ["BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED"];
const STATE_GROUPS_THAT_REMOVE_REMINDERS: ProjectWorkflowStateGroup[] = ["COMPLETED", "CANCELLED"];

const TaskWorkflowStatusMenu: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const menu = useTypedSelector(selectTaskWorkflowStatusMenu);
    const task = menu?.visible ? menu.task : undefined;
    const [updateTaskWorkflowStatus] = useUpdateTaskWorkflowStatusMutation();
    const {currentData: workflowStatusesResponse} = useRetrieveAllFromProjectQuery(
        {projectId: task?.projectId ?? ""},
        {skip: task == null}
    );

    const close = useCallback(() => {
        dispatch(closeTaskWorkflowStatusMenu());
    }, [dispatch]);

    if (!task || !menu?.anchor) {
        return null;
    }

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
        dispatch(changeLoadingModalVisibility({visible: true}));
        updateTaskWorkflowStatus({taskId: task.taskId, workflowStatusId: workflowStatus.projectWorkflowStatusId})
            .finally(() => dispatch(changeLoadingModalVisibility({visible: false})));
    };

    return (
        <DropdownMenuPanel label={t("changeTaskWorkflowStatusModalTitle")} anchor={menu.anchor} onClose={close}>
            {!workflowStatusesResponse && <div className={styles.loading}><CircularLoading size={14}/></div>}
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
