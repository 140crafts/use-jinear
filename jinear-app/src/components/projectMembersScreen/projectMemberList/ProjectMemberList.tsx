import Pagination from "@/components/pagination/Pagination";
import {useRetrieveProjectMembersQuery} from "@/store/api/projectMemberApi";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React, {useState} from "react";
import styles from "./ProjectMemberList.module.scss";
import ProjectMemberRow from "./projectMemberRow/ProjectMemberRow";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";

interface ProjectMemberListProps {
    projectId: string;
}

const ProjectMemberList: React.FC<ProjectMemberListProps> = ({projectId}) => {
    const {t} = useTranslation();
    const [page, setPage] = useState<number>(0);

    const {data: projectMembersResponse, isSuccess, isLoading, isFetching, isError} = useRetrieveProjectMembersQuery({
        projectId,
        page
    });

    return (
        <div className={styles.container}>
            <div className={styles.header}>
                {projectMembersResponse && (
                    <Pagination
                        id={`active-invitation-list-paginator`}
                        className={styles.pagination}
                        pageNumber={projectMembersResponse.data.number}
                        pageSize={projectMembersResponse.data.size}
                        totalPages={projectMembersResponse.data.totalPages}
                        totalElements={projectMembersResponse.data.totalElements}
                        hasPrevious={projectMembersResponse.data.hasPrevious}
                        hasNext={projectMembersResponse.data.hasNext}
                        isLoading={isLoading || isFetching}
                        page={page}
                        setPage={setPage}
                    />
                )}
            </div>

            <div className={cn(styles.content, styles.gradientBg)}>
                {projectMembersResponse?.data.content.map((member) => (
                    <ProjectMemberRow key={`list-project-member-${member.projectMemberId}`} projectMember={member}/>
                ))}

                {!projectMembersResponse?.data.hasContent && !isFetching && (
                    <div className={styles.emptyStateContainer}>
                        <div className={styles.emptyLabel}>{t("activeWorkspaceMemberListEmptyMessage")}</div>
                    </div>
                )}
            </div>

            {isFetching && !projectMembersResponse && (
                <div className={styles.loading}>
                    <CircularLoading/>
                </div>
            )}
        </div>
    );
};

export default ProjectMemberList;
