import React from "react";
import {useListsTasksOfMultipleProjects} from "../context/TaskListFilterBarContext";
import MultipleProjectsQuickFilters from "./multipleProjectsQuickFilters/MultipleProjectsQuickFilters";
import ProjectQuickFilters from "./projectQuickFilters/ProjectQuickFilters";

const QuickFilterBar: React.FC = () => {
    const listsTasksOfMultipleProjects = useListsTasksOfMultipleProjects();
    return listsTasksOfMultipleProjects ? <MultipleProjectsQuickFilters/> : <ProjectQuickFilters/>;
};

export default QuickFilterBar;
