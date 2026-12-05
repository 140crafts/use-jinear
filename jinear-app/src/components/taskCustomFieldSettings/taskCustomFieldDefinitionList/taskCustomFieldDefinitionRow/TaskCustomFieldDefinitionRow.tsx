import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import TaskCustomFieldTypeIcon from "@/components/taskCustomFieldTypeIcon/TaskCustomFieldTypeIcon";
import type {DragToReorderHandlers} from "@/hooks/useDragToReorder";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import cn from "classnames";
import React from "react";
import {IoCaretDown, IoCaretUp, IoPencil, IoReorderThreeOutline} from "react-icons/io5";
import {LuTrash2} from "react-icons/lu";
import styles from "./TaskCustomFieldDefinitionRow.module.scss";

interface TaskCustomFieldDefinitionRowProps {
    taskCustomField: TaskCustomFieldDto;
    editable: boolean;
    orderChangeable: boolean;
    className?: string;
    dragHandlers: DragToReorderHandlers;
    canMoveUp: boolean;
    canMoveDown: boolean;
    onMoveUp: () => void;
    onMoveDown: () => void;
    onEdit: () => void;
    onRemove: () => void;
}

const TaskCustomFieldDefinitionRow: React.FC<TaskCustomFieldDefinitionRowProps> = ({
                                                                                       taskCustomField,
                                                                                       editable,
                                                                                       orderChangeable,
                                                                                       className,
                                                                                       dragHandlers,
                                                                                       canMoveUp,
                                                                                       canMoveDown,
                                                                                       onMoveUp,
                                                                                       onMoveDown,
                                                                                       onEdit,
                                                                                       onRemove
                                                                                   }) => {
    const {t} = useTranslation();

    const describeOptionCount = (optionCount: number) =>
        optionCount == 1
            ? t("taskCustomFieldDefinitionOptionCountOne")
            : t("taskCustomFieldDefinitionOptionCountMany").replace("${count}", `${optionCount}`);

    const describeDecimalPlaces = (decimalPlaces: number) =>
        decimalPlaces == 1
            ? t("taskCustomFieldDefinitionDecimalPlacesOne")
            : t("taskCustomFieldDefinitionDecimalPlacesMany").replace("${count}", `${decimalPlaces}`);

    const describeTypeAndSettings = () => {
        const fieldType = taskCustomField.fieldType;
        const typeAndSettingLabels = [t(`taskCustomFieldType_${fieldType}`)];
        if (fieldType == "SELECT") {
            typeAndSettingLabels.push(describeOptionCount(taskCustomField.activeOptions?.length ?? 0));
        }
        if (fieldType == "NUMBER") {
            typeAndSettingLabels.push(describeDecimalPlaces(taskCustomField.maxDecimalPlaces ?? 0));
        }
        if (taskCustomField.allowMultipleValues) {
            typeAndSettingLabels.push(t("taskCustomFieldDefinitionAllowsMultipleValues"));
        }
        if (taskCustomField.required) {
            typeAndSettingLabels.push(t("taskCustomFieldDefinitionRequired"));
        }
        if (taskCustomField.showOnCard) {
            typeAndSettingLabels.push(t("taskCustomFieldDefinitionShownOnTaskRow"));
        }
        return typeAndSettingLabels.join(" · ");
    };

    return (
        <div
            className={cn(styles.container, className, orderChangeable && styles.draggable)}
            draggable={orderChangeable}
            {...dragHandlers}
        >
            {orderChangeable && (
                <div className={styles.dragHandle} data-tooltip-right={t("taskCustomFieldDefinitionDragTooltip")}>
                    <IoReorderThreeOutline size={18}/>
                </div>
            )}
            <div className={styles.typeIcon}>
                <TaskCustomFieldTypeIcon fieldType={taskCustomField.fieldType} size={16}/>
            </div>
            <div className={styles.labelContainer}>
                <div className={styles.name} data-tooltip={taskCustomField.description ?? undefined}>
                    <span className={styles.singleLineText}>{taskCustomField.name}</span>
                </div>
                <div className={cn(styles.typeAndSettings, styles.singleLineText)}>{describeTypeAndSettings()}</div>
            </div>
            {editable && (
                <div className={styles.actionContainer}>
                    {orderChangeable && canMoveDown && (
                        <Button
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.hoverFilled2}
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
                            data-tooltip-right={t("taskCustomFieldDefinitionMoveUpTooltip")}
                            onClick={onMoveUp}
                        >
                            <IoCaretUp/>
                        </Button>
                    )}
                    <Button
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.hoverFilled2}
                        data-tooltip-right={t("taskCustomFieldDefinitionEditTooltip")}
                        onClick={onEdit}
                    >
                        <IoPencil/>
                    </Button>
                    <Button
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.hoverFilled2}
                        data-tooltip-right={t("taskCustomFieldDefinitionDeleteTooltip")}
                        onClick={onRemove}
                    >
                        <LuTrash2/>
                    </Button>
                </div>
            )}
        </div>
    );
};

export default TaskCustomFieldDefinitionRow;
