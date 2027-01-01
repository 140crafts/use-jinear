import usePlayEffectOfCompletedTasks from "@/hooks/usePlayEffectOfCompletedTasks";
import type {TaskDto} from "@/model/be/jinear-core";
import {useUpdateTaskWorkflowStatusMutation} from "@/store/api/taskWorkflowStatusApi";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import Logger from "@/util/logger";
import cn from "classnames";
import React, {useEffect, useState} from "react";
import styles from "./ProjectWorkflowStatusBoard.module.css";
import WorkflowStatusColumn from "./workflowStatusColumn/WorkflowStatusColumn";

export interface PendingTaskWorkflowStatusUpdate {
    newWorkflowStatusId: string;
    workflowStatusIdInTaskListWhenDropped: string;
}

export type PendingTaskWorkflowStatusUpdateByTaskId = Record<string, PendingTaskWorkflowStatusUpdate>;

interface ProjectWorkflowStatusBoardProps {
    projectId: string;
    taskList: TaskDto[];
    className?: string;
}

const logger = Logger("ProjectWorkflowStatusBoard");

const taskListStillShowsWorkflowStatusFromBeforeUpdate = (
    taskList: TaskDto[],
    taskId: string,
    pendingTaskWorkflowStatusUpdate: PendingTaskWorkflowStatusUpdate
) => {
    const taskInTaskList = taskList.find((taskDto) => taskDto.taskId == taskId);
    return taskInTaskList?.workflowStatusId == pendingTaskWorkflowStatusUpdate.workflowStatusIdInTaskListWhenDropped;
};

const keepPendingUpdatesThatTaskListDoesNotShowYet = (
    pendingTaskWorkflowStatusUpdateByTaskId: PendingTaskWorkflowStatusUpdateByTaskId,
    taskList: TaskDto[]
) => {
    const pendingUpdateEntries = Object.entries(pendingTaskWorkflowStatusUpdateByTaskId);
    const pendingUpdateEntriesThatTaskListDoesNotShowYet = pendingUpdateEntries.filter(([taskId, pendingTaskWorkflowStatusUpdate]) =>
        taskListStillShowsWorkflowStatusFromBeforeUpdate(taskList, taskId, pendingTaskWorkflowStatusUpdate)
    );
    if (pendingUpdateEntriesThatTaskListDoesNotShowYet.length == pendingUpdateEntries.length) {
        return pendingTaskWorkflowStatusUpdateByTaskId;
    }
    return Object.fromEntries(pendingUpdateEntriesThatTaskListDoesNotShowYet);
};

const withoutPendingUpdateOfTask = (
    pendingTaskWorkflowStatusUpdateByTaskId: PendingTaskWorkflowStatusUpdateByTaskId,
    taskId: string
) => {
    const pendingUpdateEntries = Object.entries(pendingTaskWorkflowStatusUpdateByTaskId);
    const pendingUpdateEntriesOfOtherTasks = pendingUpdateEntries.filter(([pendingTaskId]) => pendingTaskId != taskId);
    return Object.fromEntries(pendingUpdateEntriesOfOtherTasks);
};

const ProjectWorkflowStatusBoard: React.FC<ProjectWorkflowStatusBoardProps> = ({
                                                                             projectId,
                                                                             taskList,
                                                                             className
                                                                         }) => {
    const {currentData: projectWorkflowListData, isFetching: isProjectWorkflowListFetching} = useRetrieveAllFromProjectQuery(
        {projectId},
        {skip: projectId == null}
    );

    const playEffectOfCompletedTasks = usePlayEffectOfCompletedTasks();
    const [updateTaskWorkflowStatus] = useUpdateTaskWorkflowStatusMutation();
    const [pendingTaskWorkflowStatusUpdateByTaskId, setPendingTaskWorkflowStatusUpdateByTaskId] =
        useState<PendingTaskWorkflowStatusUpdateByTaskId>({});
    const [draggingTaskId, setDraggingTaskId] = useState<string | null>(null);

    useEffect(() => {
        setPendingTaskWorkflowStatusUpdateByTaskId((pendingUpdateByTaskId) =>
            keepPendingUpdatesThatTaskListDoesNotShowYet(pendingUpdateByTaskId, taskList)
        );
    }, [taskList]);

    const removePendingUpdateOfTask = (taskId: string) => {
        setPendingTaskWorkflowStatusUpdateByTaskId((pendingUpdateByTaskId) =>
            withoutPendingUpdateOfTask(pendingUpdateByTaskId, taskId)
        );
    };

    const handleTaskDrop = (taskId: string, newWorkflowStatusId: string) => {
        const task = taskList.find(t => t.taskId === taskId);
        const taskHasPendingUpdate = pendingTaskWorkflowStatusUpdateByTaskId[taskId] != null;
        if (!task || taskHasPendingUpdate || task.workflowStatusId === newWorkflowStatusId) {
            return;
        }

        logger.log({taskId, newWorkflowStatusId});
        const newWorkflowStatus = Object.values(projectWorkflowListData?.data.groupedProjectWorkflowStatuses ?? {})
            .flat()
            .find(({projectWorkflowStatusId}) => projectWorkflowStatusId == newWorkflowStatusId);
        setPendingTaskWorkflowStatusUpdateByTaskId((pendingUpdateByTaskId) => ({
            ...pendingUpdateByTaskId,
            [taskId]: {newWorkflowStatusId, workflowStatusIdInTaskListWhenDropped: task.workflowStatusId},
        }));
        updateTaskWorkflowStatus({taskId, workflowStatusId: newWorkflowStatusId})
            .unwrap()
            .then(() => playEffectOfCompletedTasks([task], newWorkflowStatus?.workflowStateGroup))
            .catch(() => removePendingUpdateOfTask(taskId));
    };

    const _isLoading = isProjectWorkflowListFetching && projectWorkflowListData == null;

    const columnProps = {
        tasks: taskList,
        pendingTaskWorkflowStatusUpdateByTaskId,
        onTaskDrop: handleTaskDrop,
        draggingTaskId,
        onDragStart: setDraggingTaskId,
        onDragEnd: () => setDraggingTaskId(null)
    };

    return (
        <div className={cn(styles.container, className, _isLoading ? styles["container-disabled"] : undefined)}>
            <div className={cn(styles.contentContainer)}>
                {projectWorkflowListData?.data.groupedProjectWorkflowStatuses.BACKLOG?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.projectWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
                {projectWorkflowListData?.data.groupedProjectWorkflowStatuses.NOT_STARTED?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.projectWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
                {projectWorkflowListData?.data.groupedProjectWorkflowStatuses.STARTED?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.projectWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
                {projectWorkflowListData?.data.groupedProjectWorkflowStatuses.COMPLETED?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.projectWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
                {projectWorkflowListData?.data.groupedProjectWorkflowStatuses.CANCELLED?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.projectWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
            </div>
        </div>
    );
};

export default ProjectWorkflowStatusBoard;
