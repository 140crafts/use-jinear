import type {TaskFilterRequest, ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";

import Logger from "@/util/logger";
import React from "react";
import styles from "./TaskListFilterBar.module.scss";
import TaskListFilterBarContext from "./context/TaskListFilterBarContext";
import QuickFilterBar from "./quickFilterBar/QuickFilterBar";
import SelectedTaskListFilters from "./selectedTaskListFilters/SelectedTaskListFilters";
import TaskListFilterMenu from "./taskListFilterMenu/TaskListFilterMenu";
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
                                                                 activeProjectsOfAccount = []
                                                             }) => {
    const setQueryState = useSetQueryState();

    const onTaskDisplayFormatChange = (format: TaskDisplayFormat) => {
        if (format != displayFormat) {
            setQueryState("displayFormat", queryStateAnyToStringConverter(format));
        }
    };
    return (
        <TaskListFilterBarContext.Provider value={{project, workspace, listsTasksOfMultipleProjects}}>
            <div className={styles.container}>
                <div className={styles.containerRow}>
                    <div className={styles.filterMenuAndQuickFilters}>
                        <TaskListFilterMenu workspace={workspace} activeProjectsOfAccount={activeProjectsOfAccount}/>
                        <QuickFilterBar/>
                    </div>
                    {!listsTasksOfMultipleProjects && project && (
                        <TaskListTitleAndViewType
                            projectUsername={project.username}
                            taskDisplayFormat={displayFormat}
                            onTaskDisplayFormatChange={onTaskDisplayFormatChange}
                        />
                    )}
                </div>
                <SelectedTaskListFilters workspace={workspace} activeProjectsOfAccount={activeProjectsOfAccount}/>
            </div>
        </TaskListFilterBarContext.Provider>
    );
};

export default React.memo(TaskListFilterBar, (prevProps, nextProps) => {
    const prev = JSON.stringify(prevProps);
    const next = JSON.stringify(nextProps);
    const areEqual = prev == next;
    logger.log({prevProps, nextProps, areEqual});
    return areEqual;
});
