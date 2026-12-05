import type {
    LocaleType,
    TeamMemberRoleType,
    WorkspaceAccountRoleType
} from "@jinear-core/types";

export type PersonRole =
    | "owner"
    | "productLead"
    | "designer"
    | "iosEngineer"
    | "androidEngineer"
    | "backendEngineer"
    | "marketingLead"
    | "writer";

export interface ScenarioPerson {
    role: PersonRole;
    workspaceRole: WorkspaceAccountRoleType;
}

export interface ScenarioTeamMember {
    role: PersonRole;
    teamRole: TeamMemberRoleType;
}

export interface ScenarioTeam {
    name: string;
    username: string;
    tag: string;
    members: ScenarioTeamMember[];
}

export interface Scenario {
    locale: LocaleType;
    defaultCompanyName: string;
    workspaceDescription: string;
    people: ScenarioPerson[];
    teams: ScenarioTeam[];
}

export const scenario: Scenario = {
    locale: "EN",
    defaultCompanyName: "Brightwave",
    workspaceDescription: "A small team that builds a habit tracking app for iOS and Android.",
    people: [
        {role: "owner", workspaceRole: "OWNER"},
        {role: "productLead", workspaceRole: "ADMIN"},
        {role: "designer", workspaceRole: "MEMBER"},
        {role: "iosEngineer", workspaceRole: "MEMBER"},
        {role: "androidEngineer", workspaceRole: "MEMBER"},
        {role: "backendEngineer", workspaceRole: "MEMBER"},
        {role: "marketingLead", workspaceRole: "MEMBER"},
        {role: "writer", workspaceRole: "MEMBER"}
    ],
    teams: [
        {
            name: "Product",
            username: "product",
            tag: "prd",
            members: [
                {role: "productLead", teamRole: "ADMIN"},
                {role: "designer", teamRole: "MEMBER"},
                {role: "iosEngineer", teamRole: "MEMBER"},
                {role: "androidEngineer", teamRole: "MEMBER"},
                {role: "backendEngineer", teamRole: "MEMBER"}
            ]
        },
        {
            name: "Marketing",
            username: "marketing",
            tag: "mkt",
            members: [
                {role: "marketingLead", teamRole: "ADMIN"},
                {role: "writer", teamRole: "MEMBER"},
                {role: "productLead", teamRole: "MEMBER"},
                {role: "designer", teamRole: "MEMBER"}
            ]
        }
    ]
};
