import React from "react";
import styles from "./DropdownMenu.module.css";

interface DropdownMenuMessageProps {
    children: React.ReactNode;
}

const DropdownMenuMessage: React.FC<DropdownMenuMessageProps> = ({children}) => (
    <div className={styles.message}>{children}</div>
);

export default DropdownMenuMessage;
