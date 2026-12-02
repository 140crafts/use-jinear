import type {TaskCustomFieldDto, TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import {OPTION_COLOR_WHEN_NONE_IS_SET} from "@/util/taskCustomFieldOptionColors";
import React from "react";
import TaskCustomFieldPill from "../taskCustomFieldPill/TaskCustomFieldPill";
import styles from "./TaskCustomFieldSelectPill.module.css";
import {usePopTaskCustomFieldOptionPicker} from "./usePopTaskCustomFieldOptionPicker";

interface TaskCustomFieldSelectPillProps {
    teamIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedOptions: TaskCustomFieldOptionDto[];
    onPickedOptionsChange: (nextPickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => void;
}

const TaskCustomFieldSelectPill: React.FC<TaskCustomFieldSelectPillProps> = ({
                                                                                 teamIdOfTask,
                                                                                 taskCustomField,
                                                                                 pickedOptions,
                                                                                 onPickedOptionsChange
                                                                             }) => {
    const popOptionPicker = usePopTaskCustomFieldOptionPicker({teamIdOfTask, taskCustomField, pickedOptions, onPickedOptionsChange});
    const pickedOptionsWithColorDots = pickedOptions.map((pickedOption, pickedOptionIndex) => (
        <React.Fragment key={pickedOption.taskCustomFieldOptionId}>
            {pickedOptionIndex != 0 && ", "}
            <i
                className={styles.optionColorDot}
                style={{backgroundColor: `#${pickedOption.color ?? OPTION_COLOR_WHEN_NONE_IS_SET}`}}
            />
            {pickedOption.label}
        </React.Fragment>
    ));

    return (
        <TaskCustomFieldPill
            taskCustomField={taskCustomField}
            shownValueOrNullWhenEmpty={pickedOptions.length == 0 ? null : pickedOptionsWithColorDots}
            onClick={popOptionPicker}
            onClear={() => onPickedOptionsChange([])}
        />
    );
};

export default TaskCustomFieldSelectPill;
