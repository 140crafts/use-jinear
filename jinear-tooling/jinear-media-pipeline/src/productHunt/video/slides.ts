import type {PointerTrack} from "../pointerTrack";
import type {RecordingPlayback} from "./RecordingFrame";

export const GALLERY_WIDTH = 1270;
export const GALLERY_HEIGHT = 760;

export interface SlideMotion {
    playback?: RecordingPlayback;
    track?: PointerTrack;
    frameCount: number;
    seconds: number;
}

export interface ScreenFocus {
    x: number;
    y: number;
    width: number;
}

export type SlideVisual =
    | {kind: "screen"; screenName: string; focus?: ScreenFocus; tilt?: boolean}
    | {kind: "agent"}
    | {kind: "terminal"}
    | {kind: "themes"}
    | {kind: "pricing"}
    | {kind: "phones"}
    | {kind: "features"}
    | {kind: "collage"}
    | {kind: "lightDark"};

export type SlideLayout = "stacked" | "split";

export interface Slide {
    id: string;
    eyebrow: string;
    title: string;
    titleAccent?: string;
    subtitle: string;
    visual: SlideVisual;
    layout: SlideLayout;
}

export const SLIDES: Slide[] = [
    {
        id: "01-hero",
        eyebrow: "Open source · Self-hosted or cloud",
        title: "Tasks, calendar, notes and files you can",
        titleAccent: "actually own.",
        subtitle: "One app for you, your team and your AI agents.",
        visual: {kind: "screen", screenName: "tasks", tilt: true},
        layout: "stacked"
    },
    {
        id: "01b-hero-collage",
        eyebrow: "Open source · Self-hosted or cloud",
        title: "Your work. Your server.",
        titleAccent: "Your AI agents.",
        subtitle: "Tasks, boards, calendar, notes and files in one open-source app.",
        visual: {kind: "collage"},
        layout: "stacked"
    },
    {
        id: "01c-hero-light-dark",
        eyebrow: "Open source · AGPL\u20113.0",
        title: "One workspace for you",
        titleAccent: "and your AI agents.",
        subtitle: "Tasks, calendar, notes and files. Hosted, or on your own server.",
        visual: {kind: "lightDark"},
        layout: "stacked"
    },
    {
        id: "02-boards",
        eyebrow: "Tasks and boards",
        title: "Plan the work.",
        titleAccent: "Drag it where it belongs.",
        subtitle: "Status boards, sprint boards, checklists, custom fields and reminders.",
        visual: {kind: "screen", screenName: "marketing", focus: {x: 305, y: 118, width: 1120}},
        layout: "stacked"
    },
    {
        id: "03-task",
        eyebrow: "Tasks",
        title: "Everything about a task,",
        titleAccent: "in one place.",
        subtitle: "Sub tasks, checklists, files, linked notes and comments.",
        visual: {kind: "screen", screenName: "task", focus: {x: 392, y: 46, width: 740}},
        layout: "split"
    },
    {
        id: "04-calendar",
        eyebrow: "Calendar",
        title: "Your tasks,",
        titleAccent: "on a calendar.",
        subtitle: "Drag a task to reschedule it. Sync with Google Calendar.",
        visual: {kind: "screen", screenName: "calendar", focus: {x: 318, y: 44, width: 1122}},
        layout: "stacked"
    },
    {
        id: "05-notes",
        eyebrow: "Notes",
        title: "Notes that link",
        titleAccent: "to the work.",
        subtitle: "Rich text, shared notebooks, version history and offline drafts.",
        visual: {kind: "screen", screenName: "notes", focus: {x: 312, y: 62, width: 900}},
        layout: "split"
    },
    {
        id: "06-files",
        eyebrow: "Files",
        title: "Files, with",
        titleAccent: "real access control.",
        subtitle: "Folders, task attachments and access for selected people.",
        visual: {kind: "screen", screenName: "files", focus: {x: 250, y: 44, width: 1190}},
        layout: "stacked"
    },
    {
        id: "07-agents",
        eyebrow: "MCP · Claude · ChatGPT",
        title: "Your AI assistant",
        titleAccent: "works here too.",
        subtitle: "It reads your tasks and notes, and writes back with the permissions you give it.",
        visual: {kind: "agent"},
        layout: "split"
    },
    {
        id: "08-self-host",
        eyebrow: "Self-hosted",
        title: "Run it on",
        titleAccent: "your own server.",
        subtitle: "One installer. Docker Compose. AGPL\u20113.0. No vendor reads your tasks.",
        visual: {kind: "terminal"},
        layout: "split"
    },
    {
        id: "09-themes",
        eyebrow: "Appearance",
        title: "Make it",
        titleAccent: "yours.",
        subtitle: "64 themes, 9 fonts and a paw, a wand or a rubber duck for a pointer.",
        visual: {kind: "themes"},
        layout: "stacked"
    },
    {
        id: "10-search",
        eyebrow: "Search",
        title: "Find anything",
        titleAccent: "in a keystroke.",
        subtitle: "Tasks, notes and files from one search box. Keyboard shortcuts everywhere.",
        visual: {kind: "screen", screenName: "search", focus: {x: 436, y: 12, width: 568}},
        layout: "split"
    },
    {
        id: "11-pricing",
        eyebrow: "Pricing",
        title: "No per-user tax.",
        titleAccent: "No lock-in.",
        subtitle: "The same app on every plan.",
        visual: {kind: "pricing"},
        layout: "stacked"
    },
    {
        id: "12-devices",
        eyebrow: "Installable web app",
        title: "On your desk",
        titleAccent: "and in your pocket.",
        subtitle: "Install it from the browser on desktop, phone and tablet.",
        visual: {kind: "phones"},
        layout: "split"
    },
    {
        id: "13-overview",
        eyebrow: "Jinear",
        title: "Everything a small team needs.",
        titleAccent: "Nothing it doesn't.",
        subtitle: "Open source under AGPL\u20113.0. Hosted or on your own server.",
        visual: {kind: "features"},
        layout: "stacked"
    }
];
