import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import ConnectedAssistantList from "@/components/profile-screen/connectedAssistantList/ConnectedAssistantList";
import useTranslation from "@/locales/useTranslation";
import {useRetrieveMcpServerInfoQuery} from "@/store/api/mcpApi";
import Logger from "@/util/logger";
import React, {useEffect, useState} from "react";
import toast from "react-hot-toast";
import {LuCheck, LuCopy} from "react-icons/lu";
import styles from "./McpConnectionsSection.module.css";

interface McpConnectionsSectionProps {
}

const logger = Logger("McpConnectionsSection");

const McpConnectionsSection: React.FC<McpConnectionsSectionProps> = ({}) => {
    const {t} = useTranslation();
    const [copied, setCopied] = useState<boolean>(false);

    const {currentData: serverInfoResponse} = useRetrieveMcpServerInfoQuery();
    const enabled = serverInfoResponse?.data?.enabled == true;
    const serverUrl = serverInfoResponse?.data?.serverUrl;
    const documentationUrl = serverInfoResponse?.data?.documentationUrl;

    useEffect(() => {
        if (!copied) {
            return;
        }
        const timeout = setTimeout(() => setCopied(false), 2000);
        return () => clearTimeout(timeout);
    }, [copied]);

    if (!enabled || !serverUrl) {
        return null;
    }

    const copyServerUrl = async () => {
        try {
            await navigator.clipboard.writeText(serverUrl);
            setCopied(true);
        } catch (error) {
            logger.log({copyFailed: error});
            toast(t("mcpConnectionsCopyFailed"));
        }
    };

    return (
        <div className={styles.container}>
            <span className={styles.text}>{t("mcpConnectionsIntro")}</span>

            <div className={styles.urlBlock}>
                <div className={styles.urlLabel}>{t("mcpConnectionsServerUrlLabel")}</div>
                <div className={styles.urlRow}>
                    <code className={styles.url}>{serverUrl}</code>
                    <Button
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.filled}
                        onClick={copyServerUrl}
                    >
                        {copied ? <LuCheck className={styles.buttonIcon}/> : <LuCopy className={styles.buttonIcon}/>}
                        <span>{copied ? t("mcpConnectionsCopiedLabel") : t("mcpConnectionsCopyLabel")}</span>
                    </Button>
                </div>
            </div>

            <div className={styles.steps}>
                <div>
                    <h3 className={styles.stepTitle}>{t("mcpConnectionsClaudeStepsTitle")}</h3>
                    <ol className={styles.stepList}>
                        <li>{t("mcpConnectionsClaudeStep1")}</li>
                        <li>{t("mcpConnectionsClaudeStep2")}</li>
                        <li>{t("mcpConnectionsClaudeStep3")}</li>
                    </ol>
                </div>
                <div>
                    <h3 className={styles.stepTitle}>{t("mcpConnectionsChatgptStepsTitle")}</h3>
                    <ol className={styles.stepList}>
                        <li>{t("mcpConnectionsChatgptStep1")}</li>
                        <li>{t("mcpConnectionsChatgptStep2")}</li>
                        <li>{t("mcpConnectionsChatgptStep3")}</li>
                    </ol>
                </div>
            </div>

            <div className={styles.note}>{t("mcpConnectionsPrivateNetworkNote")}</div>
            {documentationUrl && (
                <a className={styles.docsLink} href={documentationUrl} target="_blank" rel="noreferrer noopener">
                    {t("mcpConnectionsDocsLink")}
                </a>
            )}

            <ConnectedAssistantList/>
        </div>
    );
};

export default McpConnectionsSection;
