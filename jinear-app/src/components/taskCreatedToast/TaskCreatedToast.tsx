import {copyTextToClipboard} from "@/util/clipboard";
import {HOST} from "@/util/constants";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import toast from "react-hot-toast";
import {FaCheck} from "react-icons/fa";
import Button, {ButtonHeight} from "../button";
import styles from "./TaskCreatedToast.module.css";
import {Link} from "react-router-dom";

interface TaskCreatedToastProps {
    taskLink: string;
    projectTaskNo: string;
}

const TaskCreatedToast: React.FC<TaskCreatedToastProps> = ({taskLink, projectTaskNo}) => {
    const {t} = useTranslation();

    const copyToClipboard = () => {
        copyTextToClipboard(`${HOST}/${taskLink}`);
        toast(t("newTaskCreatedToastCopiedToClipboard"));
    };

    return (
        <div className={styles.container}>
            <div className={styles.titleContainer}>
                <FaCheck/>
                <div className={styles.title}>{t("newTastCreatedToastText").replace("${taskNo}", projectTaskNo)}</div>
            </div>
            <div className={styles.actionButtonContainer}>
                <Button onClick={copyToClipboard} className={styles.button} heightVariant={ButtonHeight.short}>
                    {t("newTastCreatedToastCopyUrl")}
                </Button>

                <Button className={styles.button} heightVariant={ButtonHeight.short}>
                    <Link className={styles.button} to={`/${taskLink}`}>
                        {t("newTastCreatedToastGoToTask")}
                    </Link>
                </Button>
            </div>
        </div>
    );
};

export default TaskCreatedToast;
