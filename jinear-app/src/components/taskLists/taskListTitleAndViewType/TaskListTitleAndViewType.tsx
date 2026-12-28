import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import React, {useEffect, useState} from "react";
import {IoList, IoStatsChart} from "react-icons/io5";
import styles from "./TaskListTitleAndViewType.module.css";
import cn from "classnames";

export type TaskDisplayFormat = "LIST" | "WFS_COLUMN";

interface TaskListTitleAndViewTypeProps {
    projectUsername: string;
    taskDisplayFormat?: TaskDisplayFormat;
    onTaskDisplayFormatChange?: (format: TaskDisplayFormat) => void;
}

const setProjectDefaultDisplayFormat = (projectUsername: string, format: TaskDisplayFormat) => {
    if (typeof window === "object") {
        localStorage.setItem(`df-${projectUsername}`, format);
    }
};

const TaskListTitleAndViewType: React.FC<TaskListTitleAndViewTypeProps> = ({
                                                                               projectUsername,
                                                                               taskDisplayFormat = "WFS_COLUMN",
                                                                               onTaskDisplayFormatChange
                                                                           }) => {
    const {t} = useTranslation();
    const [displayFormat, setDisplayFormat] = useState<TaskDisplayFormat>(taskDisplayFormat);

    useEffect(() => {
        if (taskDisplayFormat != displayFormat) {
            onTaskDisplayFormatChange?.(displayFormat);
        }
    }, [displayFormat]);

    useEffect(() => {
        setDisplayFormat(taskDisplayFormat);
    }, [taskDisplayFormat]);

    const changeDisplayFormatToList = () => {
        setDisplayFormat("LIST");
        setProjectDefaultDisplayFormat(projectUsername, "LIST");
    };

    const changeDisplayFormatToWfsColumn = () => {
        setDisplayFormat("WFS_COLUMN");
        setProjectDefaultDisplayFormat(projectUsername, "WFS_COLUMN");
    };

    return (
        <div className={styles.container}>
            <div className={styles.viewTypeButtonContainer}>
                <Button
                    onClick={changeDisplayFormatToList}
                    variant={displayFormat == "LIST" ? ButtonVariants.filled2 : ButtonVariants.filled}
                    className={styles.button}
                    heightVariant={ButtonHeight.short}
                >
                    <IoList className={'icon'}/>
                    {t("taskListTitleAndViewTypeListLabel")}
                </Button>
                <Button
                    onClick={changeDisplayFormatToWfsColumn}
                    variant={displayFormat == "WFS_COLUMN" ? ButtonVariants.filled2 : ButtonVariants.filled}
                    className={styles.button}
                    heightVariant={ButtonHeight.short}
                >
                    <IoStatsChart className={cn(styles.wfsColumnIcon, 'icon')}/>
                    {t("taskListTitleAndViewTypeStatusColumnsLabel")}
                </Button>
            </div>
        </div>
    );
};

export default TaskListTitleAndViewType;
