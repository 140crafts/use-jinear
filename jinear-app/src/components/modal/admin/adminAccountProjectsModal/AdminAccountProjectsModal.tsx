import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";
import Modal from "@/components/modal/modal/Modal";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import {useAdminRetrieveAccountProjectsQuery, useAdminRetrieveAccountWorkspacesQuery} from "@/store/api/adminAccountApi";
import {
    closeAdminAccountProjectsModal,
    selectAdminAccountProjectsModalAccount,
    selectAdminAccountProjectsModalVisible
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, {useMemo} from "react";
import styles from "./AdminAccountProjectsModal.module.css";

interface AdminAccountProjectsModalProps {
}

const AdminAccountProjectsModal: React.FC<AdminAccountProjectsModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectAdminAccountProjectsModalVisible);
    const account = useTypedSelector(selectAdminAccountProjectsModalAccount);
    const accountId = account?.accountId;
    const {data: response, isFetching} = useAdminRetrieveAccountProjectsQuery(
        {accountId: accountId ?? ""},
        {skip: !visible || !accountId}
    );
    const {data: workspacesResponse} = useAdminRetrieveAccountWorkspacesQuery(
        {accountId: accountId ?? ""},
        {skip: !visible || !accountId}
    );
    const workspaceById = useMemo(() => {
        const map: Record<string, WorkspaceDto> = {};
        workspacesResponse?.data.forEach((membership) => {
            map[membership.workspace.workspaceId] = membership.workspace;
        });
        return map;
    }, [workspacesResponse]);

    const close = () => {
        dispatch(closeAdminAccountProjectsModal());
    };

    return (
        <Modal
            visible={visible}
            title={t("adminAccountProjectsModalTitle")}
            hasTitleCloseButton={true}
            requestClose={close}
            bodyClass={styles.body}
        >
            <div className={styles.accountEmail}>{account?.email}</div>
            {response && response.data.length > 0 && (
                <div className={styles.tableWrapper}>
                    <table className={styles.table}>
                        <thead>
                        <tr>
                            <th className={styles.titleHeader}>{t("adminTableHeaderName")}</th>
                            <th>{t("adminTableHeaderWorkspace")}</th>
                            <th>{t("adminTableHeaderRole")}</th>
                        </tr>
                        </thead>
                        <tbody>
                        {response.data.map((membership) => (
                            <tr key={`admin-account-project-${membership.projectMemberId}`}>
                                <td className={styles.titleCell}>{membership.project?.name}</td>
                                <td className={styles.paleCell}>
                                    {workspaceById[membership.workspaceId]?.title ?? membership.project?.workspaceUsername}
                                </td>
                                <td className={styles.roleCell}>{t(`projectMemberRole_${membership.role}`)}</td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                </div>
            )}
            {response && response.data.length == 0 && !isFetching && (
                <div className={styles.emptyLabel}>{t("adminAccountProjectsModalEmptyLabel")}</div>
            )}
            {isFetching && !response && (
                <div className={styles.loading}>
                    <CircularLoading/>
                </div>
            )}
        </Modal>
    );
};

export default AdminAccountProjectsModal;
