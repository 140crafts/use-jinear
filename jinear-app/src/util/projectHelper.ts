import type {ProjectDto} from "@/model/be/jinear-core";

export const findActiveProjectWithIdOrFirstProject = (projects?: ProjectDto[], projectId?: string) =>
    projects?.find((project) => project.projectId == projectId && project.projectState == "ACTIVE")
    ?? projects?.find((project) => project.projectState == "ACTIVE")
    ?? projects?.[0];
