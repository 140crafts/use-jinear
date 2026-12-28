import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import React from "react";
import TaskListFilterBarContext from "../context/TaskListFilterBarContext";
import QuickFilterBar from "../quickFilterBar/QuickFilterBar";
import SelectedTaskListFilters from "../selectedTaskListFilters/SelectedTaskListFilters";
import TaskListFilterMenu from "../taskListFilterMenu/TaskListFilterMenu";
import styles from "./FilterRows.module.css";

interface FilterRowsProps {
    workspace: WorkspaceDto;
    project?: ProjectDto;
    listsTasksOfMultipleProjects?: boolean;
    activeProjectsOfAccount?: ProjectDto[];
    buttonsOnRight?: React.ReactNode;
}

const NO_PROJECTS: ProjectDto[] = [];

const FilterRows: React.FC<FilterRowsProps> = ({
                                                   workspace,
                                                   project,
                                                   listsTasksOfMultipleProjects = false,
                                                   activeProjectsOfAccount = NO_PROJECTS,
                                                   buttonsOnRight
                                               }) => (
    <TaskListFilterBarContext.Provider value={{project, workspace, listsTasksOfMultipleProjects}}>
        <div className={styles.container}>
            <div className={styles.topRow}>
                <div className={styles.filterMenuAndQuickFilters}>
                    <TaskListFilterMenu workspace={workspace} activeProjectsOfAccount={activeProjectsOfAccount}/>
                    <QuickFilterBar/>
                </div>
                {buttonsOnRight}
            </div>
            <SelectedTaskListFilters workspace={workspace} activeProjectsOfAccount={activeProjectsOfAccount}/>
        </div>
    </TaskListFilterBarContext.Provider>
);

export default FilterRows;
