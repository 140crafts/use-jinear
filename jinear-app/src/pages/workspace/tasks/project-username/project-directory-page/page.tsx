import CircularLoading from "@/components/circularLoading/CircularLoading";
import ProjectLastActivities from "@/components/projectLastActivities/ProjectLastActivities";
import ProjectLongLastingTasks from "@/components/projectLongLastingTasks/ProjectLongLastingTasks";
import ProjectNumbers from "@/components/projectNumberCards/ProjectNumbers";
import {useWorkspaceAndProjectFromName} from "@/hooks/useWorkspaceAndProjectFromName";
import Logger from "@/util/logger";
import React from "react";
import styles from "./index.module.scss";
import {useParams} from "react-router-dom";
import ProjectPanel from "@/components/projectPanel/ProjectPanel.tsx";
import ProjectPageHeader from "@/components/projectPageHeader/ProjectPageHeader";

interface ProjectPageProps {
}

const logger = Logger("ProjectPage");

const ProjectPage: React.FC<ProjectPageProps> = ({}) => {
    const {workspaceName, projectUsername} = useParams();
    const {workspace, project} = useWorkspaceAndProjectFromName(workspaceName, projectUsername);

    return (
        <div className={styles.container}>
            {workspace && project && <ProjectPageHeader key={project.projectId} workspace={workspace} project={project}/>}
            <div className={styles.content}>
                {workspace && project &&
                    <ProjectPanel project={project} workspace={workspace}/>
                }
            </div>
        </div>
    );
};

export default ProjectPage;
