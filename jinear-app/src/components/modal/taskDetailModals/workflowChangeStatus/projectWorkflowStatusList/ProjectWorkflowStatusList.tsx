import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import Logger from "@/util/logger";
import React from "react";
import StatusListButton from "./statusListButton/StatusListButton";

import styles from "./ProjectWorkflowStatusList.module.css";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";

interface ProjectWorkflowStatusListProps {
    projectId: string;
}

const logger = Logger("ProjectWorkflowStatusList");

const ProjectWorkflowStatusList: React.FC<ProjectWorkflowStatusListProps> = ({projectId}) => {
    const {
        currentData: projectWorkflowStatusResponse,
        isFetching: isProjectWorkflowStatusListFetching
    } = useRetrieveAllFromProjectQuery({
        projectId,
    });

    return (
        <div className={styles.container}>
            {isProjectWorkflowStatusListFetching && projectWorkflowStatusResponse == null ? (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={21}/>
                </div>
            ) : (
                <>
                    {projectWorkflowStatusResponse?.data.groupedProjectWorkflowStatuses.BACKLOG?.map((wfs) => (
                        <StatusListButton key={wfs.workflowStateGroup} wfs={wfs}/>
                    ))}
                    {projectWorkflowStatusResponse?.data.groupedProjectWorkflowStatuses.NOT_STARTED?.map((wfs) => (
                        <StatusListButton key={wfs.workflowStateGroup} wfs={wfs}/>
                    ))}
                    {projectWorkflowStatusResponse?.data.groupedProjectWorkflowStatuses.STARTED?.map((wfs) => (
                        <StatusListButton key={wfs.workflowStateGroup} wfs={wfs}/>
                    ))}
                    {projectWorkflowStatusResponse?.data.groupedProjectWorkflowStatuses.COMPLETED?.map((wfs) => (
                        <StatusListButton key={wfs.workflowStateGroup} wfs={wfs}/>
                    ))}
                    {projectWorkflowStatusResponse?.data.groupedProjectWorkflowStatuses.CANCELLED?.map((wfs) => (
                        <StatusListButton key={wfs.workflowStateGroup} wfs={wfs}/>
                    ))}
                </>
            )}
        </div>
    );
};

export default ProjectWorkflowStatusList;
