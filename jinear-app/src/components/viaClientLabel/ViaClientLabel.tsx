import useTranslation from "@/locales/useTranslation";
import {retrieveIconOfConnectedClient} from "@/util/connectedClientIcon";
import React from "react";
import styles from "./ViaClientLabel.module.css";

interface ViaClientLabelProps {
    clientName: string;
}

const ViaClientLabel: React.FC<ViaClientLabelProps> = ({clientName}) => {
    const {t} = useTranslation();

    return (
        <span className={styles.container}>
            {React.createElement(retrieveIconOfConnectedClient(clientName), {className: styles.icon})}
            {t("viaClientLabel").replace("${clientName}", () => clientName)}
        </span>
    );
};

export default ViaClientLabel;
