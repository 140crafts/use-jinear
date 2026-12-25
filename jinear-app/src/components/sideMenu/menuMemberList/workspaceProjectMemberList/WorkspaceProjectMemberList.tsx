import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {PageDto, ProjectDto, ProjectMemberDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoEllipsisHorizontal} from "react-icons/io5";
import MemberProfilePictureList from "../memberProfilePictureList/MemberProfilePictureList";
import styles from "./WorkspaceProjectMemberList.module.css";
import {useRetrieveProjectMembersQuery} from "@/api/projectMemberApi.ts";

interface WorkspaceProjectMemberListProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
}

const WorkspaceProjectMemberList: React.FC<WorkspaceProjectMemberListProps> = ({workspace, project}) => {
    const {t} = useTranslation();
    const {data: projectMemberResponse} = useRetrieveProjectMembersQuery({projectId: project.projectId});

    return (
        <div className={styles.container}>
            <Button
                href={`/${workspace?.username}/tasks/${project?.username}/members`}
                variant={ButtonVariants.hoverFilled2}
                heightVariant={ButtonHeight.short}
                className={styles.button}
            >
                <MemberProfilePictureList
                    accountList={projectMemberResponse?.data.content.map((member) => member.account) ?? []} type="project"/>
            </Button>
        </div>
    );
};

export default WorkspaceProjectMemberList;
