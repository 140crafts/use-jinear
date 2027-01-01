import Button, {ButtonHeight} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import React from "react";
import AssigneeFilterButton from "../assigneeFilterButton/AssigneeFilterButton";
import CollaboratorFilterButton from "../collaboratorFilterButton/CollaboratorFilterButton";
import {useListsTasksOfMultipleProjects} from "../context/TaskListFilterBarContext";
import SaveQuickFilterButton from "../quickFilterBar/saveQuickFilterButton/SaveQuickFilterButton";
import SelectedCustomFieldFilters from "../customFieldFilter/SelectedCustomFieldFilters";
import FromDatePickerButton from "../fromDatePickerButton/FromDatePickerButton";
import MultipleProjectsTopicFilterButton from "../multipleProjectsTopicFilterButton/MultipleProjectsTopicFilterButton";
import OwnerFilterButton from "../ownerFilterButton/OwnerFilterButton";
import ProjectFilterButton from "../projectFilterButton/ProjectFilterButton";
import ToDatePickerButton from "../toDatePickerButton/ToDatePickerButton";
import TopicFilterButton from "../topicFilterButton/TopicFilterButton";
import {useSelectedTaskListFilters} from "../useSelectedTaskListFilters";
import WorkflowStateGroupFilterButton from "../workflowStateGroupFilterButton/WorkflowStateGroupFilterButton";
import WorkflowStatusFilterButton from "../workflowStatusFilterButton/WorkflowStatusFilterButton";
import styles from "./SelectedTaskListFilters.module.css";

interface SelectedTaskListFiltersProps {
    workspace: WorkspaceDto;
    activeProjectsOfAccount: ProjectDto[];
}

const SelectedTaskListFilters: React.FC<SelectedTaskListFiltersProps> = ({workspace, activeProjectsOfAccount}) => {
    const {t} = useTranslation();
    const listsTasksOfMultipleProjects = useListsTasksOfMultipleProjects();
    const {isAnyFilterSelected, clearFilters} = useSelectedTaskListFilters();
    const {workspaceId} = workspace;

    if (!isAnyFilterSelected) {
        return null;
    }

    return (
        <div className={styles.container}>
            {listsTasksOfMultipleProjects && (
                <ProjectFilterButton workspaceId={workspaceId} activeProjectsOfAccount={activeProjectsOfAccount}/>
            )}
            <FromDatePickerButton/>
            <ToDatePickerButton/>
            {listsTasksOfMultipleProjects ? <WorkflowStateGroupFilterButton/> : <WorkflowStatusFilterButton/>}
            <AssigneeFilterButton/>
            <CollaboratorFilterButton/>
            <OwnerFilterButton/>
            {listsTasksOfMultipleProjects ?
                <MultipleProjectsTopicFilterButton workspaceId={workspaceId} activeProjectsOfAccount={activeProjectsOfAccount}/> :
                <TopicFilterButton/>}
            <SelectedCustomFieldFilters/>
            <Button heightVariant={ButtonHeight.short} className={styles.clearButton} onClick={clearFilters}>
                {t("quickFilterBarClearAll")}
            </Button>
            {!listsTasksOfMultipleProjects && <SaveQuickFilterButton/>}
        </div>
    );
};

export default SelectedTaskListFilters;
