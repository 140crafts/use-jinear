import ProfilePhoto from "@/components/profilePhoto";
import type {ProjectMemberDto} from "@/model/be/jinear-core";
import React from "react";
import styles from "./ProjectMemberPhoto.module.css";

interface ProjectMemberPhotoProps {
    member: ProjectMemberDto;
}

const ProjectMemberPhoto: React.FC<ProjectMemberPhotoProps> = ({member}) => (
    <ProfilePhoto
        boringAvatarKey={member.accountId}
        url={member.account.profilePicture?.url}
        wrapperClassName={styles.photo}
    />
);

export default ProjectMemberPhoto;
