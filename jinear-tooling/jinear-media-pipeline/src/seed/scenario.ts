import type {
    AppIconEnumType,
    LocaleType,
    ProjectMemberRoleType,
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

export interface ScenarioProjectMember {
    role: PersonRole;
    projectRole: ProjectMemberRoleType;
}

export interface ScenarioProject {
    name: string;
    username: string;
    tag: string;
    icon: AppIconEnumType;
    iconColor: string;
    coverFileKey?: string;
    members: ScenarioProjectMember[];
}

export interface Scenario {
    locale: LocaleType;
    defaultCompanyName: string;
    workspaceDescription: string;
    people: ScenarioPerson[];
    projects: ScenarioProject[];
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
    projects: [
        {
            name: "Product",
            username: "product",
            tag: "prd",
            icon: "SMARTPHONE",
            iconColor: "3b82f6",
            members: [
                {role: "productLead", projectRole: "ADMIN"},
                {role: "designer", projectRole: "MEMBER"},
                {role: "iosEngineer", projectRole: "MEMBER"},
                {role: "androidEngineer", projectRole: "MEMBER"},
                {role: "backendEngineer", projectRole: "MEMBER"}
            ]
        },
        {
            name: "Marketing",
            username: "marketing",
            tag: "mkt",
            icon: "MEGAPHONE",
            iconColor: "f97316",
            coverFileKey: "marketingCover",
            members: [
                {role: "marketingLead", projectRole: "ADMIN"},
                {role: "writer", projectRole: "MEMBER"},
                {role: "productLead", projectRole: "MEMBER"},
                {role: "designer", projectRole: "MEMBER"}
            ]
        },
        {
            name: "Design System",
            username: "design-system",
            tag: "dsg",
            icon: "PALETTE",
            iconColor: "a855f7",
            members: [
                {role: "designer", projectRole: "ADMIN"},
                {role: "productLead", projectRole: "MEMBER"}
            ]
        },
        {
            name: "Infrastructure",
            username: "infrastructure",
            tag: "inf",
            icon: "SERVER",
            iconColor: "16a34a",
            members: [
                {role: "backendEngineer", projectRole: "ADMIN"},
                {role: "productLead", projectRole: "MEMBER"}
            ]
        },
        {
            name: "Support",
            username: "support",
            tag: "sup",
            icon: "LIFE_BUOY",
            iconColor: "ef4444",
            members: [
                {role: "writer", projectRole: "ADMIN"},
                {role: "productLead", projectRole: "MEMBER"}
            ]
        }
    ]
};
