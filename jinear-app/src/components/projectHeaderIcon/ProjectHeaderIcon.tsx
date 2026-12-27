import CircularLoading from "@/components/circularLoading/CircularLoading";
import DropdownMenu from "@/components/dropdownMenu/DropdownMenu";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import {useProjectIconAndImageEditor} from "@/hooks/useProjectIconAndImageEditor";
import useTranslation from "@/locales/useTranslation";
import type {ProjectDto} from "@/model/be/jinear-core";
import {PICTURE_TYPES_THAT_THE_SERVER_ACCEPTS} from "@/util/constants";
import cn from "classnames";
import React from "react";
import {LuImage, LuImageOff, LuSmile} from "react-icons/lu";
import styles from "./ProjectHeaderIcon.module.scss";

const IMAGE_SIZE = 72;
const ICON_SIZE = 40;

interface ProjectHeaderIconProps {
    project: ProjectDto;
    accountHasEditRole: boolean;
}

const ProjectHeaderIcon: React.FC<ProjectHeaderIconProps> = ({project, accountHasEditRole}) => {
    const {t} = useTranslation();
    const {
        hasImage,
        imageInputRef,
        popIconAndColorPicker,
        openImagePicker,
        uploadSelectedImage,
        removeImage,
        isLoading
    } = useProjectIconAndImageEditor(project);

    if (isLoading) {
        return <div className={cn(styles.imageOrIcon, styles.iconBackground)}><CircularLoading/></div>;
    }

    const imageOrIcon = (
        <span className={cn(styles.imageOrIcon, !hasImage && styles.iconBackground)}>
            <ProjectIcon project={project} size={hasImage ? IMAGE_SIZE : ICON_SIZE}/>
        </span>
    );

    if (!accountHasEditRole) {
        return imageOrIcon;
    }

    return (
        <>
            <DropdownMenu
                label={t("projectSettingsScreenProjectIconSectionTitle")}
                trigger={imageOrIcon}
                triggerClassName={styles.trigger}
            >
                {!hasImage && (
                    <DropdownMenuItem
                        icon={<LuSmile/>}
                        label={t("projectSettingsScreenProjectIconChooseIcon")}
                        onSelect={popIconAndColorPicker}
                    />
                )}
                <DropdownMenuItem
                    icon={<LuImage/>}
                    label={t(hasImage ? "projectSettingsScreenProjectIconChangeImage" : "projectSettingsScreenProjectIconUploadImage")}
                    onSelect={openImagePicker}
                />
                {hasImage && (
                    <DropdownMenuItem
                        icon={<LuImageOff/>}
                        label={t("projectSettingsScreenProjectIconRemoveImage")}
                        onSelect={removeImage}
                    />
                )}
            </DropdownMenu>
            <input ref={imageInputRef} type="file" accept={PICTURE_TYPES_THAT_THE_SERVER_ACCEPTS} className={styles.imageInput} onChange={uploadSelectedImage}/>
        </>
    );
};

export default ProjectHeaderIcon;
