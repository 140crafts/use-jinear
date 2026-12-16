export interface ProductHuntBundle {
    name: string;
    why: string;
    items: string[];
}

export const FEATURE_ORDER_NOTE = [
    "The sets and the launch films show the features in this order: calendar, tasks, boards, notes, files, AI assistant, self-hosting, themes, pricing.",
    "The calendar comes first because everyone understands a calendar in one second, and the Jinear calendar already shows the tasks. The task and board images then explain what these calendar items are.",
    "The AI assistant comes after notes and files because it reads and writes all of them: the image makes sense when people already saw what it works on.",
    "Self-hosting and pricing come last because they answer the last questions before a sign-up: who has my data, and what does it cost.",
    "The hero image and the tagline already name the AI assistant, so people who stop after two images still know about it."
];

const FEATURE_ORDER = ["04-calendar", "03-task", "02-boards", "05-notes", "06-files", "07-agents", "08-self-host", "09-themes", "11-pricing", "13-overview"];

const galleryOf = (lookName: string, slideIds: string[]) => slideIds.map((slideId) => `gallery/${lookName}/${slideId}.png`);

const featureGalleryOf = (lookName: string, movingSlideIds: string | string[], leftOutSlideIds: string[] = []) => FEATURE_ORDER
    .filter((slideId) => !leftOutSlideIds.includes(slideId))
    .map((slideId) => [movingSlideIds].flat().includes(slideId) ? `gallery-motion/${lookName}/${slideId}.gif` : `gallery/${lookName}/${slideId}.png`);

export const PRODUCT_HUNT_BUNDLES: ProductHuntBundle[] = [
    {
        name: "S. Studio: light, like an Apple product page (new, first choice)",
        why: "The paper look with more care: large centred titles, one gradient phrase, and the app in a window on a soft wallpaper. It looks premium and calm, and the gradient makes it easy to see on the white Product Hunt page. All gallery items are still images, because they are sharper than GIFs on Product Hunt: upload the -2540x1520 copies. Upload the film to YouTube and paste the link.",
        items: [
            "thumbnails/studio-glow.gif",
            "videos/launch-studio.mp4",
            ...galleryOf("studio", ["01-hero"]),
            ...featureGalleryOf("studio", [])
        ]
    },
    {
        name: "D. Paper: quiet, the same style as the jinear.co pages",
        why: "White, system font and grey second lines, like the marketing site. The product does all the talking. It is the least eye-catching set, but it matches the site exactly.",
        items: [
            "thumbnails/wordmark.png",
            "videos/launch-paper.mp4",
            ...galleryOf("paper", ["01c-hero-light-dark"]),
            ...featureGalleryOf("paper", "04-calendar", ["09-themes"])
        ]
    },
    {
        name: "A. Night: dark and calm, like the Linear launches",
        why: "A dark film and dark images stand out in the Product Hunt feed, which is white. The first image says the full pitch.",
        items: [
            "thumbnails/letters.gif",
            "videos/launch-night.mp4",
            ...galleryOf("night", ["01-hero"]),
            ...featureGalleryOf("night", "02-boards", ["06-files"])
        ]
    },
    {
        name: "B. Cream: warm and light, the same style as the og.png of jinear.co",
        why: "The look matches the link preview of the site, so the launch, the site and shared links look like one brand. The collage hero shows more of the product at first sight.",
        items: [
            "thumbnails/board.gif",
            "videos/launch-cream.mp4",
            ...galleryOf("cream", ["01b-hero-collage"]),
            ...featureGalleryOf("cream", "04-calendar")
        ]
    },
    {
        name: "C. Ember: loud brand orange, the style of the tutorial thumbnails",
        why: "The strongest colour on the page. It is easy to see in a long list, but the screens are small against the orange. Use it when the goal is attention more than detail.",
        items: [
            "thumbnails/check.gif",
            "videos/launch-ember.mp4",
            ...galleryOf("ember", ["01-hero"]),
            ...featureGalleryOf("ember", "", ["03-task", "06-files"])
        ]
    },
    {
        name: "E. Agents first: lead with MCP",
        why: "Use this set if the launch title is about AI agents (for example \"Jinear: a project tool your AI assistant can use\"). The video is the short agents film, and the chat GIF moves. Here the AI image comes first on purpose.",
        items: [
            "thumbnails/letter-dark.png",
            "videos/agents-night.mp4",
            "gallery-motion/night/07-agents.gif",
            ...galleryOf("night", ["01c-hero-light-dark", "04-calendar", "02-boards", "05-notes", "08-self-host", "11-pricing", "13-overview"])
        ]
    },
    {
        name: "F. Self-host first: lead with open source",
        why: "Use this set if the launch title is about self-hosting (for example \"Jinear: open-source tasks, notes and files on your own server\"). Product Hunt has many self-hosting fans in the comments. Here self-hosting comes first on purpose.",
        items: [
            "thumbnails/letter-dark.png",
            "videos/self-host-night.mp4",
            "gallery-motion/night/08-self-host.gif",
            ...galleryOf("night", ["01-hero", "11-pricing", "04-calendar", "02-boards", "07-agents", "09-themes", "13-overview"])
        ]
    }
];
