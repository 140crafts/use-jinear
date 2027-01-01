import {useThemeSettings} from "@/components/themeProvider/ThemeProvider";
import cn from "classnames";
import React from "react";
import styles from "./BlindsShadow.module.css";

const BlindsShadow: React.FC = () => {
    const {theme} = useThemeSettings();
    return <div className={cn(styles.blinds, theme.appearance == "light" ? styles.shadow : styles.light)}/>;
};

export default BlindsShadow;
