import {existsSync} from "node:fs";
import {readFile} from "node:fs/promises";
import {join} from "node:path";
import {runCommand} from "../pipelineEnvironment";
import {recordingFolderOf} from "../record/recordScene";
import type {IntroductionChapter, IntroductionExcerpt, IntroductionVideoProps, TimelineCaption, TutorialTimeline} from "../video/tutorialTimeline";
import {bundleVideosWithRecordings, recordingFileNameOf, renderGuideVideo} from "./guideVideo";
import {introduction, type RecordingExcerpt} from "./introduction";

const readTimelineOf = async (sceneName: string): Promise<TutorialTimeline> => {
    const timelineFile = join(recordingFolderOf(sceneName), "timeline.json");
    if (!existsSync(timelineFile)) {
        throw new Error(`There is no ${timelineFile}. Record the tour and the tutorials first: yarn tour, yarn tutorials.`);
    }
    return JSON.parse(await readFile(timelineFile, "utf8"));
};

const captionWithText = (sceneName: string, timeline: TutorialTimeline, text: string): TimelineCaption => {
    const caption = timeline.captions.find((candidate) => candidate.text === text);
    if (!caption) {
        throw new Error(`The recording ${sceneName} has no caption "${text}". Correct src/tutorials/introduction.ts.`);
    }
    return caption;
};

const introductionExcerptOf = async ({sceneName, fromCaption, throughCaption}: RecordingExcerpt): Promise<IntroductionExcerpt> => {
    const timeline = await readTimelineOf(sceneName);
    return {
        recordingFileName: recordingFileNameOf(sceneName),
        timeline,
        startSeconds: fromCaption ? captionWithText(sceneName, timeline, fromCaption).startSeconds : 0,
        endSeconds: throughCaption ? captionWithText(sceneName, timeline, throughCaption).endSeconds : timeline.durationSeconds
    };
};

const introductionChapterOf = async ({title, excerpts}: {title: string; excerpts: RecordingExcerpt[]}): Promise<IntroductionChapter> => ({
    title,
    excerpts: await Promise.all(excerpts.map(introductionExcerptOf))
});

runCommand(async () => {
    const chapters = await Promise.all(introduction.chapters.map(introductionChapterOf));
    const sceneNames = new Set(introduction.chapters.flatMap((chapter) => chapter.excerpts.map((excerpt) => excerpt.sceneName)));
    const serveUrl = await bundleVideosWithRecordings([...sceneNames]);
    const inputProps: IntroductionVideoProps = {title: introduction.title, subtitle: introduction.subtitle, chapters};
    await renderGuideVideo(serveUrl, "Introduction", introduction, inputProps);
});
