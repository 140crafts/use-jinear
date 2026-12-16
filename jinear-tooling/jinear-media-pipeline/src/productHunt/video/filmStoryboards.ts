import type {FilmScene} from "./filmScenes";
import type {LookName} from "./looks";

export interface FilmStoryboard {
    name: string;
    lookName: LookName;
    transitionSeconds: number;
    scenes: FilmScene[];
}

const calendarScene: FilmScene = {kind: "feature", recording: "calendar-drag", eyebrow: "Calendar", title: "Your tasks,", accent: "on a calendar.", seconds: 5.4, playbackRate: 1};
const taskScene: FilmScene = {kind: "feature", recording: "task-open", eyebrow: "Tasks", title: "Everything about a task,", accent: "in one place.", seconds: 8.5, playbackRate: 1.15};
const boardScene: FilmScene = {kind: "feature", recording: "board-drag", eyebrow: "Boards", title: "Drag it", accent: "where it belongs.", seconds: 6.5, playbackRate: 1.1};
const notesScene: FilmScene = {kind: "feature", recording: "note-edit", eyebrow: "Notes", title: "Notes that link", accent: "to the work.", seconds: 9, playbackRate: 1.6};
const filesScene: FilmScene = {kind: "feature", recording: "files-upload", eyebrow: "Files", title: "Files, with", accent: "real access control.", seconds: 8, playbackRate: 1.5};
const searchScene: FilmScene = {kind: "feature", recording: "search", eyebrow: "Search", title: "Find anything", accent: "in a keystroke.", seconds: 6, playbackRate: 1.1, zoom: 1};
const agentScene: FilmScene = {kind: "agent", title: "Your AI assistant", accent: "works here too.", seconds: 11};
const themeScene: FilmScene = {kind: "feature", recording: "theme-preview", eyebrow: "Appearance", title: "Make it", accent: "yours.", seconds: 7, playbackRate: 1.1, zoom: 1};
const terminalScene: FilmScene = {kind: "terminal", title: "Run it on", accent: "your own server.", seconds: 7.5};
const themeStripesScene: FilmScene = {kind: "stripes", title: "Make it", accent: "yours.", seconds: 4};

const launchFilmScenes = (tagline: string): FilmScene[] => [
    {kind: "kinetic", words: ["Tasks.", "Calendar.", "Notes.", "Files."], finale: "All yours.", seconds: 3.6},
    {kind: "logo", tagline, seconds: 2.8},
    calendarScene,
    taskScene,
    boardScene,
    notesScene,
    filesScene,
    searchScene,
    agentScene,
    themeScene,
    terminalScene,
    {kind: "end", tagline: "Work you actually own.", seconds: 4.5}
];

const teaserScenes = (opening: FilmScene): FilmScene[] => [
    opening,
    {...calendarScene, seconds: 5},
    {...taskScene, seconds: 7},
    {kind: "stripes", title: "Make it", accent: "yours.", seconds: 4},
    {kind: "end", tagline: "Work you actually own.", seconds: 4}
];

export const FILM_STORYBOARDS: FilmStoryboard[] = [
    {name: "launch-night", lookName: "night", transitionSeconds: 0.5, scenes: launchFilmScenes("Open-source tasks, calendar, notes and files.")},
    {name: "launch-paper", lookName: "paper", transitionSeconds: 0.45, scenes: launchFilmScenes("Open-source tasks, calendar, notes and files.")},
    {name: "launch-ember", lookName: "ember", transitionSeconds: 0.4, scenes: launchFilmScenes("Open-source tasks, calendar, notes and files.")},
    {name: "launch-cream", lookName: "cream", transitionSeconds: 0.45, scenes: launchFilmScenes("Tasks, calendar, notes and files you can actually own.")},
    {
        name: "launch-studio",
        lookName: "studio",
        transitionSeconds: 0.5,
        scenes: launchFilmScenes("Tasks, calendar, notes and files you can actually own.").map((scene) => (scene === themeScene ? {...themeStripesScene, seconds: 5} : scene))
    },
    {
        name: "agents-night",
        lookName: "night",
        transitionSeconds: 0.5,
        scenes: [
            {kind: "kinetic", words: ["Ask", "your", "AI."], finale: "It works in Jinear.", seconds: 3.4},
            {...agentScene, seconds: 13},
            {kind: "feature", recording: "note-edit", eyebrow: "Notes", title: "Then pick it up", accent: "where it left off.", seconds: 7, playbackRate: 1.6},
            {kind: "end", tagline: "Connect Claude or ChatGPT over MCP.", seconds: 4.5}
        ]
    },
    {
        name: "self-host-night",
        lookName: "night",
        transitionSeconds: 0.5,
        scenes: [
            {kind: "kinetic", words: ["Your", "server."], finale: "Your data.", seconds: 3},
            {...terminalScene, seconds: 8},
            {kind: "feature", recording: "board-drag", eyebrow: "Five minutes later", title: "Your team", accent: "is working in it.", seconds: 6.5, playbackRate: 1.1},
            {kind: "pricing", title: "No per-user tax.", accent: "No lock-in.", seconds: 5},
            {kind: "end", tagline: "Open source under AGPL\u20113.0.", seconds: 4.5}
        ]
    },
    {
        name: "teaser-ember",
        lookName: "ember",
        transitionSeconds: 0.35,
        scenes: [
            {kind: "logo", tagline: "Open-source tasks, calendar, notes and files.", seconds: 2.6},
            {...calendarScene, seconds: 5},
            {...boardScene, seconds: 5},
            {kind: "features", title: "Everything a small team needs.", accent: "Nothing it doesn't.", seconds: 4.5},
            {kind: "end", tagline: "Work you actually own.", seconds: 4}
        ]
    },
    {
        name: "teaser-paper",
        lookName: "paper",
        transitionSeconds: 0.4,
        scenes: teaserScenes({kind: "kinetic", words: ["Tasks.", "Calendar.", "Notes.", "Files."], finale: "All yours.", seconds: 3.6})
    },
    {
        name: "teaser-studio",
        lookName: "studio",
        transitionSeconds: 0.35,
        scenes: [
            {...calendarScene, seconds: 3.8, startSeconds: 0.6, playbackRate: 1.25, skipEntrance: true},
            {...taskScene, seconds: 4.6, startSeconds: 2.8, playbackRate: 1.8},
            {...notesScene, seconds: 4, startSeconds: 0.4, playbackRate: 1.5, zoom: 1.15},
            {...agentScene, seconds: 6.2, speed: 1.9},
            {...terminalScene, seconds: 4.2, speed: 1.6},
            themeStripesScene,
            {kind: "end", tagline: "Work you actually own.", seconds: 3.2}
        ]
    }
];
