import type {TaskDto} from "@/model/be/jinear-core";
import {useUpdateTaskWorkflowStatusMutation} from "@/store/api/taskWorkflowStatusApi";
import {useRetrieveAllFromTeamQuery} from "@/store/api/teamWorkflowStatusApi";
import Logger from "@/util/logger";
import cn from "classnames";
import React, {useEffect, useState} from "react";
import styles from "./TeamWorkflowStatusBoard.module.css";
import WorkflowStatusColumn from "./workflowStatusColumn/WorkflowStatusColumn";

export interface PendingTaskWorkflowStatusUpdate {
    newWorkflowStatusId: string;
    workflowStatusIdInTaskListWhenDropped: string;
}

export type PendingTaskWorkflowStatusUpdateByTaskId = Record<string, PendingTaskWorkflowStatusUpdate>;

interface TeamWorkflowStatusBoardProps {
    teamId: string;
    taskList: TaskDto[];
    className?: string;
}

const logger = Logger("TeamWorkflowStatusBoard");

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

const TeamWorkflowStatusBoard: React.FC<TeamWorkflowStatusBoardProps> = ({
                                                                             teamId,
                                                                             taskList,
                                                                             className
                                                                         }) => {
    const {currentData: teamWorkflowListData, isFetching: isTeamWorkflowListFetching} = useRetrieveAllFromTeamQuery(
        {teamId},
        {skip: teamId == null}
    );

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
        setPendingTaskWorkflowStatusUpdateByTaskId((pendingUpdateByTaskId) => ({
            ...pendingUpdateByTaskId,
            [taskId]: {newWorkflowStatusId, workflowStatusIdInTaskListWhenDropped: task.workflowStatusId},
        }));
        updateTaskWorkflowStatus({taskId, workflowStatusId: newWorkflowStatusId})
            .unwrap()
            .catch(() => removePendingUpdateOfTask(taskId));
    };

    const _isLoading = isTeamWorkflowListFetching && teamWorkflowListData == null;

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
                {teamWorkflowListData?.data.groupedTeamWorkflowStatuses.BACKLOG?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.teamWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
                {teamWorkflowListData?.data.groupedTeamWorkflowStatuses.NOT_STARTED?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.teamWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
                {teamWorkflowListData?.data.groupedTeamWorkflowStatuses.STARTED?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.teamWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
                {teamWorkflowListData?.data.groupedTeamWorkflowStatuses.COMPLETED?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.teamWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
                {teamWorkflowListData?.data.groupedTeamWorkflowStatuses.CANCELLED?.map((workflowDto) => (
                    <WorkflowStatusColumn
                        key={workflowDto.teamWorkflowStatusId}
                        workflowStatusDto={workflowDto}
                        {...columnProps}
                    />
                ))}
            </div>
        </div>
    );
};

export default TeamWorkflowStatusBoard;
