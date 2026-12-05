import useTranslation from "@/locales/useTranslation";
import cn from "classnames";
import React from "react";
import styles from "./TaskCustomFieldValueButton.module.css";

interface TaskCustomFieldValueButtonProps {
    shownValueIsEmpty: boolean;
    disabled: boolean;
    onClick: () => void;
    className?: string;
    children?: React.ReactNode;
}

const TaskCustomFieldValueButton: React.FC<TaskCustomFieldValueButtonProps> = ({
                                                                                   shownValueIsEmpty,
                                                                                   disabled,
                                                                                   onClick,
                                                                                   className,
                                                                                   children
                                                                               }) => {
    const {t} = useTranslation();

    return (
        <button
            type="button"
            className={cn(styles.valueButton, shownValueIsEmpty && styles.empty, className)}
            disabled={disabled}
            onClick={onClick}
        >
            {shownValueIsEmpty ? t("taskCustomFieldValueEmpty") : children}
        </button>
    );
};

export default TaskCustomFieldValueButton;
