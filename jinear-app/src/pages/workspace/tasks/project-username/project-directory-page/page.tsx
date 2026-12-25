import CircularLoading from "@/components/circularLoading/CircularLoading";
import ProjectLastActivities from "@/components/projectLastActivities/ProjectLastActivities";
import ProjectLongLastingTasks from "@/components/projectLongLastingTasks/ProjectLongLastingTasks";
import ProjectNumbers from "@/components/projectNumberCards/ProjectNumbers";
import {useWorkspaceAndProjectFromName} from "@/hooks/useWorkspaceAndProjectFromName";
import Logger from "@/util/logger";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./index.module.scss";
import {useParams} from "react-router-dom";
import ProjectPanel from "@/components/projectPanel/ProjectPanel.tsx";
import WorkspaceProjectMemberList
    from "@/components/sideMenu/menuMemberList/workspaceProjectMemberList/WorkspaceProjectMemberList.tsx";
import {useProjectRole} from "@/hooks/useProjectRole.ts";
import Button, {ButtonVariants} from "@/components/button";
import {useWorkspaceRoleIsAdminOrOwner} from "@/hooks/useWorkspaceRoleIsAdminOrOwner.ts";
import {LuHouse} from "react-icons/lu";

interface ProjectPageProps {
}

const logger = Logger("ProjectPage");

const ProjectPage: React.FC<ProjectPageProps> = ({}) => {
    const {t} = useTranslation();
    const {workspaceName, projectUsername} = useParams();
    const {workspace, project} = useWorkspaceAndProjectFromName(workspaceName, projectUsername);
    const settingsPath = `/${workspace?.username}/tasks/${project?.username}/settings`;

    const projectRole = useProjectRole({workspaceId: workspace?.workspaceId, projectId: project?.projectId});
    const isWorkspaceAdminOrOwner = useWorkspaceRoleIsAdminOrOwner({workspaceId: workspace?.workspaceId});
    const hasAdminRole = projectRole == 'ADMIN' || isWorkspaceAdminOrOwner;

    return (
        <div className={styles.container}>
            {workspace && project &&
                <div className={styles.header}>
                    <div className={styles.nameContainer}>
                        <LuHouse className={styles.nameIcon} size={21}/>
                        <h1 className={'line-clamp'}>{project.name}</h1>
                    </div>
                    <div className={'flex-1'}/>
                    {hasAdminRole && <Button href={settingsPath}>{t("projectHomeProjectSettings")}</Button>}
                    <WorkspaceProjectMemberList project={project} workspace={workspace}/>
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
