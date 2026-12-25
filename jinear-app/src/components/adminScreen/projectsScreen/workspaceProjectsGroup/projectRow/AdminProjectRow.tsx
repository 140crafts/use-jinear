import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {ProjectDto} from "@/model/be/jinear-core";
import {useAdminDeleteProjectMutation, useAdminRenameProjectMutation} from "@/store/api/adminProjectApi";
import {
    changeLoadingModalVisibility,
    closeBasicTextInputModal,
    closeDialogModal,
    popAdminProjectMembersModal,
    popBasicTextInputModal,
    popDialogModal
} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, {useEffect} from "react";
import styles from "./AdminProjectRow.module.css";

interface AdminProjectRowProps {
    project: ProjectDto;
}

const AdminProjectRow: React.FC<AdminProjectRowProps> = ({project}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [adminRenameProject, {isLoading: isRenameLoading}] = useAdminRenameProjectMutation();
    const [adminDeleteProject, {isLoading: isDeleteLoading}] = useAdminDeleteProjectMutation();

    useEffect(() => {
        dispatch(changeLoadingModalVisibility({visible: isRenameLoading || isDeleteLoading}));
    }, [isRenameLoading, isDeleteLoading]);

    const onRenameSubmit = (name: string) => {
        dispatch(closeBasicTextInputModal());
        adminRenameProject({projectId: project.projectId, body: {name}});
    };

    const popRenameModal = () => {
        dispatch(
            popBasicTextInputModal({
                visible: true,
                title: t("adminProjectRenameModalTitle"),
                infoText: t("adminProjectRenameModalInfoText"),
                initialText: project.name,
                onSubmit: onRenameSubmit
            })
        );
    };

    const popMembersModal = () => {
        dispatch(popAdminProjectMembersModal({visible: true, project}));
    };

    const popDeleteDialog = () => {
        dispatch(
            popDialogModal({
                visible: true,
                title: t("adminProjectDeleteDialogTitle"),
                content: t("adminProjectDeleteDialogContent"),
                confirmButtonLabel: t("adminProjectDeleteDialogConfirmLabel"),
                onConfirm: () => {
                    adminDeleteProject({projectId: project.projectId});
                    dispatch(closeDialogModal());
                }
            })
        );
    };

    return (
        <tr className={styles.row}>
            <td className={styles.titleCell}>{project.name}</td>
            <td>
                <span className={styles.tag}>{project.tag}</span>
            </td>
            <td className={styles.actionsCell}>
                <div className={styles.actionsContainer}>
                    <Button heightVariant={ButtonHeight.short} variant={ButtonVariants.filled} onClick={popRenameModal}>
                        {t("adminProjectRowRename")}
                    </Button>
                    <Button heightVariant={ButtonHeight.short} variant={ButtonVariants.filled}
                            onClick={popMembersModal}>
                        {t("adminProjectRowMembers")}
                    </Button>
                    <Button heightVariant={ButtonHeight.short} variant={ButtonVariants.filled} onClick={popDeleteDialog}>
                        {t("adminProjectRowDelete")}
                    </Button>
                </div>
            </td>
        </tr>
    );
};

export default AdminProjectRow;
