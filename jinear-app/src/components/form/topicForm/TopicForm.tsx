import Button, {ButtonVariants} from "@/components/button";
import type {ProjectDto, TopicDto, TopicInitializeRequest, TopicUpdateRequest, WorkspaceDto} from "@/model/be/jinear-core";
import {useDeleteTopicMutation, useInitializeTopicMutation, useUpdateTopicMutation} from "@/store/api/topicApi";
import Logger from "@/util/logger";
import {closeDialogModal, popDialogModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {LuTrash2} from "react-icons/lu";
import {normalizeStrictly} from "@/util/normalizeHelper";
import useTranslation from "@/locales/useTranslation";

import React, {useEffect} from "react";
import {type SubmitHandler, useForm} from "react-hook-form";
import styles from "./TopicForm.module.css";
import ColorInput from "./colorInput/ColorInput";
import NameInput from "./nameInput/NameInput";
import TagInput from "./tagInput/TagInput";
import {useNavigate} from "react-router-dom";
import cn from "classnames";

export interface ITopicForm {
    workspaceId?: string;
    projectId?: string;
    topicId?: string;
    color?: string;
    name?: string;
    tag?: string;
}

interface TopicFormProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
    topicId?: string;
    color?: string;
    taskName?: string;
    taskTag?: string;
    onTopicInitialized?: (topic: TopicDto) => void;
    onSuccess?: () => void;
    placement?: "modal" | "page";
}

const logger = Logger("TopicForm");

const TopicForm: React.FC<TopicFormProps> = ({
                                                 workspace,
                                                 project,
                                                 topicId,
                                                 color,
                                                 taskName,
                                                 taskTag,
                                                 onTopicInitialized,
                                                 onSuccess,
                                                 placement = "modal"
                                             }) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const navigate = useNavigate();

    const {register, handleSubmit, control, setFocus, setValue, watch} = useForm<ITopicForm>();

    const name = watch("name");
    const tag = watch("tag");

    const [initializeTopic, {
        data: initializedTopicResponse,
        isLoading: isInitializeTopicLoading,
        isSuccess: isInitializeTopicSuccess
    }] = useInitializeTopicMutation();

    const [updateTopic, {isLoading: isUpdateTopicLoading, isSuccess: isUpdateTopicSuccess}] = useUpdateTopicMutation();

    const [deleteTopicCall, {isLoading: isDeleteLoading, isSuccess: isDeleteSuccess}] = useDeleteTopicMutation();

    useEffect(() => {
        if (name) {
            const tag = normalizeStrictly(name)?.substring(0, 3);
            setValue("tag", tag);
        }
    }, [name]);

    useEffect(() => {
        if (tag) {
            setValue("tag", normalizeStrictly(tag));
        }
    }, [tag]);

    useEffect(() => {
        logger.log({color, taskName, taskTag});
        if (color) {
            setValue("color", `#${color}`);
        }
        if (taskName) {
            setValue("name", taskName);
        }
        if (taskTag) {
            setValue("tag", taskTag);
        }
    }, [color, taskName, taskTag]);

    useEffect(() => {
        if (initializedTopicResponse) {
            onTopicInitialized?.(initializedTopicResponse.data);
        }
        if (isInitializeTopicSuccess || isUpdateTopicSuccess || isDeleteSuccess) {
            onSuccess ? onSuccess() : routeToProjectSettingsTopicsTab();
        }
    }, [isInitializeTopicSuccess, isUpdateTopicSuccess, isDeleteSuccess]);

    const submit: SubmitHandler<ITopicForm> = (data) => {
        logger.log({data});
        const color = data.color?.replace("#", "").substring(0, 6);
        if (data.topicId) {
            updateTopic({...data, color} as TopicUpdateRequest);
        } else {
            initializeTopic({...data, color} as TopicInitializeRequest);
        }
    };

    const deleteTopic = () => {
        if (topicId) {
            deleteTopicCall(topicId);
        }
        dispatch(closeDialogModal());
    };

    const popDeleteTopicDialog = () => {
        dispatch(
            popDialogModal({
                visible: true,
                title: t("topicFormDeleteAreYouSureTitle"),
                content: t("topicFormDeleteAreYouSureText"),
                confirmButtonLabel: t("topicFormDelete"),
                onConfirm: deleteTopic,
            })
        );
    };

    const routeToProjectSettingsTopicsTab = () => {
        navigate(`/${workspace.username}/tasks/${encodeURIComponent(project.username)}/settings?tab=topics`, {replace: true});
    };

    return (
        <form autoComplete="off" id={"topic-form"} className={cn(styles.form, placement == "page" && styles.formOnPage)}
              onSubmit={handleSubmit(submit)} action="#">
            <div className={styles.formContent}>
                <input type="hidden" value={workspace.workspaceId} {...register("workspaceId")} />
                <input type="hidden" value={project.projectId} {...register("projectId")} />
                {topicId && <input type="hidden" value={topicId} {...register("topicId")} />}

                <NameInput register={register} labelClass={styles.label}/>
                <TagInput register={register} labelClass={styles.label}/>
                <ColorInput register={register} watch={watch} labelClass={styles.label}/>
            </div>

            <div className={styles.footerContainer}>
                {topicId && (
                    <Button
                        type="button"
                        disabled={isDeleteLoading}
                        loading={isDeleteLoading}
                        className={styles.footerButtonDelete}
                        onClick={popDeleteTopicDialog}
                    >
                        <LuTrash2/>
                        {t("topicFormDelete")}
                    </Button>
                )}
                <Button
                    type="submit"
                    disabled={isInitializeTopicLoading || isUpdateTopicLoading || isDeleteLoading}
                    loading={isInitializeTopicLoading || isUpdateTopicLoading}
                    className={styles.footerButton}
                    variant={ButtonVariants.contrast}
                >
                    {t("topicFormSave")}
                </Button>
            </div>
        </form>
    );
};

export default TopicForm;
