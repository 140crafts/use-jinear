import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import AccountAccessRow from "@/components/profile-screen/accountAccessSection/accountAccessRow/AccountAccessRow";
import AccountAccessSection from "@/components/profile-screen/accountAccessSection/AccountAccessSection";
import useTranslation from "@/locales/useTranslation";
import type {OauthConnectionDto} from "@/model/be/jinear-core";
import {useRetrieveOauthConnectionsQuery, useRevokeOauthConnectionMutation} from "@/store/api/oauthApi";
import {changeLoadingModalVisibility} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {retrieveIconOfConnectedClient} from "@/util/connectedClientIcon";
import {calculateDateDiff} from "@/util/DateHelper";
import {format} from "date-fns";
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

    const retrieveLastUsedCell = ({lastUsedAt}: OauthConnectionDto) => lastUsedAt
        ? {label: calculateDateDiff(lastUsedAt), tooltip: format(new Date(lastUsedAt), t("dateTimeFormat"))}
        : {label: t("mcpConnectionsNeverUsedLabel")};

    return (
        <AccountAccessSection
            title={t("mcpConnectionsListTitle")}
            columnLabels={[
                t("mcpConnectionsAddressColumn"),
                t("mcpConnectionsNameColumn"),
                t("mcpConnectionsLastUsedLabel")
            ]}
            hasRows={!!connectionsResponse?.data?.length}
            placeholder={connectionsResponse?.data?.length == 0 && (
                <span className={styles.emptyText}>{t("mcpConnectionsListEmpty")}</span>
            )}
        >
            {connectionsResponse?.data?.map((connection) => (
                <AccountAccessRow
                    key={connection.oauthConnectionId}
                    icon={retrieveIconOfConnectedClient(connection.clientName || connection.clientDisplayHost)}
                    title={connection.clientDisplayHost}
                    detailCells={[{label: connection.clientName, wrap: "betweenWords"}]}
                    lastActivityCell={retrieveLastUsedCell(connection)}
                >
                    <Button
                        variant={ButtonVariants.default}
                        heightVariant={ButtonHeight.short}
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
