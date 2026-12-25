export interface FocusBox {
    x: number;
    y: number;
    width: number;
    height: number;
}

export interface TimelineCaption {
    startSeconds: number;
    endSeconds: number;
    text: string;
}

export interface CameraMove {
    startSeconds: number;
    focus: FocusBox | null;
    scale: number;
}

export interface TutorialTimeline {
    durationSeconds: number;
    viewportWidth: number;
    viewportHeight: number;
    captions: TimelineCaption[];
    cameraMoves: CameraMove[];
}

export interface TutorialVideoProps extends Record<string, unknown> {
    title: string;
    subtitle: string;
    recordingFileName: string;
    timeline: TutorialTimeline;
}

export interface IntroductionExcerpt {
    recordingFileName: string;
    timeline: TutorialTimeline;
    startSeconds: number;
    endSeconds: number;
}

export interface IntroductionChapter {
    title: string;
    excerpts: IntroductionExcerpt[];
}

export interface IntroductionVideoProps extends Record<string, unknown> {
    title: string;
    subtitle: string;
    chapters: IntroductionChapter[];
}

export interface GuidePosterProps extends Record<string, unknown> {
    title: string;
    subtitle: string;
}

export interface TourStepVideoProps extends Record<string, unknown> {
    recordingFileName: string;
    timeline: TutorialTimeline;
}
