import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import type {PickedIconAndColor} from "@/model/app/store/modal/modalState";
import type {ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {
    useChangeProjectWorkflowStatusIconAndIconColorMutation,
    useChangeProjectWorkflowStatusNameMutation,
    useRemoveProjectWorkflowStatusMutation,
} from "@/store/api/projectWorkflowStatusApi";
import {closeDialogModal, popDialogModal, popIconAndColorPickerModal} from "@/store/slice/modalSlice";
import {SCALE_THAT_MAKES_LUCIDE_GLYPH_AS_LARGE_AS_IONICONS_CIRCLE_GLYPH} from "@/util/customIconScale";
import {retrieveWorkflowStateGroupIcon} from "@/util/workflowStateGroupIcon";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React, {type ChangeEvent, type KeyboardEvent, useEffect, useRef, useState} from "react";
import {toast} from "react-hot-toast";
import {IoCaretDown, IoCaretUp, IoClose, IoPencil, IoReorderThreeOutline} from "react-icons/io5";
import styles from "./WorkflowStatus.module.scss";

type DragHandlers = Pick<
    React.HTMLAttributes<HTMLDivElement>,
    "onDragStart" | "onDragOver" | "onDragLeave" | "onDragEnd" | "onDrop"
>;

interface WorkflowStatusProps {
    editable: boolean;
    deletable: boolean;
    orderChangable: boolean;
    className?: string;
    dragHandlers: DragHandlers;
    canMoveUp: boolean;
    canMoveDown: boolean;
    onMoveUp: () => void;
    onMoveDown: () => void;
    workflowDto: ProjectWorkflowStatusDto;
}

const WorkflowStatus: React.FC<WorkflowStatusProps> = ({
                                                           workflowDto,
                                                           deletable,
                                                           orderChangable,
                                                           editable,
                                                           className,
                                                           dragHandlers,
                                                           canMoveUp,
                                                           canMoveDown,
                                                           onMoveUp,
                                                           onMoveDown,
                                                       }) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [isEditing, setIsEditing] = useState<boolean>(false);

    const [name, setName] = useState<string>(workflowDto.name);
    const nameInputRef = useRef<HTMLInputElement>(null);

    const [changeProjectWorkflowStatusName, {isLoading: isNameChangeLoading, isSuccess: isNameChangeSuccess}] =
        useChangeProjectWorkflowStatusNameMutation();
    const [removeProjectWorkflowStatus, {isLoading: isRemoveLoading}] = useRemoveProjectWorkflowStatusMutation();

    const [changeProjectWorkflowStatusIconAndIconColor, {isLoading: isIconAndIconColorChangeLoading}] =
        useChangeProjectWorkflowStatusIconAndIconColorMutation();

    const stateGroupIcon = retrieveWorkflowStateGroupIcon(workflowDto.workflowStateGroup);
    const statusIcon = <WorkflowStatusIcon workflowStatus={workflowDto} size={20}/>;

    useEffect(() => {
        if (isEditing) {
            nameInputRef.current?.focus();
        }
    }, [isEditing]);

    useEffect(() => {
        if (!isNameChangeLoading && isNameChangeSuccess) {
            setIsEditing(false);
        }
    }, [isNameChangeLoading, isNameChangeSuccess]);

    const onNameChange = (e: ChangeEvent<HTMLInputElement>) => {
        const value = e.target.value;
        setName?.(value);
    };

    const submitNewName = () => {
        changeProjectWorkflowStatusName({
            name,
            projectId: workflowDto.projectId,
            projectWorkflowStatusId: workflowDto.projectWorkflowStatusId,
        });
    };

    const cancelEditing = () => {
        setName(workflowDto.name);
        setIsEditing(false);
    };

    const onNameInputKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
        if (e.key == "Enter") {
            e.preventDefault();
            submitNewName();
        }
        if (e.key == "Escape") {
            e.preventDefault();
            cancelEditing();
        }
    };

    const deleteWorkflowStatus = () => {
        removeProjectWorkflowStatus({
            projectId: workflowDto.projectId,
            projectWorkflowStatusId: workflowDto.projectWorkflowStatusId,
        })
            .unwrap()
            .catch(() => {
                toast(t("workflowStatusDeleteFailed"));
            });
        dispatch(closeDialogModal());
    };

    const popAreYouSureModalForDeleteWorkflowStatus = () => {
        dispatch(
            popDialogModal({
                visible: true,
                title: t("workflowStatusDeleteAreYouSureTitle"),
                content: t("workflowStatusDeleteAreYouSureText"),
                confirmButtonLabel: t("workflowStatusDeleteAreYouSureConfirmLabel"),
                onConfirm: deleteWorkflowStatus,
            })
        );
    };

    const savePickedIconAndColor = (pickedIconAndColor: PickedIconAndColor) => {
        changeProjectWorkflowStatusIconAndIconColor({
            projectId: workflowDto.projectId,
            projectWorkflowStatusId: workflowDto.projectWorkflowStatusId,
            projectWorkflowStatusIconAndIconColorChangeRequest: {
                icon: pickedIconAndColor.icon,
                iconColor: pickedIconAndColor.hexColorWithoutHash,
            },
        });
    };

    const popIconAndColorPicker = () => {
        dispatch(
            popIconAndColorPickerModal({
                visible: true,
                initiallyPickedIcon: workflowDto.icon,
                initiallyPickedHexColorWithoutHash: workflowDto.iconColor,
                iconShownWhenNoIconIsPicked: stateGroupIcon,
                scaleOfIconsFromIconMap: SCALE_THAT_MAKES_LUCIDE_GLYPH_AS_LARGE_AS_IONICONS_CIRCLE_GLYPH,
                onSubmitPickedIconAndColor: savePickedIconAndColor,
            })
        );
    };

    const draggable = orderChangable && !isEditing;

    return (
        <div
            className={cn(styles.container, className, draggable && styles.draggable)}
            data-tooltip={workflowDto.name?.length > 36 ? workflowDto.name : undefined}
            draggable={draggable}
            {...dragHandlers}
        >
            {draggable && (
                <div className={styles.dragHandle} data-tooltip-right={t("workflowStatusDragTooltip")}>
                    <IoReorderThreeOutline size={18}/>
                </div>
            )}
            {!editable && <div className={styles.icon}>{statusIcon}</div>}
            {editable && (
                <Button
                    className={styles.iconButton}
                    data-tooltip={t("workflowStatusChangeIconAndColorTooltip")}
                    aria-label={t("workflowStatusChangeIconAndColorTooltip")}
                    disabled={isIconAndIconColorChangeLoading}
                    loading={isIconAndIconColorChangeLoading}
                    onClick={popIconAndColorPicker}
                >
                    {statusIcon}
                </Button>
            )}

            {!isEditing && <div className={cn(styles.name, "single-line")}>{workflowDto.name}</div>}
            {isEditing && editable && (
                <input ref={nameInputRef} type="text" value={name} onChange={onNameChange}
                       onKeyDown={onNameInputKeyDown} className={styles.nameInput}/>
            )}

            {!isEditing && <div className="flex-1"/>}
            {!isEditing && (
                <div className={styles.actionContainer}>
                    {orderChangable && canMoveDown && (
                        <Button
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.hoverFilled2}
                            data-tooltip-right={t("workflowStatusOrderDownTooltip")}
                            onClick={onMoveDown}
                        >
                            <IoCaretDown/>
                        </Button>
                    )}
                    {orderChangable && canMoveUp && (
                        <Button
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.hoverFilled2}
                            data-tooltip-right={t("workflowStatusOrderUpTooltip")}
                            onClick={onMoveUp}
                        >
                            <IoCaretUp/>
                        </Button>
                    )}

                    {editable && (
                        <Button
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.hoverFilled2}
                            data-tooltip-right={t("workflowStatusEditTooltip")}
                            onClick={() => {
                                setIsEditing(true);
                            }}
                        >
                            <IoPencil/>
                        </Button>
                    )}
                    {deletable && editable && (
                        <Button
                            disabled={isRemoveLoading}
                            loading={isRemoveLoading}
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.hoverFilled2}
                            data-tooltip-right={t("workflowStatusDeleteTooltip")}
                            onClick={popAreYouSureModalForDeleteWorkflowStatus}
                        >
                            <IoClose/>
                        </Button>
                    )}
                </div>
            )}
            {isEditing && (
                <div className={styles.editingActionContainer}>
                    <Button
                        disabled={isNameChangeLoading}
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.hoverFilled2}
                        onClick={cancelEditing}
                    >
                        {t("workflowStatusNameEditCancel")}
                    </Button>
                    <Button
                        disabled={isNameChangeLoading}
                        loading={isNameChangeLoading}
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.contrast}
                        onClick={submitNewName}
                    >
                        {t("workflowStatusNameEditSave")}
                    </Button>
                </div>
            )}
        </div>
    );
};

export default WorkflowStatus;
