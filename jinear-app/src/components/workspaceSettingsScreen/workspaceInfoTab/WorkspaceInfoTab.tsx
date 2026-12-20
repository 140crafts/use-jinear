import type {LocaleType, WorkspaceDto} from "@/model/be/jinear-core";
import {useUpdateWorkspaceProfilePictureMutation} from "@/store/api/workspaceMediaApi";
import {changeLoadingModalVisibility, closeBasicTextInputModal, popBasicTextInputModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {HOST} from "@/util/constants";
import Logger from "@/util/logger";
import useTranslation from "@/locales/useTranslation";
import React, {useEffect, useState} from "react";
import WorkspaceLogoPicker from "../workspaceLogoPicker/WorkspaceLogoPicker";
import styles from "./WorkspaceInfoTab.module.scss";
import {useWorkspaceRole} from "@/hooks/useWorkspaceRole";
import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import Line from "@/components/line/Line";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import {useUpdateWorkspaceTitleMutation} from "@/api/workspaceApi";
import {Link} from "react-router-dom";

interface WorkspaceInfoTabProps {
    workspace: WorkspaceDto;
}

const logger = Logger("WorkspaceInfoTab");

const WorkspaceInfoTab: React.FC<WorkspaceInfoTabProps> = ({workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const workspaceRole = useWorkspaceRole({workspaceId: workspace.workspaceId}) || "";
    const hasEditAccess = ["OWNER", "ADMIN"].indexOf(workspaceRole) != -1;

    const [selectedFile, setSelectedFile] = useState<File | undefined>();
    const [selectedFilePreview, setSelectedFilePreview] = useState<string | undefined>();

    const [updateWorkspaceProfilePicture, {isLoading: isUpdateWorkspaceProfilePictureLoading}] = useUpdateWorkspaceProfilePictureMutation();

    const [updateWorkspaceTitle, {isLoading: isUpdateWorkspaceTitleLoading}] = useUpdateWorkspaceTitleMutation();

    const hostWithoutTrailingSlash = HOST?.replace(/\/+$/, "");
    const workspaceAddressUrl = `${hostWithoutTrailingSlash}/${workspace.username}`;
    const workspaceAddressLabel = workspaceAddressUrl.replace(/^https?:\/\//, "");

    useEffect(() => {
        if (selectedFile && workspace) {
            logger.log({selectedFile});
            const formData = new FormData();
            if (selectedFile) {
                formData.append("file", selectedFile);
            }
            const request = {workspaceId: workspace.workspaceId, formData};
            dispatch(changeLoadingModalVisibility({visible: true}));
            updateWorkspaceProfilePicture({...request, locale: t("localeType") as LocaleType});
        }
    }, [selectedFile]);

    useEffect(() => {
        if (!isUpdateWorkspaceProfilePictureLoading) {
            dispatch(changeLoadingModalVisibility({visible: false}));
        }
    }, [dispatch, isUpdateWorkspaceProfilePictureLoading]);

    const onRenameSubmit = (title: string) => {
        dispatch(closeBasicTextInputModal());
        updateWorkspaceTitle({workspaceId: workspace.workspaceId, body: {title}});
    };

    const popRenameModal = () => {
        dispatch(
            popBasicTextInputModal({
                visible: true,
                title: t("workspaceSettingsScreenWorkspaceNameModalTitle"),
                infoText: t("workspaceSettingsScreenWorkspaceNameModalInfoText"),
                initialText: workspace.title,
                onSubmit: onRenameSubmit
            })
        );
    };

    return (
        <div className={styles.container}>
            <div className={styles.section}>
                <SectionTitle
                    title={t("workspaceSettingsScreenWorkspaceNameSectionTitle")}
                    description={t("workspaceSettingsScreenWorkspaceNameSectionDescription")}
                />
                <div className={styles.content}>
                    <b className={styles.value}>{workspace.title}</b>
                    {hasEditAccess && (
                        <Button
                            variant={ButtonVariants.filled}
                            heightVariant={ButtonHeight.short}
                            disabled={isUpdateWorkspaceTitleLoading}
                            loading={isUpdateWorkspaceTitleLoading}
                            onClick={popRenameModal}
                        >
                            {t("workspaceSettingsScreenWorkspaceNameSectionActionButton")}
                        </Button>
                    )}
                </div>
            </div>
            <Line/>
            <div className={styles.section}>
                <SectionTitle
                    title={t("workspaceSettingsScreenWorkspaceAddressSectionTitle")}
                    description={t("workspaceSettingsScreenWorkspaceAddressSectionDescription")}
                />
                <Link className={styles.value} target="_blank" to={workspaceAddressUrl}>
                    {workspaceAddressLabel}
                </Link>
            </div>
            <Line/>
            <div className={styles.section}>
                <SectionTitle
                    title={t("workspaceSettingsScreenWorkspaceLogoSectionTitle")}
                    description={t(hasEditAccess ? "workspaceSettingsScreenWorkspaceLogoSectionDescription" : "workspaceSettingsScreenWorkspaceLogoSectionDescriptionReadOnly")}
                />
                <WorkspaceLogoPicker
                    disabled={!hasEditAccess}
                    selectedFile={selectedFile}
                    setSelectedFile={setSelectedFile}
                    selectedFilePreview={selectedFilePreview}
                    setSelectedFilePreview={setSelectedFilePreview}
                    currentPhotoPath={workspace?.profilePicture?.url ? workspace?.profilePicture?.url : undefined}
                />
            </div>
        </div>
    );
};

export default WorkspaceInfoTab;
