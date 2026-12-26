import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import cn from "classnames";
import React from "react";
import MemberProfilePictureList from "../memberProfilePictureList/MemberProfilePictureList";
import styles from "./WorkspaceProjectMemberList.module.css";
import {useRetrieveProjectMembersQuery} from "@/api/projectMemberApi.ts";

const SHOWN_PROFILE_PICTURE_COUNT = 3;

interface WorkspaceProjectMemberListProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
    buttonClassName?: string;
}

const WorkspaceProjectMemberList: React.FC<WorkspaceProjectMemberListProps> = ({workspace, project, buttonClassName}) => {
    const {t} = useTranslation();
    const {data: projectMemberResponse} = useRetrieveProjectMembersQuery({projectId: project.projectId});
    const memberCount = projectMemberResponse?.data.totalElements;
    const accountsOfShownProfilePictures = projectMemberResponse?.data.content
        .slice(0, SHOWN_PROFILE_PICTURE_COUNT)
        .map((member) => member.account) ?? [];

    return (
        <div className={styles.container}>
            <Button
                href={`/${workspace?.username}/tasks/${project?.username}/members`}
                variant={ButtonVariants.filled}
                heightVariant={ButtonHeight.short}
                className={cn(styles.button, buttonClassName)}
            >
                <MemberProfilePictureList accountList={accountsOfShownProfilePictures} type="project"/>
                {t("projectPageHeaderMembers")}
                {memberCount != null && ` (${memberCount})`}
            </Button>
        </div>
    );
};

export default WorkspaceProjectMemberList;
