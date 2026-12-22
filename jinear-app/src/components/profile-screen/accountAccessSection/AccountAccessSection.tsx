import TaskSectionHeader from "@/components/taskDetail/taskSectionHeader/TaskSectionHeader";
import React from "react";
import styles from "./AccountAccessSection.module.scss";

interface AccountAccessSectionProps {
    title: string;
    titleAction?: React.ReactNode;
    columnLabels: string[];
    hasRows: boolean;
    placeholder?: React.ReactNode;
    children: React.ReactNode;
}

const AccountAccessSection: React.FC<AccountAccessSectionProps> = ({
                                                                       title,
                                                                       titleAction,
                                                                       columnLabels,
                                                                       hasRows,
                                                                       placeholder,
                                                                       children
                                                                   }) => {
    return (
        <div className={styles.container}>
            <TaskSectionHeader title={title}>{titleAction}</TaskSectionHeader>
            {!hasRows && placeholder}
            {hasRows && (
                <div className={styles.tableContainer}>
                    <table className={styles.table}>
                        <thead>
                        <tr>
                            {columnLabels.map((columnLabel) => <th key={columnLabel} scope="col">{columnLabel}</th>)}
                            <td/>
                        </tr>
                        </thead>
                        <tbody>{children}</tbody>
                    </table>
                </div>
            )}
        </div>
    );
};

export default AccountAccessSection;
