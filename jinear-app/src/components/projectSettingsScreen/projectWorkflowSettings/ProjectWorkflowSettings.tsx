import type {ProjectMemberRoleType, ProjectWorkflowStateGroup} from "@/model/be/jinear-core";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./ProjectWorkflowSettings.module.css";
import WorkflowGroup from "./workflowGroup/WorkflowGroup";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";

interface ProjectWorkflowSettingsProps {
    projectId: string;
    projectRole?: ProjectMemberRoleType;
}

const WORKFLOW_GROUPS: ProjectWorkflowStateGroup[] = ["BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED"];

const ProjectWorkflowSettings: React.FC<ProjectWorkflowSettingsProps> = ({projectId, projectRole}) => {
    const {t} = useTranslation();
    const {data: projectWorkflowListData, isLoading: isProjectWorkflowListLoading} = useRetrieveAllFromProjectQuery(
        {projectId},
        {skip: projectId == null}
    );
    const editable = projectRole == "ADMIN";
    return (
        <div className={styles.container}>
            <span>{t("projectSettingsScreenWorkflowSectionDescription")}</span>
            {isProjectWorkflowListLoading && (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={21}/>
                </div>
            )}

            {!isProjectWorkflowListLoading && projectWorkflowListData && (
                <div className={styles.content}>
                    {WORKFLOW_GROUPS.map((groupType) => (
                        <WorkflowGroup
                            key={groupType}
                            projectId={projectId}
                            editable={editable}
                            groupType={groupType}
                            statuses={projectWorkflowListData.data.groupedProjectWorkflowStatuses?.[groupType]}
                        />
                    ))}
                </div>
            )}
        </div>
    );
};

export default ProjectWorkflowSettings;
