import useTranslation from "@/locales/useTranslation";
import React from "react";
import {LuBot} from "react-icons/lu";
import styles from "./ViaClientLabel.module.css";

interface ViaClientLabelProps {
    clientName: string;
}

const ViaClientLabel: React.FC<ViaClientLabelProps> = ({clientName}) => {
    const {t} = useTranslation();

    return (
        <span className={styles.container}>
            <LuBot className={styles.icon}/>
            {t("viaClientLabel").replace("${clientName}", () => clientName)}
        </span>
    );
};

export default ViaClientLabel;
