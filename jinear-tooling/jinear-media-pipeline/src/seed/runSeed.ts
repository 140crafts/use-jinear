import {mkdir, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {type FullSeedResult, loadProfile, OUT_FOLDER, requireEnvironment, runCommand, seedResultFileOf} from "../pipelineEnvironment";
import {companyOf} from "./company";
import {demoContentOf} from "./content/demoContent";
import {createDemoFiles} from "./content/demoFiles";
import {seedContent} from "./content/seedContent";
import {scenario} from "./scenario";
import {seedWorkspace} from "./seedWorkspace";

runCommand(async () => {
    const profile = loadProfile(process.argv[2]);
    const environment = requireEnvironment(profile, ["JINEAR_API_URL", "JINEAR_ADMIN_EMAIL", "JINEAR_ADMIN_PASSWORD"]);
    const company = companyOf(scenario, process.env.JINEAR_SEED_COMPANY || scenario.defaultCompanyName);
    const now = new Date();
    console.log(`Seeding ${company.name} (${company.handle}) on ${environment.JINEAR_API_URL} with ${profile.envFileName}.`);
    const demoFiles = await createDemoFiles(company.name, join(OUT_FOLDER, "demo-files"));
    const companyProjectImage = demoFiles.get("appIcon");
    if (!companyProjectImage) {
        throw new Error("The demo files have no app icon for the company project.");
    }
    const seededWorkspace = await seedWorkspace(environment.JINEAR_API_URL, environment.JINEAR_ADMIN_EMAIL, environment.JINEAR_ADMIN_PASSWORD, scenario, company, companyProjectImage);
    const content = await seedContent(seededWorkspace, demoContentOf(company.name), demoFiles, now);
    const fullSeedResult: FullSeedResult = {...seededWorkspace.result, seededAt: now.toISOString(), content};
    await mkdir(OUT_FOLDER, {recursive: true});
    await writeFile(seedResultFileOf(profile), JSON.stringify(fullSeedResult, null, 2));
    console.log(`Wrote the logins and ids to ${seedResultFileOf(profile)}.`);
});
