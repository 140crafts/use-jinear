export interface AgentToolCall {
    toolName: string;
    summary: string;
}

export interface AgentExchange {
    message: string;
    toolCalls: AgentToolCall[];
    reply: string[];
}

export const AGENT_CONVERSATION: AgentExchange[] = [
    {
        message: "What is still open for the 2.4 release?",
        toolCalls: [
            {toolName: "get_context", summary: "The Brightwave workspace and its 3 projects"},
            {toolName: "list_task_boards", summary: "Product: Sprint 24, due December 22"},
            {toolName: "list_tasks", summary: "8 tasks on Sprint 24"},
            {toolName: "search_notes", summary: "release plan"},
            {toolName: "get_note", summary: "Brightwave 2.4 release plan"},
            {toolName: "list_tasks", summary: "Open tasks of Marketing"}
        ],
        reply: [
            "Sprint 24 ends on December 22, the day of the App Store submission. Four features are in progress or in review, and the QA pass has started. Three items need attention:",
            "PRD-11, the reminder fix, is one day overdue.",
            "MKT-4, the App Store screenshots, has not started. It is due December 21.",
            "MKT-9, the release notes, has not started. It is due December 22."
        ]
    },
    {
        message: "Write it up as a status note in the Product notebook.",
        toolCalls: [
            {toolName: "list_notebooks", summary: "4 notebooks"},
            {toolName: "create_note", summary: "2.4 release status, December 12"}
        ],
        reply: ["Done. The status is in a new note, \"2.4 release status, December 12\", in the Product notebook."]
    }
];
