import TaskCustomFieldOptionLabelsWithColorDots
    from "@/components/taskCustomFieldOptionLabelsWithColorDots/TaskCustomFieldOptionLabelsWithColorDots";
import type {TaskCustomFieldDto, TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import React from "react";
import TaskCustomFieldPill from "../taskCustomFieldPill/TaskCustomFieldPill";
import {usePopTaskCustomFieldOptionPicker} from "./usePopTaskCustomFieldOptionPicker";

interface TaskCustomFieldSelectPillProps {
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedOptions: TaskCustomFieldOptionDto[];
    onPickedOptionsChange: (nextPickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => void;
}

const TaskCustomFieldSelectPill: React.FC<TaskCustomFieldSelectPillProps> = ({
                                                                                 projectIdOfTask,
                                                                                 taskCustomField,
                                                                                 pickedOptions,
                                                                                 onPickedOptionsChange
                                                                             }) => {
    const popOptionPicker = usePopTaskCustomFieldOptionPicker({projectIdOfTask, taskCustomField, pickedOptions, onPickedOptionsChange});

    return (
        <TaskCustomFieldPill
            taskCustomField={taskCustomField}
            shownValueOrNullWhenEmpty={pickedOptions.length == 0 ? null : <TaskCustomFieldOptionLabelsWithColorDots options={pickedOptions}/>}
            onClick={popOptionPicker}
            onClear={() => onPickedOptionsChange([])}
        />
    );
};

export default TaskCustomFieldSelectPill;
