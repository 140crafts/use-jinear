import type {CurrentAccountProjectMembershipDto, ProjectDto} from "@/model/be/jinear-core";
import {retrieveOrderAfterMove} from "./orderAfterMove";

const NOT_FOUND = -1;

const sortStarredFirstThenByOrder = (memberships: CurrentAccountProjectMembershipDto[]) =>
    [...memberships].sort((left, right) => Number(right.isStarred) - Number(left.isStarred) || left.order - right.order);

export const changeStarOfMembership = (
    memberships: CurrentAccountProjectMembershipDto[],
    projectId: string,
    isStarred: boolean
): CurrentAccountProjectMembershipDto[] =>
    sortStarredFirstThenByOrder(
        memberships.map((membership) => (membership.projectId == projectId ? {...membership, isStarred} : membership))
    );

export const changeOrderOfMembership = (
    memberships: CurrentAccountProjectMembershipDto[],
    projectId: string,
    newOrder: number
): CurrentAccountProjectMembershipDto[] => {
    const movedMembership = memberships.find((membership) => membership.projectId == projectId);
    if (!movedMembership) {
        return memberships;
    }
    return sortStarredFirstThenByOrder(
        memberships.map((membership) => ({
            ...membership,
            order: retrieveOrderAfterMove(membership.order, movedMembership.order, newOrder)
        }))
    );
};

const placeInList = (projectId: string, orderedProjectIds: string[]) => {
    const index = orderedProjectIds.indexOf(projectId);
    return index == NOT_FOUND ? orderedProjectIds.length : index;
};

export const sortProjectsInOrderOfMemberships = (projects: ProjectDto[], memberships: CurrentAccountProjectMembershipDto[]) => {
    const orderedProjectIds = memberships.map((membership) => membership.projectId);
    return [...projects].sort((left, right) => placeInList(left.projectId, orderedProjectIds) - placeInList(right.projectId, orderedProjectIds));
};
