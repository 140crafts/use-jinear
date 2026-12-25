import Button, {ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import type {WorkspaceMemberInviteRequest} from "@/model/be/jinear-core";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {useInviteWorkspaceMutation} from "@/store/api/workspaceMemberInvitationApi";
import {popUpgradeWorkspacePlanModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import Logger from "@/util/logger";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React, {useEffect} from "react";
import {type SubmitHandler, useForm} from "react-hook-form";
import styles from "./WorkspaceMemberInvitationForm.module.css";

interface WorkspaceMemberInvitationFormProps {
    workspaceId: string;
    onInviteSuccess?: () => void;
}

const logger = Logger("WorkspaceMemberInvitationForm");

interface IWorkspaceMemberInviteForm {
    email: string;
    workspaceId: string;
    initialProjectId: string;
    isGuest: boolean;
}

type ASSIGNABLE_WORKSPACE_ROLE_TYPES = "ADMIN" | "MEMBER" | "GUEST";
const ASSIGNABLE_WORKSPACE_ROLES: ASSIGNABLE_WORKSPACE_ROLE_TYPES[] = ["ADMIN", "MEMBER"]; //, "GUEST"

const WorkspaceMemberInvitationForm: React.FC<WorkspaceMemberInvitationFormProps> = ({
                                                                                         workspaceId,
                                                                                         onInviteSuccess
                                                                                     }) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {register, handleSubmit, setFocus, setValue, watch} = useForm<WorkspaceMemberInviteRequest>();
    //@ts-ignore
    const forRole: ASSIGNABLE_WORKSPACE_ROLE_TYPES = watch("forRole");

    const {
        data: projectsResponse,
        isSuccess: isProjectsResponseSuccess,
        isError: isProjectsResponseError,
        isLoading: isProjectsResponseLoading,
    } = useRetrieveWorkspaceProjectsQuery(workspaceId);

    const [
        inviteWorkspace,
        {
            data: inviteWorkspaceResponse,
            isSuccess: isInviteSuccess,
            isLoading: isInviteLoading,
            isError: isInviteError,
            error: inviteWorkspaceErrorResponse,
        },
    ] = useInviteWorkspaceMutation();

    useEffect(() => {
        setFocus("email");
        setValue("forRole", "MEMBER");
    }, []);

    useEffect(() => {
        if (isInviteSuccess && onInviteSuccess) {
            onInviteSuccess();
        }
    }, [onInviteSuccess, isInviteSuccess]);

    useEffect(() => {
        // @ts-ignore
        if (isInviteError && inviteWorkspaceErrorResponse?.data?.errorCode == "14100") {
            dispatch(popUpgradeWorkspacePlanModal({visible: true, workspaceId}));
        }
    }, [inviteWorkspaceErrorResponse, isInviteError]);

    const submit: SubmitHandler<WorkspaceMemberInviteRequest> = (data) => {
        logger.log({data});
        inviteWorkspace(data);
    };

    return (
        <div className={styles.container}>
            {isProjectsResponseLoading ? (
                <CircularLoading/>
            ) : (
                <form
                    autoComplete="off"
                    id={"workspace-invitation-form"}
                    className={styles.form}
                    onSubmit={handleSubmit(submit)}
                    action="#"
                >
                    <input type="hidden" value={workspaceId} {...register("workspaceId")} />
                    <label className={styles.label} htmlFor={"new-member-mail"}>
                        {`${t("workspaceMemberInvititationFormEmailLabel")} *`}
                        <input id={"new-member-mail"}
                               type={"email"} {...register("email", {required: t("formRequiredField")})} />
                        <div className={styles.inputSubtext}>{t("workspaceMemberInvititationFormEmailText")}</div>
                    </label>

                    <div>
                        <label className={styles.label} htmlFor={"new-member-role"}>
                            {t("workspaceMemberInvititationFormForRoleLabel")}
                            <select id="new-member-role" {...register("forRole")}>
                                {ASSIGNABLE_WORKSPACE_ROLES.map((role) => (
                                    <option key={`new-member-role-${role}`} value={role}>
                                        {t(`workspaceMemberInvititationFormForRole_${role}`)}
                                    </option>
                                ))}
                            </select>
                        </label>
                        <div className="spacer-h-1"/>
                        <div className={cn(styles.inputSubtext, styles.inputRoleText)}>
                            {t(`workspaceMemberInvititationFormForRoleText_${forRole}`)}
                        </div>
                    </div>

                    <div>
                        <label className={styles.label} htmlFor={"new-member-initial-project"}>
                            {t("workspaceMemberInvititationFormInitialProject")}
                            <select id="new-member-initial-project" {...register("initialProjectId")}>
                                {projectsResponse?.data.map((project) => (
                                    <option key={`new-member-initial-project-${project.projectId}`} value={project.projectId}>
                                        {project.name}
                                    </option>
                                ))}
                            </select>
                        </label>
                        <div className="spacer-h-1"/>
                        <div className={styles.inputSubtext}>{t("workspaceMemberInvititationFormInitialProjectText")}</div>
                    </div>

                    <div className="spacer-h-4"/>

                    <Button
                        disabled={isInviteLoading}
                        loading={isInviteLoading}
                        type="submit"
                        className={styles.submitButton}
                        variant={ButtonVariants.contrast}
                    >
                        <div>{t("workspaceMemberInvititationFormSubmit")}</div>
                    </Button>
                    {/* <ErrorMessagee errors={errors} name="singleErrorInput" /> */}
                </form>
            )}
        </div>
    );
};

export default WorkspaceMemberInvitationForm;
