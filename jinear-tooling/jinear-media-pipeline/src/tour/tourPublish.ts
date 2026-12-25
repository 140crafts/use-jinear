import {execFile} from "node:child_process";
import {statSync} from "node:fs";
import {basename, dirname, extname, join} from "node:path";
import {promisify} from "node:util";
import {filePathsOfManifest, TOUR_FOLDER, TOUR_MANIFEST_FILE_NAME, type TourManifest} from "./tourManifest";
import {TOUR_PREVIEW_FILE_NAME} from "./tourPreview";

const TOUR_BUCKET = "jinear-b0";
const TOUR_BUCKET_PATH = `${TOUR_BUCKET}/web-assets/tour`;
const PUBLIC_STORAGE_URL = "https://storage.googleapis.com";
const CACHE_CONTROL = "public, max-age=31536000, immutable";
const OTHER_DOMAIN = "https://jinear.example";
const VERSION_PATTERN = /^v[1-9]\d*$/;
const BYTES_PER_MEGABYTE = 1_000_000;
const PUBLIC_CHECK_BATCH_SIZE = 8;
const MAX_PUBLIC_REQUEST_ATTEMPTS = 4;
const PUBLIC_REQUEST_RETRY_WAIT_MILLIS = 1_000;

const CONTENT_TYPES: Record<string, string> = {
    ".webm": "video/webm",
    ".mp4": "video/mp4",
    ".webp": "image/webp",
    ".vtt": "text/vtt",
    ".html": "text/html",
    ".json": "application/json"
};

const runProgram = promisify(execFile);

const bucketFolderOf = (version: string) => `gs://${TOUR_BUCKET_PATH}/${version}`;
const publicUrlOf = (version: string, filePath: string) => `${PUBLIC_STORAGE_URL}/${TOUR_BUCKET_PATH}/${version}/${filePath}`;
const sizeOf = (filePath: string) => statSync(join(TOUR_FOLDER, filePath)).size;

const contentTypeOf = (filePath: string) => {
    const contentType = CONTENT_TYPES[extname(filePath)];
    if (!contentType) {
        throw new Error(`There is no content type for ${filePath}.`);
    }
    return contentType;
};

const runGcloudStorage = async (storageArguments: string[]) => {
    try {
        const {stdout} = await runProgram("gcloud", ["storage", ...storageArguments]);
        return stdout.trim();
    } catch (error) {
        if ((error as NodeJS.ErrnoException).code === "ENOENT") {
            throw new Error("gcloud did not start. Install the Google Cloud CLI and add it to the PATH.");
        }
        throw error;
    }
};

export const requireNewTourVersion = async (version: string) => {
    if (!VERSION_PATTERN.test(version)) {
        throw new Error(`"${version}" is not a tour version. Use v1, v2 and so on, for example: yarn tour --publish v1.`);
    }
    const publishedObjects = await runGcloudStorage(["objects", "list", `${bucketFolderOf(version)}/**`, "--limit=1", "--format=value(name)"]);
    if (publishedObjects.length > 0) {
        throw new Error(`${bucketFolderOf(version)} already has files. A published version does not change, so use the next version.`);
    }
};

const uploadFiles = async (version: string, filePaths: string[]) => {
    const groups = Map.groupBy(filePaths, (filePath) => `${dirname(filePath)} ${contentTypeOf(filePath)}`);
    for (const groupedFilePaths of groups.values()) {
        const [firstFilePath] = groupedFilePaths;
        const folder = dirname(firstFilePath);
        const destination = folder === "." ? `${bucketFolderOf(version)}/` : `${bucketFolderOf(version)}/${folder}/`;
        console.log(`  Uploading ${groupedFilePaths.map((filePath) => basename(filePath)).join(", ")} to ${destination}.`);
        await runGcloudStorage([
            "cp", ...groupedFilePaths.map((filePath) => join(TOUR_FOLDER, filePath)), destination,
            `--content-type=${contentTypeOf(firstFilePath)}`,
            `--cache-control=${CACHE_CONTROL}`,
            "--canned-acl=publicRead",
            "--if-generation-match=0"
        ]);
    }
};

const sleep = (millis: number) => new Promise((resolve) => setTimeout(resolve, millis));

const requestPublicFile = async (publicUrl: string, requestInit: RequestInit): Promise<Response | undefined> => {
    for (let attempt = 1; attempt <= MAX_PUBLIC_REQUEST_ATTEMPTS; attempt++) {
        try {
            return await fetch(publicUrl, requestInit);
        } catch {
            if (attempt < MAX_PUBLIC_REQUEST_ATTEMPTS) {
                await sleep(attempt * PUBLIC_REQUEST_RETRY_WAIT_MILLIS);
            }
        }
    }
    return undefined;
};

const noAnswerProblemOf = (publicUrl: string) => `${publicUrl} did not answer after ${MAX_PUBLIC_REQUEST_ATTEMPTS} attempts, so it is not checked.`;

const findPublicFileProblem = async (version: string, filePath: string): Promise<string | undefined> => {
    const publicUrl = publicUrlOf(version, filePath);
    const response = await requestPublicFile(publicUrl, {method: "HEAD"});
    if (!response) {
        return noAnswerProblemOf(publicUrl);
    }
    if (!response.ok) {
        return `${publicUrl} answers with ${response.status}.`;
    }
    const publicSize = Number(response.headers.get("content-length"));
    if (publicSize !== sizeOf(filePath)) {
        return `${publicUrl} has ${publicSize} bytes, but the local file has ${sizeOf(filePath)}.`;
    }
    const publicContentType = response.headers.get("content-type");
    return publicContentType === contentTypeOf(filePath) ? undefined : `${publicUrl} has the content type ${publicContentType}.`;
};

const findCorsProblem = async (version: string): Promise<string | undefined> => {
    const manifestUrl = publicUrlOf(version, TOUR_MANIFEST_FILE_NAME);
    const response = await requestPublicFile(manifestUrl, {headers: {Origin: OTHER_DOMAIN}});
    if (!response) {
        return noAnswerProblemOf(manifestUrl);
    }
    await response.body?.cancel();
    return response.headers.get("access-control-allow-origin") === "*"
        ? undefined
        : `The bucket ${TOUR_BUCKET} has no CORS rule that allows GET from any origin, so an app on another domain cannot read the manifest and the subtitles. Add the rule from the README. An upload is not necessary again.`;
};

const findProblemsOfPublishedTour = async (version: string, filePaths: string[]) => {
    const problems = [await findCorsProblem(version)];
    for (let batchStart = 0; batchStart < filePaths.length; batchStart += PUBLIC_CHECK_BATCH_SIZE) {
        const batch = filePaths.slice(batchStart, batchStart + PUBLIC_CHECK_BATCH_SIZE);
        problems.push(...await Promise.all(batch.map((filePath) => findPublicFileProblem(version, filePath))));
    }
    return problems.filter((problem) => problem !== undefined);
};

const reportRecordingSources = (manifest: TourManifest) => {
    const clips = manifest.steps.flatMap((step) => Object.entries(step.media).map(([appearanceName, {recording}]) => ({clipName: `${appearanceName} ${step.name}`, recording})));
    const clipsBySource = Map.groupBy(clips, ({recording}) => `${recording.commit.slice(0, 8)}${recording.hasUncommittedChanges ? " with uncommitted changes" : ""}`);
    console.log("Recorded from:");
    clipsBySource.forEach((clipsOfSource, source) => console.log(`  ${source}: ${clipsOfSource.map(({clipName}) => clipName).join(", ")}`));
};

export const publishTour = async (version: string, manifest: TourManifest, dryRun: boolean) => {
    // The manifest goes last: a version folder without it is an upload that did not finish.
    const filePaths = [...filePathsOfManifest(manifest), TOUR_PREVIEW_FILE_NAME, TOUR_MANIFEST_FILE_NAME];
    const totalMegabytes = filePaths.reduce((totalBytes, filePath) => totalBytes + sizeOf(filePath), 0) / BYTES_PER_MEGABYTE;
    reportRecordingSources(manifest);
    if (dryRun) {
        filePaths.forEach((filePath) => console.log(`  ${filePath} (${contentTypeOf(filePath)}, ${sizeOf(filePath)} bytes)`));
        console.log(`Dry run: ${filePaths.length} files, ${totalMegabytes.toFixed(1)} MB, would go to ${bucketFolderOf(version)}. Nothing was uploaded.`);
        return;
    }
    console.log(`Publishing ${filePaths.length} files, ${totalMegabytes.toFixed(1)} MB, to ${bucketFolderOf(version)}.`);
    await uploadFiles(version, filePaths);
    const problems = await findProblemsOfPublishedTour(version, filePaths);
    if (problems.length > 0) {
        console.error(`\nThe files are in ${bucketFolderOf(version)}, but the check of the public tour found problems:`);
        problems.forEach((problem) => console.error(`  ${problem}`));
        process.exitCode = 1;
        return;
    }
    console.log(`Published. Preview: ${publicUrlOf(version, TOUR_PREVIEW_FILE_NAME)}\nManifest: ${publicUrlOf(version, TOUR_MANIFEST_FILE_NAME)}`);
};
