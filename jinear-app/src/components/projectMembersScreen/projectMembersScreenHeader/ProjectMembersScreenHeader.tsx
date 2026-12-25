import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import {popAddMemberToProjectModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./ProjectMembersScreenHeader.module.css";
import {useWorkspaceOwnerOrAdminOrProjectAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrProjectAdmin";

interface ProjectMembersScreenHeaderProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
}

const ProjectMembersScreenHeader: React.FC<ProjectMembersScreenHeaderProps> = ({workspace, project}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const canAddMember = useWorkspaceOwnerOrAdminOrProjectAdmin({workspaceId: project.workspaceId, projectId: project.projectId});

    const popInviteModal = () => {
        dispatch(popAddMemberToProjectModal({visible: true, workspace, project}));
    };

    return (
        <div className={styles.container}>
            <SectionTitle title={t("projectMemberScreenListTitle")} description={t("projectMemberScreenListText")}/>
            <div className={styles.actionBar}>
                {canAddMember && project.projectState != "ARCHIVED" && (
                    <Button variant={ButtonVariants.contrast} heightVariant={ButtonHeight.short}
                            onClick={popInviteModal}>
                        {t("projectMemberScreenAddMember")}
                    </Button>
                )}
            </div>
        </div>
    );
};

export default ProjectMembersScreenHeader;
