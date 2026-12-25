import Button, {ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import type {ProjectDto, ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React, {useEffect, useMemo} from "react";
import {IoCheckmark} from "react-icons/io5";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import styles from "./ProjectWorkflowStatusSection.module.css";

interface ProjectWorkflowStatusSectionProps {
    project: ProjectDto;
    selectedIds: string[];
    onToggle: (projectWorkflowStatusDto: ProjectWorkflowStatusDto) => void;
    onStatusesLoaded: (projectWorkflowStatusList: ProjectWorkflowStatusDto[]) => void;
}

const GROUP_ORDER = ["BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED"] as const;
const STATUS_ICON_SIZE = 15;

// Statuses live per project, so each section owns its own query. That is also why this is a
// component and not a loop in the parent: hooks cannot be called per project in one render.
const ProjectWorkflowStatusSection: React.FC<ProjectWorkflowStatusSectionProps> = ({project, selectedIds, onToggle, onStatusesLoaded}) => {
    const {t} = useTranslation();

    const {currentData: projectWorkflowStatusListResponse, isFetching} = useRetrieveAllFromProjectQuery({projectId: project.projectId});

    const statuses = useMemo(() => {
        const grouped = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses;
        if (!grouped) {
            return [];
        }
        return GROUP_ORDER.flatMap((group) => grouped[group] || []);
    }, [projectWorkflowStatusListResponse]);

    // The parent keeps ids, so it needs the dtos this section loaded to answer with them.
    useEffect(() => {
        if (statuses.length != 0) {
            onStatusesLoaded(statuses);
        }
    }, [statuses, onStatusesLoaded]);

    return (
        <div className={styles.container}>
            <div className={styles.projectTitle}>{project.name}</div>

            {statuses.map((projectWorkflowStatusDto) => {
                const isSelected = selectedIds.indexOf(projectWorkflowStatusDto.projectWorkflowStatusId) != -1;
                return (
                    <Button
                        key={`workspace-wide-workflow-status-${projectWorkflowStatusDto.projectWorkflowStatusId}`}
                        variant={ButtonVariants.default}
                        className={cn(styles.listItemButton, isSelected && styles.listItemButtonSelected)}
                        onClick={() => onToggle(projectWorkflowStatusDto)}
                    >
                        <div className={styles.checkContainer}>{isSelected && <IoCheckmark/>}</div>
                        <WorkflowStatusIcon workflowStatus={projectWorkflowStatusDto} size={STATUS_ICON_SIZE}/>
                        {projectWorkflowStatusDto.name}
                    </Button>
                );
            })}

            <div className={styles.messageContainer}>
                {isFetching && projectWorkflowStatusListResponse == null && <CircularLoading size={17}/>}
                {projectWorkflowStatusListResponse && statuses.length == 0 && (
                    <div>{t("projectWorkflowStatusPickerModalEmptyState")}</div>
                )}
            </div>
        </div>
    );
};

export default ProjectWorkflowStatusSection;
