import {SHORTCUT_ATTRIBUTE, type ShortcutId} from "@/keyboard/keymap";
import React from "react";
import {LuCheck} from "react-icons/lu";
import {Link} from "react-router-dom";
import styles from "./DropdownMenu.module.css";

interface DropdownMenuItemProps {
    icon: React.ReactNode;
    label: string;
    title?: string;
    value?: string;
    endIcon?: React.ReactNode;
    href?: string;
    isCurrent?: boolean;
    isChecked?: boolean;
    disabled?: boolean;
    shortcut?: ShortcutId;
    onSelect?: () => void;
}

const DropdownMenuItem: React.FC<DropdownMenuItemProps> = ({
                                                               icon,
                                                               label,
                                                               title,
                                                               value,
                                                               endIcon,
                                                               href,
                                                               isCurrent,
                                                               isChecked,
                                                               disabled,
                                                               shortcut,
                                                               onSelect
                                                           }) => {
    const itemProps = {
        role: isChecked == null ? "menuitem" : "menuitemcheckbox",
        className: styles.item,
        title,
        "aria-current": isCurrent,
        "aria-checked": isChecked,
        onClick: onSelect,
        ...(shortcut && {[SHORTCUT_ATTRIBUTE]: shortcut})
    };
    const content = (
        <>
            <span className={styles.icon}>{icon}</span>
            <span className={styles.label}>{label}</span>
            {value && <span className={styles.value}>{value}</span>}
            {(endIcon || isChecked) && <span className={styles.icon}>{endIcon || <LuCheck/>}</span>}
        </>
    );

    return href
        ? <Link to={href} {...itemProps}>{content}</Link>
        : <button type="button" disabled={disabled} {...itemProps}>{content}</button>;
};

export default DropdownMenuItem;
