import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";
import Line from "@/components/line/Line";
import Modal from "@/components/modal/modal/Modal";
import Pagination from "@/components/pagination/Pagination";
import SegmentedControl from "@/components/segmentedControl/SegmentedControl";
import type {AccountDto, ProjectMemberDto, ProjectMemberRoleType} from "@/model/be/jinear-core";
import {
    useAdminAddProjectMemberMutation,
    useAdminRemoveProjectMemberMutation,
    useAdminRetrieveProjectMembersQuery
} from "@/store/api/adminProjectApi";
import {
    closeAdminProjectMembersModal,
    closeDialogModal,
    popAdminAccountPickerModal,
    popDialogModal,
    selectAdminProjectMembersModalProject,
    selectAdminProjectMembersModalVisible
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, {useEffect, useState} from "react";
import toast from "react-hot-toast";
import styles from "./AdminProjectMembersModal.module.css";

interface AdminProjectMembersModalProps {
}

const AdminProjectMembersModal: React.FC<AdminProjectMembersModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [page, setPage] = useState<number>(0);
    const [pickedAccount, setPickedAccount] = useState<AccountDto | undefined>();
    const [role, setRole] = useState<ProjectMemberRoleType>("MEMBER");

    const visible = useTypedSelector(selectAdminProjectMembersModalVisible);
    const project = useTypedSelector(selectAdminProjectMembersModalProject);
    const projectId = project?.projectId;

    const {data: response, isLoading, isFetching} = useAdminRetrieveProjectMembersQuery(
        {projectId: projectId ?? "", page},
        {skip: !visible || !projectId}
    );
    const [adminAddProjectMember, {isLoading: isAddLoading, isSuccess: isAddSuccess}] = useAdminAddProjectMemberMutation();
    const [adminRemoveProjectMember, {isLoading: isRemoveLoading, isSuccess: isRemoveSuccess, originalArgs: removedMember}] = useAdminRemoveProjectMemberMutation();

    useEffect(() => {
        setPage(0);
        setPickedAccount(undefined);
    }, [projectId]);

    useEffect(() => {
        if (isAddSuccess) {
            toast(t("adminMemberAddedToast"));
            setPickedAccount(undefined);
        }
    }, [isAddSuccess]);

    useEffect(() => {
        if (isRemoveSuccess) {
            toast(t("adminMemberRemovedToast"));
        }
    }, [isRemoveSuccess]);

    const close = () => {
        dispatch(closeAdminProjectMembersModal());
    };

    const popAccountPicker = () => {
        dispatch(popAdminAccountPickerModal({
            visible: true,
            workspaceId: project?.workspaceId,
            onPick: setPickedAccount
        }));
    };

    const popRemoveDialog = (member: ProjectMemberDto) => {
        dispatch(
            popDialogModal({
                visible: true,
                title: t("adminMemberRemoveDialogTitle"),
                content: t("adminMemberRemoveDialogContent"),
                confirmButtonLabel: t("adminMemberRemoveDialogConfirmLabel"),
                onConfirm: () => {
                    adminRemoveProjectMember({projectMemberId: member.projectMemberId});
                    dispatch(closeDialogModal());
                }
            })
        );
    };

    const onAddClick = () => {
        if (projectId && pickedAccount) {
            adminAddProjectMember({projectId, body: {accountId: pickedAccount.accountId, role}});
        }
    };

    return (
        <Modal
            visible={visible}
            title={t("adminProjectMembersModalTitle")}
            hasTitleCloseButton={true}
            requestClose={close}
            bodyClass={styles.body}
        >
            <div className={styles.projectTitle}>{project?.name}</div>

            <div className={styles.header}>
                {response && (
                    <Pagination
                        id={"admin-project-members-paginator"}
                        className={styles.pagination}
                        pageNumber={response.data.number}
                        pageSize={response.data.size}
                        totalPages={response.data.totalPages}
                        totalElements={response.data.totalElements}
                        hasPrevious={response.data.hasPrevious}
                        hasNext={response.data.hasNext}
                        isLoading={isLoading || isFetching}
                        page={page}
                        setPage={setPage}
                    />
                )}
            </div>

            <div className={styles.list}>
                {response?.data.hasContent && (
                    <div className={styles.tableWrapper}>
                        <table className={styles.table}>
                            <thead>
                            <tr>
                                <th className={styles.emailHeader}>{t("adminTableHeaderEmail")}</th>
                                <th>{t("adminTableHeaderRole")}</th>
                                <th className={styles.actionsHeader}>{t("adminTableHeaderActions")}</th>
                            </tr>
                            </thead>
                            <tbody>
                            {response.data.content.map((member) => (
                                <tr key={`admin-project-member-${member.projectMemberId}`}>
                                    <td className={styles.emailCell}>{member.account.email}</td>
                                    <td className={styles.roleCell}>{t(`projectMemberRole_${member.role}`)}</td>
                                    <td className={styles.actionsCell}>
                                        <Button
                                            heightVariant={ButtonHeight.short}
                                            variant={ButtonVariants.filled}
                                            disabled={isRemoveLoading}
                                            loading={isRemoveLoading && removedMember?.projectMemberId == member.projectMemberId}
                                            onClick={() => popRemoveDialog(member)}
                                        >
                                            {t("adminMembersModalRemoveButtonLabel")}
                                        </Button>
                                    </td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
                {!response?.data.hasContent && !isFetching && (
                    <div className={styles.emptyLabel}>{t("adminMembersModalEmptyLabel")}</div>
                )}
                {isFetching && !response && (
                    <div className={styles.loading}>
                        <CircularLoading/>
                    </div>
                )}
            </div>

            <Line/>

            <div className={styles.addSection}>
                <div className={styles.addSectionTitle}>{t("adminMembersModalAddSectionTitle")}</div>
                <Button
                    variant={ButtonVariants.filled}
                    onClick={popAccountPicker}
                >
                    {pickedAccount ? pickedAccount.email : t("adminMembersModalPickAccountLabel")}
                </Button>
                <SegmentedControl
                    id={"admin-project-member-role"}
                    name={"admin-project-member-role"}
                    defaultIndex={1}
                    segments={[
                        {label: t("projectMemberRole_ADMIN"), value: "ADMIN"},
                        {label: t("projectMemberRole_MEMBER"), value: "MEMBER"},
                        {label: t("projectMemberRole_GUEST"), value: "GUEST"}
                    ]}
                    callback={(value) => setRole(value as ProjectMemberRoleType)}
                />
                <Button
                    variant={ButtonVariants.contrast}
                    disabled={!pickedAccount || isAddLoading}
                    loading={isAddLoading}
                    onClick={onAddClick}
                >
                    {t("adminMembersModalAddButtonLabel")}
                </Button>
            </div>
        </Modal>
    );
};

export default AdminProjectMembersModal;
