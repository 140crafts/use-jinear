import type {TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import {OPTION_COLOR_WHEN_NONE_IS_SET} from "@/util/taskCustomFieldOptionColors";
import React from "react";
import styles from "./TaskCustomFieldOptionLabelsWithColorDots.module.css";

interface TaskCustomFieldOptionLabelsWithColorDotsProps {
    options: TaskCustomFieldOptionDto[];
}

const TaskCustomFieldOptionLabelsWithColorDots: React.FC<TaskCustomFieldOptionLabelsWithColorDotsProps> = ({options}) => {
    return options.map((option, optionIndex) => (
        <React.Fragment key={option.taskCustomFieldOptionId}>
            {optionIndex != 0 && ", "}
            <i
                className={styles.optionColorDot}
                style={{backgroundColor: `#${option.color ?? OPTION_COLOR_WHEN_NONE_IS_SET}`}}
            />
            {option.label}
        </React.Fragment>
    ));
};

export default TaskCustomFieldOptionLabelsWithColorDots;
