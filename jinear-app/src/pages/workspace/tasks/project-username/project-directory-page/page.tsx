import CircularLoading from "@/components/circularLoading/CircularLoading";
import ProjectLastActivities from "@/components/projectLastActivities/ProjectLastActivities";
import ProjectLongLastingTasks from "@/components/projectLongLastingTasks/ProjectLongLastingTasks";
import ProjectNumbers from "@/components/projectNumberCards/ProjectNumbers";
import {useWorkspaceAndProjectFromName} from "@/hooks/useWorkspaceAndProjectFromName";
import Logger from "@/util/logger";
import useTranslation from "@/locales/useTranslation";
import cn from "classnames";
import React from "react";
import styles from "./index.module.scss";
import {useParams} from "react-router-dom";
import ProjectPanel from "@/components/projectPanel/ProjectPanel.tsx";
import WorkspaceProjectMemberList
    from "@/components/sideMenu/menuMemberList/workspaceProjectMemberList/WorkspaceProjectMemberList.tsx";
import {useCurrentAccountsProjectMembership} from "@/hooks/useCurrentAccountsProjectMembership";
import ProjectHeaderIcon from "@/components/projectHeaderIcon/ProjectHeaderIcon";
import ProjectStarButton from "@/components/projectStarButton/ProjectStarButton";
import Button, {ButtonVariants} from "@/components/button";
import {useWorkspaceOwnerOrAdminOrProjectAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrProjectAdmin";

interface ProjectPageProps {
}

const logger = Logger("ProjectPage");

const ProjectPage: React.FC<ProjectPageProps> = ({}) => {
    const {t} = useTranslation();
    const {workspaceName, projectUsername} = useParams();
    const {workspace, project} = useWorkspaceAndProjectFromName(workspaceName, projectUsername);
    const settingsPath = `/${workspace?.username}/tasks/${project?.username}/settings`;

    const membership = useCurrentAccountsProjectMembership({workspaceId: workspace?.workspaceId, projectId: project?.projectId});
    const hasAdminRole = useWorkspaceOwnerOrAdminOrProjectAdmin({workspaceId: workspace?.workspaceId, projectId: project?.projectId});

    return (
        <div className={styles.container}>
            {workspace && project &&
                <div className={styles.header}>
                    <ProjectHeaderIcon key={project.projectId} project={project} accountHasEditRole={hasAdminRole}/>
                    <div className={styles.nameAndActions}>
                        <div className={styles.nameContainer}>
                            <h1 className={cn("line-clamp", styles.name)}>{project.name}</h1>
                            {membership && <ProjectStarButton membership={membership}/>}
                        </div>
                        <div className={styles.actions}>
                            {hasAdminRole && <Button href={settingsPath}>{t("projectHomeProjectSettings")}</Button>}
                            <WorkspaceProjectMemberList project={project} workspace={workspace}/>
                        </div>
                    </div>
                </div>
            }
            <div className={styles.content}>
                {workspace && project &&
                    <ProjectPanel project={project} workspace={workspace}/>
                }
            </div>
        </div>
    );
};

export default ProjectPage;
