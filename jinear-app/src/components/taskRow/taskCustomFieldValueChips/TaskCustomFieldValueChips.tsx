import TaskCustomFieldOptionLabelsWithColorDots
    from "@/components/taskCustomFieldOptionLabelsWithColorDots/TaskCustomFieldOptionLabelsWithColorDots";
import TaskCustomFieldTypeIcon from "@/components/taskCustomFieldTypeIcon/TaskCustomFieldTypeIcon";
import type {TaskCustomFieldOptionDto, TaskCustomFieldWithValuesDto, TaskDto} from "@/model/be/jinear-core";
import cn from "classnames";
import React from "react";
import styles from "./TaskCustomFieldValueChips.module.scss";
import {useDescribeTaskCustomFieldValues} from "./useDescribeTaskCustomFieldValues";

const MAX_VALUE_LENGTH_IN_TOOLTIP = 80;
const CHIP_CLASS_AT_POSITION = [styles.firstChip, styles.secondChip];

interface TaskCustomFieldValueChipsProps {
    task: TaskDto;
    onChipClick: () => void;
}

const fieldHasValueToShowOnTaskRow = ({taskCustomField, values}: TaskCustomFieldWithValuesDto) => {
    if (!taskCustomField.showOnCard) {
        return false;
    }
    return taskCustomField.fieldType == "CHECKBOX" ? values[0]?.booleanValue == true : values.length != 0;
};

const shortenForTooltip = (valueText: string) =>
    valueText.length > MAX_VALUE_LENGTH_IN_TOOLTIP ? `${valueText.substring(0, MAX_VALUE_LENGTH_IN_TOOLTIP)}…` : valueText;

const TaskCustomFieldValueChips: React.FC<TaskCustomFieldValueChipsProps> = ({task, onChipClick}) => {
    const describeValues = useDescribeTaskCustomFieldValues();
    const fieldsWithValuesToShow = (task.customFieldsWithValues ?? []).filter(fieldHasValueToShowOnTaskRow);

    if (fieldsWithValuesToShow.length == 0) {
        return null;
    }

    const describeNameAndValue = (fieldWithValues: TaskCustomFieldWithValuesDto) =>
        `${fieldWithValues.taskCustomField.name}: ${shortenForTooltip(describeValues(fieldWithValues))}`;

    const renderChipText = (fieldWithValues: TaskCustomFieldWithValuesDto) => {
        const {taskCustomField, values} = fieldWithValues;
        if (taskCustomField.fieldType == "CHECKBOX") {
            return taskCustomField.name;
        }
        if (taskCustomField.fieldType == "SELECT") {
            const pickedOptions = values
                .map((value) => value.option)
                .filter((option): option is TaskCustomFieldOptionDto => option != null);
            return <TaskCustomFieldOptionLabelsWithColorDots options={pickedOptions}/>;
        }
        return describeValues(fieldWithValues);
    };

    const renderHiddenFieldCount = (hiddenFieldsWithValues: TaskCustomFieldWithValuesDto[], hiddenFieldCountClassName: string) =>
        hiddenFieldsWithValues.length != 0 && (
            <span
                className={cn(styles.chip, styles.hiddenFieldCount, hiddenFieldCountClassName)}
                data-tooltip-multiline={hiddenFieldsWithValues.map(describeNameAndValue).join("\n")}
            >
                {`+${hiddenFieldsWithValues.length}`}
            </span>
        );

    return (
        <div className={styles.chipList} onClick={onChipClick}>
            {fieldsWithValuesToShow.slice(0, CHIP_CLASS_AT_POSITION.length).map((fieldWithValues, position) => (
                <span
                    key={fieldWithValues.taskCustomField.taskCustomFieldId}
                    className={cn(styles.chip, CHIP_CLASS_AT_POSITION[position])}
                    data-tooltip-right={describeNameAndValue(fieldWithValues)}
                >
                    <TaskCustomFieldTypeIcon fieldType={fieldWithValues.taskCustomField.fieldType} size={12}/>
                    <span className={styles.chipText}>{renderChipText(fieldWithValues)}</span>
                </span>
            ))}
            {renderHiddenFieldCount(fieldsWithValuesToShow.slice(2), styles.hiddenFieldCountAfterTwoChips)}
            {renderHiddenFieldCount(fieldsWithValuesToShow.slice(1), styles.hiddenFieldCountAfterOneChip)}
            {renderHiddenFieldCount(fieldsWithValuesToShow, styles.hiddenFieldCountWithoutChips)}
        </div>
    );
};

export default TaskCustomFieldValueChips;
