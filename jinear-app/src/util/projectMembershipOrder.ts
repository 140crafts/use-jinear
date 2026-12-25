import type {CurrentAccountProjectMembershipDto, ProjectDto} from "@/model/be/jinear-core";

const NOT_FOUND = -1;

// jinear-core puts the project at the same place (ProjectMemberService). Change both together.
export const placeMembershipWithChangedStar = (
    memberships: CurrentAccountProjectMembershipDto[],
    projectId: string,
    isStarred: boolean
): CurrentAccountProjectMembershipDto[] => {
    const membership = memberships.find((candidate) => candidate.projectId == projectId);
    if (!membership || membership.isStarred == isStarred) {
        return memberships;
    }
    const otherMemberships = memberships.filter((candidate) => candidate.projectId != projectId);
    return [
        ...otherMemberships.filter((candidate) => candidate.isStarred),
        {...membership, isStarred},
        ...otherMemberships.filter((candidate) => !candidate.isStarred)
    ];
};

const placeInList = (projectId: string, orderedProjectIds: string[]) => {
    const index = orderedProjectIds.indexOf(projectId);
    return index == NOT_FOUND ? orderedProjectIds.length : index;
};

export const sortMembershipsByProjectIds = (memberships: CurrentAccountProjectMembershipDto[], orderedProjectIds: string[]) =>
    [...memberships].sort((left, right) => placeInList(left.projectId, orderedProjectIds) - placeInList(right.projectId, orderedProjectIds));

export const sortProjectsInOrderOfMemberships = (projects: ProjectDto[], memberships: CurrentAccountProjectMembershipDto[]) => {
    const orderedProjectIds = memberships.map((membership) => membership.projectId);
    return [...projects].sort((left, right) => placeInList(left.projectId, orderedProjectIds) - placeInList(right.projectId, orderedProjectIds));
};

export const retrieveProjectIdsAfterMoveInGroup = (
    memberships: CurrentAccountProjectMembershipDto[],
    projectIdsOfGroup: string[],
    fromIndex: number,
    toIndex: number
): string[] => {
    const movedProjectIdsOfGroup = [...projectIdsOfGroup];
    const [movedProjectId] = movedProjectIdsOfGroup.splice(fromIndex, 1);
    movedProjectIdsOfGroup.splice(toIndex, 0, movedProjectId);
    return memberships.map(({projectId}) => {
        const indexInGroup = projectIdsOfGroup.indexOf(projectId);
        return indexInGroup == NOT_FOUND ? projectId : movedProjectIdsOfGroup[indexInGroup];
    });
};
