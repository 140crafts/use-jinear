import DropdownMenu from "@/components/dropdownMenu/DropdownMenu";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuSeparator from "@/components/dropdownMenu/DropdownMenuSeparator";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import TaskCustomFieldIcon from "@/components/taskCustomFieldIcon/TaskCustomFieldIcon";
import useTranslation from "@/locales/useTranslation";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import React, {useState} from "react";
import {IoPlaySkipBackOutline, IoPlaySkipForwardOutline} from "react-icons/io5";
import {LuCheck, LuCircleEllipsis, LuListFilter, LuTag, LuUser, LuUsers} from "react-icons/lu";
import {useListsTasksOfMultipleProjects} from "../context/TaskListFilterBarContext";
import CustomFieldFilterPicker from "../customFieldFilter/customFieldFilterPicker/CustomFieldFilterPicker";
import {useCustomFieldFilterPicker} from "../customFieldFilter/useCustomFieldFilterPicker";
import {useCustomFieldFiltersOfFilterBar} from "../customFieldFilter/useCustomFieldFiltersOfFilterBar";
import {useTimespanDateFilter} from "../dateFilter/useTimespanDateFilter";
import {useMemberFilterSelection} from "../memberFilter/useMemberFilterSelection";
import MultipleProjectsTopicFilterPicker from "../multipleProjectsTopicFilterButton/MultipleProjectsTopicFilterPicker";
import {useProjectFilterSelection} from "../projectFilterButton/useProjectFilterSelection";
import {useTopicFilterSelection} from "../topicFilterButton/useTopicFilterSelection";
import {useSelectedTaskListFilters} from "../useSelectedTaskListFilters";
import WorkflowStateGroupFilterPicker from "../workflowStateGroupFilterButton/WorkflowStateGroupFilterPicker";
import {useWorkflowStatusFilterSelection} from "../workflowStatusFilterButton/useWorkflowStatusFilterSelection";
import styles from "./TaskListFilterMenu.module.css";

interface TaskListFilterMenuProps {
    workspace: WorkspaceDto;
    activeProjectsOfAccount: ProjectDto[];
}

interface TaskListFilterMenuItem {
    queryStateKey: string;
    icon: React.ReactNode;
    label: string;
    popPicker: () => void;
}

const TaskListFilterMenu: React.FC<TaskListFilterMenuProps> = ({workspace, activeProjectsOfAccount}) => {
    const {t} = useTranslation();
    const listsTasksOfMultipleProjects = useListsTasksOfMultipleProjects();
    const [workflowStateGroupPickerVisible, setWorkflowStateGroupPickerVisible] = useState(false);
    const [multipleProjectsTopicPickerVisible, setMultipleProjectsTopicPickerVisible] = useState(false);
    const {isFilterSelected} = useSelectedTaskListFilters();
    const {popPicker: popProjectPicker} = useProjectFilterSelection(workspace.workspaceId, activeProjectsOfAccount);
    const {popPicker: popFromDatePicker} = useTimespanDateFilter("timespanStart");
    const {popPicker: popToDatePicker} = useTimespanDateFilter("timespanEnd");
    const {popPicker: popWorkflowStatusPicker} = useWorkflowStatusFilterSelection();
    const {popPicker: popAssigneePicker} = useMemberFilterSelection("assigneeIds");
    const {popPicker: popCollaboratorPicker} = useMemberFilterSelection("collaboratorIds");
    const {popPicker: popOwnerPicker} = useMemberFilterSelection("ownerIds");
    const {popPicker: popTopicPicker} = useTopicFilterSelection();
    const {filterableFields, retrieveFilterOfField} = useCustomFieldFiltersOfFilterBar();
    const {popPicker: popCustomFieldPicker, fieldOfOpenPicker, closePicker: closeCustomFieldPicker} = useCustomFieldFilterPicker();

    const projectItem: TaskListFilterMenuItem = {
        queryStateKey: "projectIdList",
        icon: <ProjectIcon/>,
        label: t("taskFilterProjectFilterButtonEmpty"),
        popPicker: popProjectPicker
    };
    const statusItem: TaskListFilterMenuItem = listsTasksOfMultipleProjects ? {
        queryStateKey: "workflowStateGroups",
        icon: <LuCircleEllipsis/>,
        label: t("taskFilterWorkflowStateGroupFilterButtonEmpty"),
        popPicker: () => setWorkflowStateGroupPickerVisible(true)
    } : {
        queryStateKey: "workflowStatusIdList",
        icon: <LuCircleEllipsis/>,
        label: t("taskFilterWorkflowStatusFilterButtonEmpty"),
        popPicker: popWorkflowStatusPicker
    };
    const items: TaskListFilterMenuItem[] = [
        ...(listsTasksOfMultipleProjects && activeProjectsOfAccount.length > 1 ? [projectItem] : []),
        {
            queryStateKey: "timespanStart",
            icon: <IoPlaySkipForwardOutline/>,
            label: t("taskFilterFromDateFilterButtonEmpty"),
            popPicker: popFromDatePicker
        },
        {
            queryStateKey: "timespanEnd",
            icon: <IoPlaySkipBackOutline/>,
            label: t("taskFilterToDateFilterButtonEmpty"),
            popPicker: popToDatePicker
        },
        statusItem,
        {
            queryStateKey: "assigneeIds",
            icon: <LuUser/>,
            label: t("taskFilterAssigneeFilterButtonEmpty"),
            popPicker: popAssigneePicker
        },
        {
            queryStateKey: "collaboratorIds",
            icon: <LuUsers/>,
            label: t("taskFilterCollaboratorFilterButtonEmpty"),
            popPicker: popCollaboratorPicker
        },
        {
            queryStateKey: "ownerIds",
            icon: <LuUser/>,
            label: t("taskFilterOwnerFilterButtonEmpty"),
            popPicker: popOwnerPicker
        },
        {
            queryStateKey: "topicIds",
            icon: <LuTag/>,
            label: t("taskFilterTopicFilterButtonEmpty"),
            popPicker: listsTasksOfMultipleProjects ? () => setMultipleProjectsTopicPickerVisible(true) : popTopicPicker
        }
    ];

    return (
        <>
            <DropdownMenu
                label={t("taskListFilterMenuLabel")}
                trigger={<><LuListFilter className={"icon"}/>{t("taskListFilterMenuLabel")}</>}
                triggerClassName={styles.trigger}
            >
                {items.map(({queryStateKey, icon, label, popPicker}) => (
                    <DropdownMenuItem
                        key={queryStateKey}
                        icon={icon}
                        label={label}
                        endIcon={isFilterSelected(queryStateKey) && <LuCheck/>}
                        onSelect={popPicker}
                    />
                ))}
                {filterableFields.length != 0 && <DropdownMenuSeparator/>}
                {filterableFields.map((taskCustomField) => (
                    <DropdownMenuItem
                        key={taskCustomField.taskCustomFieldId}
                        icon={<TaskCustomFieldIcon taskCustomField={taskCustomField} size={12}/>}
                        label={taskCustomField.name}
                        title={taskCustomField.name}
                        endIcon={retrieveFilterOfField(taskCustomField.taskCustomFieldId) && <LuCheck/>}
                        onSelect={() => popCustomFieldPicker(taskCustomField)}
                    />
                ))}
            </DropdownMenu>
            {fieldOfOpenPicker && (
                <CustomFieldFilterPicker taskCustomField={fieldOfOpenPicker} requestClose={closeCustomFieldPicker}/>
            )}
            {workflowStateGroupPickerVisible && (
                <WorkflowStateGroupFilterPicker requestClose={() => setWorkflowStateGroupPickerVisible(false)}/>
            )}
            {multipleProjectsTopicPickerVisible && (
                <MultipleProjectsTopicFilterPicker
                    workspaceId={workspace.workspaceId}
                    activeProjectsOfAccount={activeProjectsOfAccount}
                    requestClose={() => setMultipleProjectsTopicPickerVisible(false)}
                />
            )}
        </>
    );
};

export default TaskListFilterMenu;
