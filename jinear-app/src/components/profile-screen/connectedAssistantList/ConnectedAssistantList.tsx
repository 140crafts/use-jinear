import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import {useRetrieveOauthConnectionsQuery, useRevokeOauthConnectionMutation} from "@/store/api/oauthApi";
import {changeLoadingModalVisibility} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {calculateDateDiff} from "@/util/DateHelper";
import React, {useEffect} from "react";
import styles from "./ConnectedAssistantList.module.css";

const ConnectedAssistantList: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {currentData: connectionsResponse} = useRetrieveOauthConnectionsQuery();
    const [revokeConnection, {isLoading: isRevokeLoading}] = useRevokeOauthConnectionMutation();

    useEffect(() => {
        dispatch(changeLoadingModalVisibility({visible: isRevokeLoading}));
    }, [dispatch, isRevokeLoading]);

    const disconnect = (oauthConnectionId: string) => () => {
        revokeConnection({oauthConnectionId});
    };

    return (
        <div className={styles.container}>
            <h3>{t("mcpConnectionsListTitle")}</h3>
            {connectionsResponse?.data?.length == 0 && <span className={styles.text}>{t("mcpConnectionsListEmpty")}</span>}
            <div className={styles.connectionList}>
                {connectionsResponse?.data?.map((connection) => (
                    <div key={connection.oauthConnectionId} className={styles.connectionRow}>
                        <div className={styles.connectionText}>
                            <div className={styles.connectionHost}>{connection.clientDisplayHost}</div>
                            {connection.clientName && (
                                <div className={styles.connectionName}>{connection.clientName}</div>
                            )}
                            <div className={styles.connectionMeta}>
                                {connection.lastUsedAt
                                    ? `${t("mcpConnectionsLastUsedLabel")} ${calculateDateDiff(connection.lastUsedAt)}`
                                    : t("mcpConnectionsNeverUsedLabel")}
                            </div>
                        </div>
                        <Button
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.outline}
                            disabled={isRevokeLoading}
                            onClick={disconnect(connection.oauthConnectionId)}
                        >
                            {t("mcpConnectionsDisconnectButton")}
                        </Button>
                    </div>
                ))}
            </div>
        </div>
    );
};

export default ConnectedAssistantList;
