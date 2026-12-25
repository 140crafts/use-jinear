import ProfilePhoto from "@/components/profilePhoto";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import React from "react";
import styles from "./WorkspaceMenu.module.scss";

interface WorkspacePictureProps {
    workspace: WorkspaceDto;
}

const WorkspacePicture: React.FC<WorkspacePictureProps> = ({workspace}) => (
    <span className={styles.pictureContainer} aria-hidden={true}>
        {workspace.profilePicture?.url ? (
            <ProfilePhoto
                boringAvatarKey={workspace.workspaceId}
                url={workspace.profilePicture.url}
                wrapperClassName={styles.picture}
                imgClassName={styles.pictureImage}
            />
        ) : (
            workspace.title.substring(0, 1).toLocaleUpperCase()
        )}
    </span>
);

export default WorkspacePicture;
