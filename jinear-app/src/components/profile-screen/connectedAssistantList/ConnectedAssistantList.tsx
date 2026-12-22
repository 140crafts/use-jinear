import Button, {ButtonVariants} from "@/components/button";
import AccountAccessRow from "@/components/profile-screen/accountAccessSection/accountAccessRow/AccountAccessRow";
import AccountAccessSection from "@/components/profile-screen/accountAccessSection/AccountAccessSection";
import useTranslation from "@/locales/useTranslation";
import type {OauthConnectionDto} from "@/model/be/jinear-core";
import {useRetrieveOauthConnectionsQuery, useRevokeOauthConnectionMutation} from "@/store/api/oauthApi";
import {changeLoadingModalVisibility} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {calculateDateDiff} from "@/util/DateHelper";
import React, {useEffect} from "react";
import {LuBot} from "react-icons/lu";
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

    const retrieveLastUsedLabel = ({lastUsedAt}: OauthConnectionDto) => lastUsedAt
        ? `${t("mcpConnectionsLastUsedLabel")} ${calculateDateDiff(lastUsedAt)}`
        : t("mcpConnectionsNeverUsedLabel");

    return (
        <AccountAccessSection title={t("mcpConnectionsListTitle")}>
            {connectionsResponse?.data?.length == 0 && (
                <span className={styles.emptyText}>{t("mcpConnectionsListEmpty")}</span>
            )}
            {connectionsResponse?.data?.map((connection) => (
                <AccountAccessRow
                    key={connection.oauthConnectionId}
                    icon={LuBot}
                    title={connection.clientDisplayHost}
                    details={[[connection.clientName, retrieveLastUsedLabel(connection)].filter(Boolean).join(" · ")]}
                >
                    <Button
                        variant={ButtonVariants.hoverFilled2}
                        disabled={isRevokeLoading}
                        onClick={disconnect(connection.oauthConnectionId)}
                    >
                        {t("mcpConnectionsDisconnectButton")}
                    </Button>
                </AccountAccessRow>
            ))}
        </AccountAccessSection>
    );
};

export default ConnectedAssistantList;
