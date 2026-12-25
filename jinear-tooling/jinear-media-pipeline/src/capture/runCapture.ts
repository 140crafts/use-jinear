import {join} from "node:path";
import {openDemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import {
    loadProfile,
    parsePipelineArguments,
    readSeedResult,
    requireEnvironment,
    runCommand,
    selectByName,
    SITE_ASSETS_FOLDER
} from "../pipelineEnvironment";
import {capturePageImageVariants} from "./pageCapture";
import {productShots, SHOT_DEVICE_SETTINGS} from "./productShots";

runCommand(async () => {
    const pipelineArguments = parsePipelineArguments(process.argv.slice(2));
    const profile = loadProfile(pipelineArguments.profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    const selectedShots = selectByName(productShots, pipelineArguments.only);
    const imagesFolder = join(SITE_ASSETS_FOLDER, "images");
    const demo = await openDemoBrowser(environment.JINEAR_APP_URL, seedResult);
    const paths = demoPathsOf(seedResult);
    try {
        for (const shot of selectedShots) {
            console.log(`Capturing ${shot.name}.`);
            const {viewport, imageWidths} = SHOT_DEVICE_SETTINGS[shot.device ?? "computer"];
            await demo.page.setViewportSize(viewport);
            await shot.open(demo, paths);
            const fileNames = await capturePageImageVariants(demo.page, imagesFolder, shot.name, {widths: imageWidths});
            console.log(`  Wrote ${fileNames.join(", ")}.`);
        }
    } finally {
        await demo.close();
    }
    console.log(`The images are in ${imagesFolder}.`);
});
