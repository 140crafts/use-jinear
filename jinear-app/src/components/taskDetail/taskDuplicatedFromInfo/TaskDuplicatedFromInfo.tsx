import useTranslation from "@/locales/useTranslation";
import React from "react";
import {Link} from "react-router-dom";
import {useTask} from "../context/TaskDetailContext";
import styles from "./TaskDuplicatedFromInfo.module.css";

const TaskDuplicatedFromInfo: React.FC = () => {
    const {t} = useTranslation();
    const {duplicatedFromTask} = useTask();

    if (!duplicatedFromTask) {
        return null;
    }

    const {project, projectTagNo, title, workspace} = duplicatedFromTask;
    const taskTag = `${project?.tag}-${projectTagNo}`;

    return (
        <div className={styles.container}>
            {t("taskDetailDuplicatedFromLabel")}{" "}
            <Link className={styles.link} to={`/${workspace?.username}/task/${taskTag}`} title={title}>{taskTag}</Link>
        </div>
    );
};

export default TaskDuplicatedFromInfo;
