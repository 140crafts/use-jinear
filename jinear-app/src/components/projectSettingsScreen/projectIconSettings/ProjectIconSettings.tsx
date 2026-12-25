import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import useTranslation from "@/locales/useTranslation";
import type {PickedIconAndColor} from "@/model/app/store/modal/modalState";
import type {ProjectDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {
    useChangeProjectIconAndIconColorMutation,
    useChangeProjectProfilePictureMutation,
    useRemoveProjectProfilePictureMutation
} from "@/store/api/projectApi";
import {popIconAndColorPickerModal} from "@/store/slice/modalSlice";
import React, {type ChangeEvent, useRef} from "react";
import {LuHouse} from "react-icons/lu";
import styles from "./ProjectIconSettings.module.scss";

const PREVIEW_SIZE = 32;

interface ProjectIconSettingsProps {
    project: ProjectDto;
    accountHasEditRole: boolean;
}

const ProjectIconSettings: React.FC<ProjectIconSettingsProps> = ({project, accountHasEditRole}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const imageInputRef = useRef<HTMLInputElement>(null);
    const [changeProjectIconAndIconColor, {isLoading: isIconChangeLoading}] = useChangeProjectIconAndIconColorMutation();
    const [changeProjectProfilePicture, {isLoading: isImageChangeLoading}] = useChangeProjectProfilePictureMutation();
    const [removeProjectProfilePicture, {isLoading: isImageRemoveLoading}] = useRemoveProjectProfilePictureMutation();
    const {projectId} = project;
    const hasImage = project.profilePicture != null;
    const isLoading = isIconChangeLoading || isImageChangeLoading || isImageRemoveLoading;

    const savePickedIconAndColor = ({icon, hexColorWithoutHash}: PickedIconAndColor) => {
        changeProjectIconAndIconColor({projectId, body: {icon, iconColor: hexColorWithoutHash}});
    };

    const popIconAndColorPicker = () => {
        dispatch(
            popIconAndColorPickerModal({
                visible: true,
                initiallyPickedIcon: project.icon,
                initiallyPickedHexColorWithoutHash: project.iconColor,
                iconShownWhenNoIconIsPicked: LuHouse,
                onSubmitPickedIconAndColor: savePickedIconAndColor
            })
        );
    };

    const openImagePicker = () => {
        imageInputRef.current?.click();
    };

    const uploadSelectedImage = (e: ChangeEvent<HTMLInputElement>) => {
        const selectedImage = e.target.files?.[0];
        // The browser sends no change event when the same file is picked again, unless the value is cleared.
        e.target.value = "";
        if (!selectedImage) {
            return;
        }
        const formData = new FormData();
        formData.append("file", selectedImage);
        changeProjectProfilePicture({projectId, formData});
    };

    const removeImage = () => {
        removeProjectProfilePicture({projectId});
    };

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
                        <input ref={imageInputRef} type="file" accept="image/*" className={styles.imageInput} onChange={uploadSelectedImage}/>
                    </div>
                )}
            </div>
        </div>
    );
};

export default ProjectIconSettings;
