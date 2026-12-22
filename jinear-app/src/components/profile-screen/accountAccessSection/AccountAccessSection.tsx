import GradientLine from "@/components/gradientLine/GradientLine";
import React from "react";
import styles from "./AccountAccessSection.module.css";

interface AccountAccessSectionProps {
    title: string;
    titleAction?: React.ReactNode;
    children: React.ReactNode;
}

const AccountAccessSection: React.FC<AccountAccessSectionProps> = ({title, titleAction, children}) => {
    return (
        <div className={styles.container}>
            <div className={styles.titleContainer}>
                <div className={styles.titleRow}>
                    <h3 className="flex-1">{title}</h3>
                    {titleAction}
                </div>
                <GradientLine/>
            </div>
            <div className={styles.rows}>{children}</div>
        </div>
    );
};

export default AccountAccessSection;
