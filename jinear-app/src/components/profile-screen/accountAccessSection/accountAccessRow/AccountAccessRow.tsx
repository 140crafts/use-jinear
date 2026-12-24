import cn from "classnames";
import React from "react";
import type {IconType} from "react-icons";
import styles from "./AccountAccessRow.module.scss";

export interface AccountAccessCell {
    label?: string | null;
    tooltip?: string;
    wrap?: "betweenWords" | "anywhere";
}

interface AccountAccessRowProps {
    icon: IconType;
    title: string;
    detailCells: AccountAccessCell[];
    lastActivityCell: AccountAccessCell;
    actionIsAlwaysVisible?: boolean;
    children: React.ReactNode;
}

const AccountAccessRow: React.FC<AccountAccessRowProps> = ({
                                                               icon,
                                                               title,
                                                               detailCells,
                                                               lastActivityCell,
                                                               actionIsAlwaysVisible = false,
                                                               children
                                                           }) => {
    return (
        <tr className={styles.container}>
            <td>
                <div className={styles.titleContainer}>
                    {React.createElement(icon, {size: 17, className: styles.icon})}
                    <span className={cn(styles.title, "single-line")}>{title}</span>
                </div>
            </td>
            {detailCells.map(({label, tooltip, wrap}, index) => (
                <td key={index} className={cn(styles.detailCell, wrap && styles[wrap])}>
                    <span data-tooltip={tooltip}>{label}</span>
                </td>
            ))}
            <td className={styles.lastActivityCell}>
                <span data-tooltip-right={lastActivityCell.tooltip}>{lastActivityCell.label}</span>
            </td>
            <td className={styles.actionCell}>
                <div className={cn(styles.action, !actionIsAlwaysVisible && styles.actionShownOnHover)}>{children}</div>
            </td>
        </tr>
    );
};

export default AccountAccessRow;
