import type {DemoBrowser} from "../browser/demoBrowser";
import type {DemoPaths} from "../browser/demoPaths";
import type {FullSeedResult, PipelineProfile} from "../pipelineEnvironment";
import type {ClipApi} from "../record/clipApi";
import type {Performer, Point} from "../record/performer";
import type {PersonRole} from "../seed/scenario";

export type SceneDevice = "computer" | "phone";

export interface BlogClipContext {
    profile: PipelineProfile;
    seedResult: FullSeedResult;
    paths: DemoPaths;
    apiOf: (role: PersonRole) => Promise<ClipApi>;
    state: Map<string, unknown>;
}

export interface BlogSceneContext extends BlogClipContext {
    demo: DemoBrowser;
}

export interface BlogClipScene {
    login: PersonRole;
    device: SceneDevice;
    startPoint: Point;
    open: (context: BlogSceneContext) => Promise<void>;
    perform: (context: BlogSceneContext, performer: Performer) => Promise<void>;
}

export interface BlogClip {
    name: string;
    scenes: BlogClipScene[];
    prepare?: (context: BlogClipContext) => Promise<void>;
    resetState?: (context: BlogClipContext) => Promise<void>;
}
