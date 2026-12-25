import Button, {ButtonVariants} from "@/components/button";
import Modal from "@/components/modal/modal/Modal";
import type {ProjectInitializeRequest, WorkspaceDto} from "@/model/be/jinear-core";
import {useAdminInitializeProjectMutation} from "@/store/api/adminProjectApi";
import {
    closeAdminCreateProjectModal,
    popAdminWorkspacePickerModal,
    selectAdminCreateProjectModalVisible
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import {normalizeUsernameReplaceSpaces} from "@/util/normalizeHelper";
import useTranslation from "@/locales/useTranslation";
import React, {useEffect, useState} from "react";
import {type SubmitHandler, useForm} from "react-hook-form";
import toast from "react-hot-toast";
import styles from "./AdminCreateProjectModal.module.css";

interface AdminCreateProjectModalProps {
}

interface IAdminNewProjectForm {
    name: string;
    tag: string;
    username: string;
}

const MAX_TAG_LENGTH = 10;

const AdminCreateProjectModal: React.FC<AdminCreateProjectModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectAdminCreateProjectModalVisible);
    const {register, handleSubmit, setValue, watch, reset} = useForm<IAdminNewProjectForm>();
    const [pickedWorkspace, setPickedWorkspace] = useState<WorkspaceDto | undefined>();
    const [adminInitializeProject, {isLoading, isSuccess}] = useAdminInitializeProjectMutation();
    const currName = watch("name");
    const currTag = watch("tag");

    const close = () => {
        dispatch(closeAdminCreateProjectModal());
    };

    useEffect(() => {
        const normalizedUsername = normalizeUsernameReplaceSpaces(currName);
        const normalizedTag = normalizedUsername?.substring(0, MAX_TAG_LENGTH)?.toLocaleUpperCase();
        setValue("tag", normalizedTag);
        setValue("username", normalizedUsername);
    }, [currName]);

    useEffect(() => {
        const normalizedTag = normalizeUsernameReplaceSpaces(currTag)?.substring(0, MAX_TAG_LENGTH)?.toLocaleUpperCase();
        setValue("tag", normalizedTag);
    }, [currTag]);

    useEffect(() => {
        if (isSuccess) {
            toast(t("adminProjectCreatedToast"));
            reset();
            setPickedWorkspace(undefined);
            close();
        }
    }, [isSuccess]);

    const popWorkspacePicker = () => {
        dispatch(popAdminWorkspacePickerModal({visible: true, onPick: setPickedWorkspace}));
    };

    const submit: SubmitHandler<IAdminNewProjectForm> = (data) => {
        if (!pickedWorkspace) {
            return;
        }
        adminInitializeProject({
            workspaceId: pickedWorkspace.workspaceId,
            name: data.name,
            username: data.username,
            tag: data.tag
        } as ProjectInitializeRequest);
    };

    return (
        <Modal
            visible={visible}
            title={t("adminNewProjectModalTitle")}
            hasTitleCloseButton={true}
            requestClose={close}
            bodyClass={styles.body}
        >
            <form autoComplete="off" id={"admin-new-project-form"} className={styles.form} onSubmit={handleSubmit(submit)}
                  action="#">
                <input id={"admin-new-project-username"} type={"hidden"} {...register("username")} />

                <div className={styles.label}>
                    {`${t("adminNewProjectFormWorkspaceLabel")} *`}
                    <Button
                        type={"button"}
                        variant={ButtonVariants.filled}
                        onClick={popWorkspacePicker}
                    >
                        {pickedWorkspace ? pickedWorkspace.title : t("adminNewProjectFormPickWorkspaceLabel")}
                    </Button>
                </div>

                <label className={styles.label} htmlFor={"admin-new-project-name"}>
                    {`${t("adminNewProjectFormNameLabel")} *`}
                    <input
                        id={"admin-new-project-name"}
                        type={"text"}
                        {...register("name", {required: t("formRequiredField")})}
                    />
                </label>

                <label className={styles.label} htmlFor={"admin-new-project-tag"}>
                    {`${t("adminNewProjectFormTagLabel")} * ${currTag?.length ?? 0}/${MAX_TAG_LENGTH}`}
                    <input
                        id={"admin-new-project-tag"}
                        type={"text"}
                        minLength={1}
                        maxLength={MAX_TAG_LENGTH}
                        {...register("tag", {required: t("formRequiredField")})}
                    />
                </label>

                <div className={styles.footerContainer}>
                    <Button type={"button"} disabled={isLoading} onClick={close} className={styles.footerButton}>
                        {t("newWorkspaceFormCancel")}
                    </Button>
                    <Button
                        type={"submit"}
                        disabled={isLoading || !pickedWorkspace}
                        loading={isLoading}
                        className={styles.footerButton}
                        variant={ButtonVariants.contrast}
                    >
                        {t("adminNewProjectFormSubmitLabel")}
                    </Button>
                </div>
            </form>
        </Modal>
    );
};

export default AdminCreateProjectModal;
