import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import {useProjectIconAndImageEditor} from "@/hooks/useProjectIconAndImageEditor";
import useTranslation from "@/locales/useTranslation";
import type {ProjectDto} from "@/model/be/jinear-core";
import {PICTURE_TYPES_THAT_THE_SERVER_ACCEPTS} from "@/util/constants";
import React from "react";
import styles from "./ProjectIconSettings.module.scss";

const PREVIEW_SIZE = 32;

interface ProjectIconSettingsProps {
    project: ProjectDto;
    accountHasEditRole: boolean;
}

const ProjectIconSettings: React.FC<ProjectIconSettingsProps> = ({project, accountHasEditRole}) => {
    const {t} = useTranslation();
    const {
        hasImage,
        imageInputRef,
        popIconAndColorPicker,
        openImagePicker,
        uploadSelectedImage,
        removeImage,
        isIconChangeLoading,
        isImageChangeLoading,
        isImageRemoveLoading,
        isLoading
    } = useProjectIconAndImageEditor(project);

    return (
        <div className={styles.container}>
            <SectionTitle
                title={t("projectSettingsScreenProjectIconSectionTitle")}
                description={t("projectSettingsScreenProjectIconSectionDescription")}
            />
            <div className={styles.content}>
                <ProjectIcon project={project} size={PREVIEW_SIZE}/>
                {accountHasEditRole && (
                    <div className={styles.actions}>
                        {!hasImage && (
                            <Button
                                variant={ButtonVariants.filled}
                                heightVariant={ButtonHeight.short}
                                disabled={isLoading}
                                loading={isIconChangeLoading}
                                onClick={popIconAndColorPicker}
                            >
                                {t("projectSettingsScreenProjectIconChooseIcon")}
                            </Button>
                        )}
                        <Button
                            variant={ButtonVariants.filled}
                            heightVariant={ButtonHeight.short}
                            disabled={isLoading}
                            loading={isImageChangeLoading}
                            onClick={openImagePicker}
                        >
                            {t(hasImage ? "projectSettingsScreenProjectIconChangeImage" : "projectSettingsScreenProjectIconUploadImage")}
                        </Button>
                        {hasImage && (
                            <Button
                                variant={ButtonVariants.filled}
                                heightVariant={ButtonHeight.short}
                                disabled={isLoading}
                                loading={isImageRemoveLoading}
                                onClick={removeImage}
                            >
                                {t("projectSettingsScreenProjectIconRemoveImage")}
                            </Button>
                        )}
                        <input ref={imageInputRef} type="file" accept={PICTURE_TYPES_THAT_THE_SERVER_ACCEPTS} className={styles.imageInput} onChange={uploadSelectedImage}/>
                    </div>
                )}
            </div>
        </div>
    );
};

export default ProjectIconSettings;
