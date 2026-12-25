import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import type {ProjectDto} from "@/model/be/jinear-core";
import {useUpdateProjectNameMutation} from "@/store/api/projectApi";
import {closeBasicTextInputModal, popBasicTextInputModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./ProjectNameSettings.module.scss";

interface ProjectNameSettingsProps {
    project: ProjectDto;
    accountHasEditRole: boolean;
}

const ProjectNameSettings: React.FC<ProjectNameSettingsProps> = ({project, accountHasEditRole}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [updateProjectName, {isLoading}] = useUpdateProjectNameMutation();

    const onRenameSubmit = (name: string) => {
        dispatch(closeBasicTextInputModal());
        updateProjectName({projectId: project.projectId, body: {name}});
    };

    const popRenameModal = () => {
        dispatch(
            popBasicTextInputModal({
                visible: true,
                title: t("projectSettingsScreenProjectNameModalTitle"),
                infoText: t("projectSettingsScreenProjectNameModalInfoText"),
                initialText: project.name,
                onSubmit: onRenameSubmit
            })
        );
    };

    return (
        <div className={styles.container}>
            <SectionTitle
                title={t("projectSettingsScreenProjectNameSectionTitle")}
                description={t("projectSettingsScreenProjectNameSectionDescription")}
            />
            <div className={styles.content}>
                <b className={styles.name}>{project.name}</b>
                {accountHasEditRole && (
                    <Button
                        variant={ButtonVariants.filled}
                        heightVariant={ButtonHeight.short}
                        disabled={isLoading}
                        loading={isLoading}
                        onClick={popRenameModal}
                    >
                        {t("projectSettingsScreenProjectNameSectionActionButton")}
                    </Button>
                )}
            </div>
        </div>
    );
};

export default ProjectNameSettings;
