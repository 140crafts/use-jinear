import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {TaskInitializeRequest} from "@/model/be/jinear-core";
import {useRetrieveProjectMembersQuery} from "@/store/api/projectMemberApi";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import type {UseFormRegister, UseFormSetValue} from "react-hook-form";
import styles from "./MemberSelect.module.css";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";

interface MemberSelectProps {
    projectId: string;
    register: UseFormRegister<TaskInitializeRequest>;
    setValue: UseFormSetValue<TaskInitializeRequest>;
    labelClass: string;
    loadingClass: string;
    selectClass: string;
}

const MemberSelect: React.FC<MemberSelectProps> = ({
                                                       projectId,
                                                       setValue,
                                                       register,
                                                       labelClass,
                                                       loadingClass,
                                                       selectClass
                                                   }) => {
    const {t} = useTranslation();
    const currentAccountId = useTypedSelector(selectCurrentAccountId);

    const {
        data: projectMembersResponse,
        isSuccess: projectMembersIsSuccess,
        isLoading: projectMembersIsLoading,
        isError: projectMembersIsError,
    } = useRetrieveProjectMembersQuery({projectId}, {skip: projectId == null});

    const assignTaskToCurrentAccount = () => {
        setValue("assignedTo", currentAccountId);
    };

    return projectMembersIsLoading ? (
        <div className={cn(labelClass, styles.topicLabel, loadingClass)}>
            <CircularLoading size={18}/>
        </div>
    ) : (
        <label className={labelClass} htmlFor="task-assigned-to">
            {t("newTaskModalTaskAssignedToLabel")}
            <select
                disabled={!projectMembersResponse?.data?.hasContent}
                id="task-topic-id"
                className={selectClass}
                {...register("assignedTo")}
            >
                <option value={"no-assignee"}>{t("newTaskModalTaskTopicNoContentValue")}</option>

                {projectMembersResponse?.data?.content.map((projectMember) => (
                    <option key={projectMember.projectMemberId} value={projectMember.accountId}>
                        {projectMember?.account?.username}
                    </option>
                ))}
            </select>
            <Button
                className={styles.assignSelfButton}
                heightVariant={ButtonHeight.short}
                variant={ButtonVariants.filled}
                onClick={assignTaskToCurrentAccount}
            >
                {t("newTaskModalAssignToYourself")}
            </Button>
        </label>
    );
};

export default MemberSelect;
