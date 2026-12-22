import React from "react";
import type {IconType} from "react-icons";
import styles from "./AccountAccessRow.module.css";

interface AccountAccessRowProps {
    icon: IconType;
    title: string;
    details: string[];
    children?: React.ReactNode;
}

const AccountAccessRow: React.FC<AccountAccessRowProps> = ({icon, title, details, children}) => {
    return (
        <div className={styles.container}>
            <div className={styles.iconTile}>
                {React.createElement(icon, {size: 14})}
            </div>
            <div className={styles.info}>
                <b className="single-line">{title}</b>
                {details.filter(Boolean).map((detail) => (
                    <span key={detail} className={styles.detail}>{detail}</span>
                ))}
            </div>
            {children}
        </div>
    );
};

export default AccountAccessRow;
