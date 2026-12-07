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
