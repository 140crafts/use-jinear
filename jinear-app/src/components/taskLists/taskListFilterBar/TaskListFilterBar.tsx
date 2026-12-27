import type {TaskFilterRequest, ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";

import Logger from "@/util/logger";
import React from "react";
import FilterRows from "./filterRows/FilterRows";
import TaskListTitleAndViewType, {
    type TaskDisplayFormat
} from "@/components/taskLists/taskListTitleAndViewType/TaskListTitleAndViewType.tsx";
import {queryStateAnyToStringConverter, useSetQueryState} from "@/hooks/useQueryState.ts";

interface TaskListFilterBarProps {
    workspace: WorkspaceDto;
    project?: ProjectDto;
    displayFormat: TaskDisplayFormat;
    listsTasksOfMultipleProjects?: boolean;
    activeProjectsOfAccount?: ProjectDto[];
    onFilterChange?: (filter: TaskFilterRequest) => void;
}

const logger = Logger("TaskListFilterBar");

const TaskListFilterBar: React.FC<TaskListFilterBarProps> = ({
                                                                 workspace,
                                                                 project,
                                                                 displayFormat,
                                                                 listsTasksOfMultipleProjects = false,
                                                                 activeProjectsOfAccount
                                                             }) => {
    const setQueryState = useSetQueryState();

    const onTaskDisplayFormatChange = (format: TaskDisplayFormat) => {
        if (format != displayFormat) {
            setQueryState("displayFormat", queryStateAnyToStringConverter(format));
        }
    };
    return (
        <FilterRows
            workspace={workspace}
            project={project}
            listsTasksOfMultipleProjects={listsTasksOfMultipleProjects}
            activeProjectsOfAccount={activeProjectsOfAccount}
            buttonsOnRight={!listsTasksOfMultipleProjects && project && (
                <TaskListTitleAndViewType
                    projectUsername={project.username}
                    taskDisplayFormat={displayFormat}
                    onTaskDisplayFormatChange={onTaskDisplayFormatChange}
                />
            )}
        />
    );
};

export default React.memo(TaskListFilterBar, (prevProps, nextProps) => {
    const prev = JSON.stringify(prevProps);
    const next = JSON.stringify(nextProps);
    const areEqual = prev == next;
    logger.log({prevProps, nextProps, areEqual});
    return areEqual;
});
