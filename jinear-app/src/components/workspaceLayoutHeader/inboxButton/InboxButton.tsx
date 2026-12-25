import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {WorkspaceDto} from "@/be/jinear-core.ts";
import {api} from "@/api/api.ts";
import {useRetrieveUnreadNotificationCountQuery} from "@/api/notificationEventApi.ts";
import useTranslation from "@/locals/useTranslation.ts";
import {useAppDispatch} from "@/store";
import React from "react";
import {LuBell} from "react-icons/lu";
import styles from "./InboxButton.module.css";

interface InboxButtonProps {
    workspace?: WorkspaceDto | null;
    isActive: boolean;
}

const InboxButton: React.FC<InboxButtonProps> = ({isActive, workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();

    const {data: countResponse} = useRetrieveUnreadNotificationCountQuery(
        {workspaceId: workspace?.workspaceId || ""},
        {skip: workspace == null}
    );
    const unreadCount = countResponse?.unreadNotificationCount ? countResponse?.unreadNotificationCount : 0;
    const unreadLabel = unreadCount == 0 ? "" : unreadCount > 99 ? "99+" : `${unreadCount}`;

    const refetchNotifications = () => {
        dispatch(api.util.invalidateTags([
            "v1/notification/event/{workspaceId}",
            "v1/notification/event/{workspaceId}/project/{projectId}"
        ]));
    };

    return (
        <Button
            href={`/${workspace?.username}/inbox`}
            onClick={refetchNotifications}
            shortcut="inbox"
            data-tooltip={t("mainFeaturesMenuLabelNotifications")}
            variant={isActive ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
            heightVariant={ButtonHeight.short}
            className={styles.container}
            aria-label={t("mainFeaturesMenuLabelNotifications")}
        >
            <LuBell className={'icon'} size={16}/>
            {unreadCount != 0 && <span className={styles.unreadBadge}>{unreadLabel}</span>}
        </Button>
    );
};

export default InboxButton;
