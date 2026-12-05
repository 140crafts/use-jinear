import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {DragToReorderHandlers} from "@/hooks/useDragToReorder";
import useTranslation from "@/locales/useTranslation";
import cn from "classnames";
import React, {type KeyboardEvent, useState} from "react";
import {IoCaretDown, IoCaretUp, IoClose, IoReorderThreeOutline} from "react-icons/io5";
import type {EditableTaskCustomFieldOption} from "../TaskCustomFieldOptionListEditor";
import styles from "./TaskCustomFieldOptionEditorRow.module.css";

interface TaskCustomFieldOptionEditorRowProps {
    option: EditableTaskCustomFieldOption;
    orderChangeable: boolean;
    disabled: boolean;
    className?: string;
    dragHandlers: DragToReorderHandlers;
    canMoveUp: boolean;
    canMoveDown: boolean;
    onMoveUp: () => void;
    onMoveDown: () => void;
    commitLabel: (label: string) => void;
    commitColor: (color: string) => void;
    onRemove: () => void;
}

const TaskCustomFieldOptionEditorRow: React.FC<TaskCustomFieldOptionEditorRowProps> = ({
                                                                                           option,
                                                                                           orderChangeable,
                                                                                           disabled,
                                                                                           className,
                                                                                           dragHandlers,
                                                                                           canMoveUp,
                                                                                           canMoveDown,
                                                                                           onMoveUp,
                                                                                           onMoveDown,
                                                                                           commitLabel,
                                                                                           commitColor,
                                                                                           onRemove
                                                                                       }) => {
    const {t} = useTranslation();
    const [labelBeingEditedOrNull, setLabelBeingEditedOrNull] = useState<string | null>(null);
    const [pickedColorWithHashOrNull, setPickedColorWithHashOrNull] = useState<string | null>(null);
    const [dragHandleIsPressed, setDragHandleIsPressed] = useState(false);

    const commitLabelBeingEdited = () => {
        const trimmedLabel = labelBeingEditedOrNull?.trim();
        setLabelBeingEditedOrNull(null);
        if (trimmedLabel && trimmedLabel != option.label) {
            commitLabel(trimmedLabel);
        }
    };

    const commitPickedColor = () => {
        const pickedColor = pickedColorWithHashOrNull?.replace("#", "");
        setPickedColorWithHashOrNull(null);
        if (pickedColor && pickedColor.toLowerCase() != option.color.toLowerCase()) {
            commitColor(pickedColor);
        }
    };

    const onLabelInputKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
        if (e.key == "Enter") {
            e.preventDefault();
            commitLabelBeingEdited();
        }
        if (e.key == "Escape") {
            e.preventDefault();
            e.stopPropagation();
            setLabelBeingEditedOrNull(null);
        }
    };

    return (
        <div
            className={cn(styles.container, className)}
            draggable={orderChangeable && dragHandleIsPressed}
            {...dragHandlers}
            onDragEnd={(e) => {
                setDragHandleIsPressed(false);
                dragHandlers.onDragEnd?.(e);
            }}
        >
            {orderChangeable && (
                <div
                    className={styles.dragHandle}
                    data-tooltip-right={t("taskCustomFieldOptionDragTooltip")}
                    onMouseDown={() => setDragHandleIsPressed(true)}
                    onMouseUp={() => setDragHandleIsPressed(false)}
                >
                    <IoReorderThreeOutline size={18}/>
                </div>
            )}
            <input
                type="color"
                className={styles.colorInput}
                aria-label={t("taskCustomFieldOptionColorLabel")}
                disabled={disabled}
                value={pickedColorWithHashOrNull ?? `#${option.color}`}
                onChange={(e) => setPickedColorWithHashOrNull(e.target.value)}
                onBlur={commitPickedColor}
            />
            <input
                type="text"
                className={styles.labelInput}
                aria-label={t("taskCustomFieldOptionLabelLabel")}
                maxLength={255}
                disabled={disabled}
                value={labelBeingEditedOrNull ?? option.label}
                onChange={(e) => setLabelBeingEditedOrNull(e.target.value)}
                onBlur={commitLabelBeingEdited}
                onKeyDown={onLabelInputKeyDown}
            />
            <div className={styles.actionContainer}>
                {orderChangeable && canMoveDown && (
                    <Button
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.hoverFilled2}
                        disabled={disabled}
                        data-tooltip-right={t("taskCustomFieldDefinitionMoveDownTooltip")}
                        onClick={onMoveDown}
                    >
                        <IoCaretDown/>
                    </Button>
                )}
                {orderChangeable && canMoveUp && (
                    <Button
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.hoverFilled2}
                        disabled={disabled}
                        data-tooltip-right={t("taskCustomFieldDefinitionMoveUpTooltip")}
                        onClick={onMoveUp}
                    >
                        <IoCaretUp/>
                    </Button>
                )}
            </div>
            <Button
                heightVariant={ButtonHeight.short}
                variant={ButtonVariants.hoverFilled2}
                disabled={disabled}
                data-tooltip-right={t("taskCustomFieldOptionRemoveTooltip")}
                onClick={onRemove}
            >
                <IoClose/>
            </Button>
        </div>
    );
};

export default TaskCustomFieldOptionEditorRow;
