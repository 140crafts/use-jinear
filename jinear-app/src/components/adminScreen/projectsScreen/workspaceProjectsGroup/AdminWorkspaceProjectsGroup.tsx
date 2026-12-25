import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import {useAdminRetrieveWorkspaceProjectsQuery} from "@/store/api/adminProjectApi";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import AdminProjectRow from "./projectRow/AdminProjectRow";
import styles from "./AdminWorkspaceProjectsGroup.module.css";

interface AdminWorkspaceProjectsGroupProps {
    workspace: WorkspaceDto;
}

const AdminWorkspaceProjectsGroup: React.FC<AdminWorkspaceProjectsGroupProps> = ({workspace}) => {
    const {t} = useTranslation();
    const {data: response, isFetching} = useAdminRetrieveWorkspaceProjectsQuery({workspaceId: workspace.workspaceId});

    return (
        <div className={styles.container}>
            <h3 className={styles.groupTitle}>{`${workspace.title} ${t("adminProjectsGroupTitleSuffix")}`}</h3>
            {response && response.data.length > 0 && (
                <div className={styles.tableWrapper}>
                    <table className={styles.table}>
                        <thead>
                        <tr>
                            <th className={styles.nameHeader}>{t("adminTableHeaderName")}</th>
                            <th className={styles.tagHeader}>{t("adminTableHeaderTag")}</th>
                            <th className={styles.actionsHeader}>{t("adminTableHeaderActions")}</th>
                        </tr>
                        </thead>
                        <tbody>
                        {response.data.map((project) => (
                            <AdminProjectRow
                                key={`admin-project-row-${project.projectId}`}
                                project={project}
                            />
                        ))}
                        </tbody>
                    </table>
                </div>
            )}
            {response && response.data.length == 0 && !isFetching && (
                <div className={styles.emptyStateContainer}>
                    <div className={styles.emptyLabel}>{t("adminProjectsGroupEmptyLabel")}</div>
                </div>
            )}
            {isFetching && !response && (
                <div className={styles.loading}>
                    <CircularLoading/>
                </div>
            )}
        </div>
    );
};

export default AdminWorkspaceProjectsGroup;
