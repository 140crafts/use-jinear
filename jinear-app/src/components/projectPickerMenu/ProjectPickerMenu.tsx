import CircularLoading from "@/components/circularLoading/CircularLoading";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuMessage from "@/components/dropdownMenu/DropdownMenuMessage";
import DropdownMenuPanel, {type DropdownMenuAnchor} from "@/components/dropdownMenu/DropdownMenuPanel";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import useTranslation from "@/locales/useTranslation";
import type {ProjectDto} from "@/model/be/jinear-core";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {useRetrieveMembershipsQuery} from "@/store/api/projectMemberApi";
import {sortProjectsInOrderOfMemberships} from "@/util/projectMembershipOrder";
import React from "react";
import {LuCheck} from "react-icons/lu";

interface ProjectPickerMenuProps {
    workspaceId: string;
    currentProjectId?: string;
    anchor: DropdownMenuAnchor;
    onPick: (project: ProjectDto) => void;
    onClose: () => void;
}

const ProjectPickerMenu: React.FC<ProjectPickerMenuProps> = ({workspaceId, currentProjectId, anchor, onPick, onClose}) => {
    const {t} = useTranslation();
    const {currentData: projectsResponse, isFetching} = useRetrieveWorkspaceProjectsQuery(workspaceId);
    const {currentData: membershipsResponse} = useRetrieveMembershipsQuery({workspaceId});
    const activeProjects = projectsResponse?.data.filter((project) => project.projectState == "ACTIVE") ?? [];
    const activeProjectsInOrderOfAccount = sortProjectsInOrderOfMemberships(activeProjects, membershipsResponse?.data ?? []);

    return (
        <DropdownMenuPanel label={t("projectPickerMenuLabel")} anchor={anchor} onClose={onClose}>
            {isFetching && !projectsResponse && <DropdownMenuMessage><CircularLoading size={14}/></DropdownMenuMessage>}
            {activeProjectsInOrderOfAccount.map((project) => {
                const isCurrent = project.projectId == currentProjectId;
                return (
                    <DropdownMenuItem
                        key={project.projectId}
                        icon={<ProjectIcon project={project}/>}
                        label={project.name}
                        title={project.name}
                        isCurrent={isCurrent}
                        endIcon={isCurrent && <LuCheck/>}
                        onSelect={() => onPick(project)}
                    />
                );
            })}
        </DropdownMenuPanel>
    );
};

export default ProjectPickerMenu;
