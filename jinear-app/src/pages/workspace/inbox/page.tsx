import InboxScreenHeader from "@/components/inboxScreen/inboxScreenHeader/InboxScreenHeader";
import NotificationList from "@/components/inboxScreen/notificationList/NotificationList";
import type {ProjectDto} from "@/model/be/jinear-core";
import {api} from "@/store/api/api";
import {useRetrieveNotificationsQuery, useRetrieveProjectNotificationsQuery} from "@/store/api/notificationEventApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import React, {useEffect, useState} from "react";
import styles from "./index.module.css";
import {useParams} from "react-router-dom";

interface InboxScreenProps {
}

const InboxScreen: React.FC<InboxScreenProps> = ({}) => {
    const {workspaceName} = useParams();
    const dispatch = useAppDispatch();
    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));

    const [filterBy, setFilterBy] = useState<ProjectDto>();

    const [page, setPage] = useState<number>(0);

    const {
        currentData: currentWorkspaceNotificationsResponse,
        data: retainedWorkspaceNotificationsResponse,
        fulfilledTimeStamp: workspaceNotificationsFulfilledTimeStamp,
        isLoading: isWorkspaceNotificationsLoading,
        isFetching: isWorkspaceNotificationsFetching,
    } = useRetrieveNotificationsQuery(
        {workspaceId: workspace?.workspaceId || "", page},
        // The fetch marks the notifications as read, so prefetched data must not replace it.
        {skip: workspace == null, refetchOnMountOrArgChange: true}
    );
    // Args only change by page here, so keeping the previous page visible while the next loads is safe.
    const workspaceNotificationsResponse = currentWorkspaceNotificationsResponse ?? retainedWorkspaceNotificationsResponse;

    const {
        // Strict currentData: retained data could belong to another project after a filter switch.
        currentData: projectNotificationsResponse,
        fulfilledTimeStamp: projectNotificationsFulfilledTimeStamp,
        isLoading: isProjectNotificationsLoading,
        isFetching: isProjectNotificationsFetching,
    } = useRetrieveProjectNotificationsQuery(
        {workspaceId: workspace?.workspaceId || "", projectId: filterBy?.projectId || "", page},
        {skip: workspace == null || filterBy == null}
    );

    const changeFilterBy: typeof setFilterBy = (value) => {
        setFilterBy(value);
        setPage(0);
    };

    const fulfilledTimeStamp = filterBy ? projectNotificationsFulfilledTimeStamp : workspaceNotificationsFulfilledTimeStamp;
    const isLoading = filterBy ? isProjectNotificationsLoading : isWorkspaceNotificationsLoading;
    const isFetching = filterBy ? isProjectNotificationsFetching : isWorkspaceNotificationsFetching;
    const response = filterBy ? projectNotificationsResponse : workspaceNotificationsResponse;

    useEffect(() => {
        dispatch(api.util.invalidateTags(["v1/notification/event/{workspaceId}/unread-count"]));
    }, [fulfilledTimeStamp, dispatch]);

    return (
        <div className={styles.container}>
            <InboxScreenHeader filterBy={filterBy} setFilterBy={changeFilterBy} workspace={workspace}/>
            <NotificationList data={response?.data} isFetching={isFetching} isLoading={isLoading} page={page}
                              setPage={setPage}/>
        </div>
    );
};

export default InboxScreen;
