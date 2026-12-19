import type {TeamDto} from "@/model/be/jinear-core";

export const findActiveTeamWithIdOrFirstTeam = (teams?: TeamDto[], teamId?: string) =>
    teams?.find((team) => team.teamId == teamId && team.teamState == "ACTIVE") ?? teams?.[0];
