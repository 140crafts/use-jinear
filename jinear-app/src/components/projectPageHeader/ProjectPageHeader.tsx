import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import ProjectHeaderIcon from "@/components/projectHeaderIcon/ProjectHeaderIcon";
import ProjectStarButton from "@/components/projectStarButton/ProjectStarButton";
import WorkspaceProjectMemberList from "@/components/sideMenu/menuMemberList/workspaceProjectMemberList/WorkspaceProjectMemberList";
import {useCurrentAccountsProjectMembership} from "@/hooks/useCurrentAccountsProjectMembership";
import {useWorkspaceOwnerOrAdminOrProjectAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrProjectAdmin";
import useTranslation from "@/locales/useTranslation";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import cn from "classnames";
import React, {useState} from "react";
import {LuImage, LuSettings, LuTrash} from "react-icons/lu";
import styles from "./ProjectPageHeader.module.scss";
import {useProjectCoverImageEditor} from "./useProjectCoverImageEditor";

const COVER_IMAGE_TYPES_THAT_THE_SERVER_ACCEPTS = "image/jpeg,image/png,image/gif,image/webp";

interface ProjectPageHeaderProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
}

const ProjectPageHeader: React.FC<ProjectPageHeaderProps> = ({workspace, project}) => {
    const {t} = useTranslation();
    const {workspaceId} = workspace;
    const {projectId} = project;
    const membership = useCurrentAccountsProjectMembership({workspaceId, projectId});
    const hasAdminRole = useWorkspaceOwnerOrAdminOrProjectAdmin({workspaceId, projectId});
    const {
        coverImageInputRef,
        openCoverImagePicker,
        uploadSelectedCoverImage,
        removeCoverImage,
        isCoverImageLoading
    } = useProjectCoverImageEditor(projectId);
    const [areCoverActionsShownByTap, setAreCoverActionsShownByTap] = useState(false);
    const coverImageUrl = project.coverImage?.url;
    const settingsPath = `/${workspace.username}/tasks/${project.username}/settings`;

    const toggleCoverActionsShownByTap = () => {
        setAreCoverActionsShownByTap(areShown => !areShown);
    };

    return (
        <div className={styles.header}>
            <div className={coverImageUrl ? styles.cover : styles.coverButtonAreaWithoutCover}>
                {coverImageUrl && (
                    <img
                        src={coverImageUrl}
                        alt=""
                        draggable={false}
                        className={styles.coverImage}
                        onClick={toggleCoverActionsShownByTap}
                    />
                )}
                {isCoverImageLoading && <div className={styles.coverLoading}><CircularLoading/></div>}
                {hasAdminRole && !isCoverImageLoading && !coverImageUrl && (
                    <div className={styles.addCover}>
                        <Button
                            variant={ButtonVariants.filled}
                            heightVariant={ButtonHeight.short2x}
                            className={styles.coverButton}
                            onClick={openCoverImagePicker}
                        >
                            <LuImage className={"icon"}/>
                            {t("projectPageHeaderAddCover")}
                        </Button>
                    </div>
                )}
                {hasAdminRole && !isCoverImageLoading && coverImageUrl && (
                    <div className={cn(styles.coverActions, areCoverActionsShownByTap && styles.shownByTap)}>
                        <Button
                            variant={ButtonVariants.filled}
                            heightVariant={ButtonHeight.short2x}
                            className={styles.coverButton}
                            onClick={openCoverImagePicker}
                        >
                            <LuImage className={"icon"}/>
                            {t("projectPageHeaderChangeCover")}
                        </Button>
                        <Button
                            variant={ButtonVariants.filled}
                            heightVariant={ButtonHeight.short2x}
                            className={styles.coverButton}
                            onClick={removeCoverImage}
                        >
                            <LuTrash className={"icon"}/>
                            {t("projectPageHeaderRemoveCover")}
                        </Button>
                    </div>
                )}
            </div>
            <div className={styles.iconContainer}>
                <ProjectHeaderIcon project={project} accountHasEditRole={hasAdminRole}/>
            </div>
            <div className={styles.nameAndActions}>
                <div className={styles.nameContainer}>
                    <h1 className={cn("line-clamp", styles.name)}>{project.name}</h1>
                    {membership && <ProjectStarButton membership={membership} className={styles.headerButton}/>}
                </div>
                <div className={styles.actions}>
                    <WorkspaceProjectMemberList project={project} workspace={workspace} buttonClassName={styles.headerButton}/>
                    {hasAdminRole && (
                        <Button
                            href={settingsPath}
                            variant={ButtonVariants.filled}
                            heightVariant={ButtonHeight.short}
                            className={styles.headerButton}
                            aria-label={t("projectHomeProjectSettings")}
                            data-tooltip-right={t("projectHomeProjectSettings")}
                        >
                            <LuSettings className={"icon"}/>
                        </Button>
                    )}
                </div>
            </div>
            <input
                ref={coverImageInputRef}
                type="file"
                accept={COVER_IMAGE_TYPES_THAT_THE_SERVER_ACCEPTS}
                className={styles.coverImageInput}
                onChange={uploadSelectedCoverImage}
            />
        </div>
    );
};

export default ProjectPageHeader;
