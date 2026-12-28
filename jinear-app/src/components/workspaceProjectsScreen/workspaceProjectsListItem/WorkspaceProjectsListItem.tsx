import React from "react";
import styles from "./WorkspaceProjectsListItem.module.css";
import type {ProjectDto, WorkspaceDto} from "@/be/jinear-core";
import {useCurrentAccountsProjectMembership} from "@/hooks/useCurrentAccountsProjectMembership";
import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useTranslation from "@/locals/useTranslation";
import {useWorkspaceRole} from "@/hooks/useWorkspaceRole";
import {IoEllipsisHorizontal, IoPeople} from "react-icons/io5";
import Logger from "@/util/logger";
import {useJoinProjectMutation, useLeaveProjectMutation} from "@/api/projectMemberApi";
import cn from "classnames";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";

interface WorkspaceProjectsListItemProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
}

const logger = Logger("WorkspaceProjectsListItem");

const WorkspaceProjectsListItem: React.FC<WorkspaceProjectsListItemProps> = ({workspace, project}) => {
    const {t} = useTranslation();

    const [joinProject, {isLoading: isJoinLoading}] = useJoinProjectMutation();
    const [leaveProject, {isLoading: isLeaveLoading}] = useLeaveProjectMutation();

    const projectMembership = useCurrentAccountsProjectMembership({workspaceId: project.workspaceId, projectId: project.projectId});
    const isProjectMember = !!projectMembership;
    const workspaceRole = useWorkspaceRole({workspaceId: project.workspaceId}) || "";
    const projectRole = projectMembership?.role;
    const isWorkspaceAdminOrOwner = ["ADMIN", "OWNER"].indexOf(workspaceRole) != -1;
    const isProjectAdmin = projectRole == "ADMIN";

    const join = () => {
        joinProject({projectId: project.projectId});
    };

    const leave = () => {
        leaveProject({projectId: project.projectId});
    };

    return (
        <div className={styles.container}>
            <div className={styles.infoContainer}>
                <Button
                    heightVariant={ButtonHeight.short}
                    disabled={isJoinLoading || isLeaveLoading}
                    href={`/${workspace.username}/tasks/${project.username}`}
                    className={styles.homeButtonIcon}
                >
                    <ProjectIcon project={project}/>
                    <b className={"line-clamp"}>{project.name}</b>
                    <div className={cn(styles.tag, "line-clamp")}>{`(${project.tag})`}</div>
                </Button>
            </div>

            <Button
                heightVariant={ButtonHeight.short}
                variant={isProjectMember ? ButtonVariants.default : ButtonVariants.filled}
                onClick={isProjectMember ? leave : join}
                disabled={isJoinLoading || isLeaveLoading}
                loading={isJoinLoading || isLeaveLoading}
            >
                {t(isProjectMember ? "workspaceProjectsListItemLeaveButton" : "workspaceProjectsListItemJoinButton")}
            </Button>

            <Button
                heightVariant={ButtonHeight.short}
                href={`/${workspace.username}/tasks/${project.username}/members`}
                data-tooltip-right={t("sideMenuProjectMembers")}>
                <IoPeople className={"icon"}/>
            </Button>

            {(isWorkspaceAdminOrOwner || isProjectAdmin) &&
                <Button
                    heightVariant={ButtonHeight.short}
                    href={`/${workspace.username}/tasks/${project.username}/settings`}
                    data-tooltip-right={t("sideMenuProjectSettings")}
                >
                    <IoEllipsisHorizontal className={"icon"}/>
                </Button>
            }

        </div>
    );
};

export default WorkspaceProjectsListItem;