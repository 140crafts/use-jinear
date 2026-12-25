import {day} from "./demoDays";
import type {DemoContent, DemoTask} from "./demoContentTypes";

const productTasks = (company: string): DemoTask[] => [
    {
        key: "notificationCrash",
        project: "product",
        createdBy: "productLead",
        assignee: "iosEngineer",
        topic: "ios",
        board: "bugBash",
        title: "Fix crash when a habit is opened from a notification on iOS 18",
        status: "Completed",
        due: day(-6),
        description: "<p>Crashlytics shows 212 crashes in the last 7 days. All of them start from a notification tap while the app is cold.</p><p>Steps: enable a reminder, kill the app, tap the reminder.</p>",
        fields: [{field: "priority", options: ["urgent"]}, {field: "platform", options: ["ios"]}, {field: "estimate", number: 2}],
        comments: [
            {by: "iosEngineer", html: "<p>Found it. The habit store was read before the sync finished. The fix is in 2.3.2, which went out to TestFlight this morning.</p>"},
            {by: "productLead", html: "<p>Crash-free sessions are back to 99.8%. Thank you!</p>"}
        ]
    },
    {
        key: "syncMigration",
        project: "product",
        createdBy: "backendEngineer",
        assignee: "backendEngineer",
        topic: "backend",
        title: "Move habit history to the new sync endpoint",
        status: "Completed",
        due: day(-4),
        description: "<p>The old endpoint sends the full history on each sync. The new one sends only the changes since the last sync token.</p><ul><li><p>Average payload: 180 KB to 6 KB</p></li><li><p>Sync time on 3G: 4.1 s to 0.7 s</p></li></ul>",
        fields: [{field: "platform", options: ["backend"]}, {field: "estimate", number: 5}]
    },
    {
        key: "streakFreezeDesign",
        project: "product",
        createdBy: "productLead",
        assignee: "designer",
        topic: "design",
        title: "Design the streak freeze screen",
        status: "Completed",
        due: day(-3),
        attachments: ["streakFreezeMockup"],
        comments: [
            {by: "designer", html: "<p>Final version is attached. I kept the snowflake, but made it smaller so the streak count stays the hero.</p>"},
            {by: "owner", html: "<p>Love it. Ship it.</p>"}
        ]
    },
    {
        key: "widgets",
        project: "product",
        createdBy: "productLead",
        assignee: "iosEngineer",
        collaborators: ["designer"],
        topic: "ios",
        board: "sprint",
        title: "Home screen widgets for iOS",
        status: "Started",
        start: day(-3),
        due: day(4),
        description: `<p>Our most requested feature in App Store reviews. People want to check a habit without opening ${company}.</p><h3>Scope</h3><ul><li><p>Small: today's progress ring</p></li><li><p>Medium: up to 4 habits with a check button</p></li><li><p>Large: the week view</p></li><li><p>Lock screen: the current streak</p></li></ul><p>Out of scope for 2.4: Android widgets and interactive charts.</p>`,
        fields: [{field: "priority", options: ["high"]}, {field: "platform", options: ["ios"]}, {field: "estimate", number: 8}, {field: "reviewer", people: ["productLead"]}],
        checklist: {
            by: "iosEngineer",
            title: "Widget sizes",
            items: [
                {label: "Small widget", done: true},
                {label: "Medium widget", done: true},
                {label: "Large widget"},
                {label: "Lock screen widget"}
            ]
        },
        comments: [
            {by: "designer", html: "<p>The medium widget mockups are in the attachments. The check button needs a 44 pt hit area, so I dropped the habit icons on that size.</p>"},
            {by: "iosEngineer", html: "<p>Small and medium work on device. The timeline reloads at midnight and after each check, so the battery cost stays low.</p>"},
            {by: "productLead", html: "<p>Nice. Can we have a TestFlight build by Thursday so marketing can take screenshots?</p>"}
        ],
        attachments: ["widgetMockups"]
    },
    {
        key: "widgetCheckButton",
        project: "product",
        createdBy: "iosEngineer",
        assignee: "iosEngineer",
        topic: "ios",
        parent: "widgets",
        title: "Widget: check off a habit from the medium widget",
        status: "In review",
        due: day(2),
        fields: [{field: "platform", options: ["ios"]}, {field: "estimate", number: 3}]
    },
    {
        key: "widgetDarkMode",
        project: "product",
        createdBy: "iosEngineer",
        assignee: "designer",
        topic: "design",
        board: "sprint25",
        parent: "widgets",
        title: "Widget: dark mode and tinted icons",
        status: "Not Started",
        due: day(3),
        fields: [{field: "platform", options: ["ios"]}, {field: "estimate", number: 2}]
    },
    {
        key: "appleHealth",
        project: "product",
        createdBy: "productLead",
        assignee: "iosEngineer",
        topic: "ios",
        board: "sprint",
        title: "Apple Health sync for steps and sleep",
        status: "In review",
        start: day(-5),
        due: day(2),
        description: "<p>Habits like \"Walk 8,000 steps\" and \"Sleep 7 hours\" should check themselves off from Apple Health data.</p><p>We read only. We never write to Health.</p>",
        fields: [{field: "priority", options: ["high"]}, {field: "platform", options: ["ios"]}, {field: "estimate", number: 5}, {field: "reviewer", people: ["backendEngineer"]}],
        remindBeforeDue: true,
        comments: [
            {by: "iosEngineer", html: "<p>The pull request is ready. The permission screen copy needs a final look.</p>"},
            {by: "designer", html: "<p>Suggestion for the permission text: \"Let {company} check off your step and sleep habits for you. We only read this data.\"</p>".replace("{company}", company)}
        ]
    },
    {
        key: "streakFreeze",
        project: "product",
        createdBy: "productLead",
        assignee: "backendEngineer",
        collaborators: ["iosEngineer", "androidEngineer"],
        topic: "backend",
        board: "sprint",
        title: "Streak freeze: protect a streak once a week",
        status: "Started",
        start: day(-2),
        due: day(5),
        description: "<p>A streak freeze keeps a streak alive for one missed day. Each user gets one freeze per week. Pro users get two.</p><h3>Rules</h3><ol><li><p>A freeze is used automatically at midnight in the user's time zone.</p></li><li><p>Freezes do not stack. An unused freeze expires on Sunday.</p></li><li><p>The server is the source of truth, so the result is the same on all devices.</p></li></ol>",
        fields: [{field: "priority", options: ["urgent"]}, {field: "platform", options: ["backend", "ios", "android"]}, {field: "estimate", number: 5}],
        comments: [
            {by: "backendEngineer", html: "<p>The API part is done. The midnight job runs per time zone, so a user in Tokyo does not wait for the US.</p>"},
            {by: "androidEngineer", html: "<p>Android can show the freeze badge. I will pick it up after the edge-to-edge work.</p>"}
        ]
    },
    {
        key: "onboarding",
        project: "product",
        createdBy: "productLead",
        assignee: "designer",
        topic: "design",
        board: "sprint",
        title: "Onboarding redesign: 3 screens instead of 6",
        status: "Started",
        start: day(-2),
        due: day(3),
        description: "<p>48% of new users leave before they create their first habit. The interviews showed that the goal picker and the reminder screen feel like homework.</p><p>New flow: pick a goal, pick one starter habit, set a reminder time. Everything else moves to later.</p>",
        fields: [{field: "priority", options: ["high"]}, {field: "platform", options: ["ios", "android"]}, {field: "estimate", number: 5}, {field: "reviewer", people: ["owner"]}],
        checklist: {
            by: "designer",
            title: "Design steps",
            items: [
                {label: "Review the interview notes", done: true},
                {label: "Wireframes for the 3 screens", done: true},
                {label: "High fidelity mockups"},
                {label: "Prototype test with 5 people"}
            ]
        },
        attachments: ["onboardingFlow", "researchSummary"],
        comments: [
            {by: "owner", html: "<p>The goal picker with 4 big cards is much clearer. Can we test it with the people from the interviews?</p>"},
            {by: "designer", html: "<p>Yes, I booked 5 sessions for next week.</p>"}
        ]
    },
    {
        key: "android15",
        project: "product",
        createdBy: "productLead",
        assignee: "androidEngineer",
        topic: "android",
        board: "sprint",
        title: "Android 15: edge-to-edge layout",
        status: "Not Started",
        due: day(6),
        description: "<p>Apps that target Android 15 draw behind the system bars by default. The home screen and the stats screen need the new insets.</p>",
        fields: [{field: "priority", options: ["medium"]}, {field: "platform", options: ["android"]}, {field: "estimate", number: 3}]
    },
    {
        key: "dstReminders",
        project: "product",
        createdBy: "owner",
        assignee: "androidEngineer",
        topic: "android",
        board: "sprint",
        title: "Daily reminders arrive one hour late after the clock change",
        status: "Started",
        start: day(-3),
        due: day(-1),
        description: "<p>17 support emails this week. Reminders scheduled before the clock change keep the old offset.</p><p>Expected: a 08:00 reminder arrives at 08:00 local time on both sides of the change.</p>",
        fields: [{field: "priority", options: ["urgent"]}, {field: "platform", options: ["android"]}, {field: "estimate", number: 2}],
        comments: [
            {by: "androidEngineer", html: "<p>We store the reminder as a UTC timestamp. I am changing it to a local time plus a time zone, and rescheduling all alarms on the time zone change broadcast.</p>"},
            {by: "owner", html: "<p>Thanks. Please reply to the support emails once the fix is live.</p>"}
        ]
    },
    {
        key: "paywallTest",
        project: "product",
        createdBy: "productLead",
        assignee: "productLead",
        topic: "backend",
        board: "sprint",
        title: "Paywall test: annual plan first vs monthly plan first",
        status: "Not Started",
        due: day(8),
        description: "<p>Hypothesis: if we show the annual plan first, more people pick it, and the trial conversion stays the same.</p><p>Split: 50/50, new users only, 3 weeks.</p>",
        fields: [{field: "priority", options: ["medium"]}, {field: "platform", options: ["backend"]}, {field: "estimate", number: 3}]
    },
    {
        key: "releaseQa",
        project: "product",
        createdBy: "productLead",
        assignee: "productLead",
        collaborators: ["iosEngineer", "androidEngineer"],
        board: "sprint",
        title: `QA pass on the ${company} 2.4 release candidate`,
        status: "QA",
        start: day(6),
        due: day(7),
        checklist: {
            by: "productLead",
            title: "Release checklist",
            items: [
                {label: "Fresh install on the smallest supported iPhone"},
                {label: "Upgrade from 2.3 keeps all streaks"},
                {label: "Widgets after a restart"},
                {label: "Reminders across a time zone change"},
                {label: "Restore purchases"}
            ]
        }
    },
    {
        key: "designReview",
        project: "product",
        createdBy: "productLead",
        assignee: "designer",
        collaborators: ["owner", "iosEngineer"],
        topic: "design",
        title: "Design review: 2.4 widgets and onboarding",
        status: "Not Started",
        start: day(1, 14),
        due: day(1, 15),
        description: "<p>30 minutes. Bring the latest mockups. We decide on the medium widget layout.</p>"
    },
    {
        key: "ipadStats",
        project: "product",
        createdBy: "designer",
        assignee: "iosEngineer",
        topic: "ios",
        board: "bugBash",
        title: "iPad split view breaks the stats screen layout",
        status: "Not Started",
        due: day(9),
        fields: [{field: "priority", options: ["low"]}, {field: "platform", options: ["ios"]}, {field: "estimate", number: 2}]
    },
    {
        key: "voiceOver",
        project: "product",
        createdBy: "designer",
        assignee: "designer",
        topic: "design",
        board: "sprint25",
        title: "Accessibility audit: VoiceOver labels on the home screen",
        status: "Not Started",
        due: day(10),
        fields: [{field: "priority", options: ["medium"]}, {field: "platform", options: ["ios"]}]
    },
    {
        key: "rateLimit",
        project: "product",
        createdBy: "backendEngineer",
        assignee: "backendEngineer",
        topic: "backend",
        board: "sprint25",
        title: "Rate limit the public sync API",
        status: "Backlog",
        fields: [{field: "priority", options: ["medium"]}, {field: "platform", options: ["backend"]}, {field: "estimate", number: 3}]
    },
    {
        key: "csvExport",
        project: "product",
        createdBy: "owner",
        topic: "backend",
        board: "sprint25",
        title: "Export habit history as CSV",
        status: "Backlog",
        description: "<p>Asked for by 34 users. Useful for people who track habits in a spreadsheet too.</p>",
        fields: [{field: "priority", options: ["low"]}, {field: "platform", options: ["backend"]}]
    },
    {
        key: "starterHabits",
        project: "product",
        createdBy: "designer",
        topic: "design",
        title: "Habit templates: 10 starter habits with icons",
        status: "Backlog",
        fields: [{field: "priority", options: ["low"]}]
    },
    {
        key: "socialFeed",
        project: "product",
        createdBy: "owner",
        title: "Experiment: a feed of friends' streaks",
        status: "Cancelled",
        description: "<p>Cancelled after the interviews. People want accountability, but not a public feed.</p>"
    }
];

const marketingTasks = (company: string): DemoTask[] => [
    {
        key: "reviewReplies",
        project: "marketing",
        createdBy: "marketingLead",
        assignee: "writer",
        topic: "social",
        title: "Reply to last week's App Store reviews",
        status: "Completed",
        due: day(-2),
        fields: [{field: "channel", options: ["appStore"]}]
    },
    {
        key: "launchPlan",
        project: "marketing",
        createdBy: "marketingLead",
        assignee: "marketingLead",
        topic: "launch",
        board: "launch",
        title: `Launch plan for ${company} 2.4`,
        status: "Started",
        start: day(-5),
        due: day(9),
        description: "<p>Widgets are the headline. Apple Health sync and streak freeze are the supporting stories.</p><p>Launch day is the day after the App Store approval.</p>",
        checklist: {
            by: "marketingLead",
            title: "Launch assets",
            items: [
                {label: "Press kit", done: true},
                {label: "Blog post"},
                {label: "Newsletter"},
                {label: "New App Store screenshots"},
                {label: "Short video for social"}
            ]
        },
        comments: [
            {by: "owner", html: "<p>Can we time the newsletter with the App Store feature request? Apple likes widget stories.</p>"},
            {by: "marketingLead", html: "<p>Yes. I sent the feature request form yesterday, and the newsletter is planned for launch day.</p>"}
        ]
    },
    {
        key: "blogPost",
        project: "marketing",
        createdBy: "marketingLead",
        assignee: "writer",
        collaborators: ["productLead"],
        topic: "content",
        board: "launch",
        title: "Write the 2.4 launch blog post",
        status: "Started",
        start: day(-1),
        due: day(5),
        fields: [{field: "channel", options: ["blog"]}],
        comments: [
            {by: "writer", html: "<p>The first draft is in the notebook. Working title: \"Your habits, one glance away\".</p>"},
            {by: "productLead", html: "<p>Good draft! Please say that Apple Health sync is read only. People ask about it.</p>"}
        ]
    },
    {
        key: "appStoreScreens",
        project: "marketing",
        createdBy: "marketingLead",
        assignee: "designer",
        topic: "launch",
        board: "launch",
        title: "New App Store screenshots with widgets",
        status: "Not Started",
        start: day(4),
        due: day(6),
        fields: [{field: "channel", options: ["appStore"]}],
        attachments: ["appStoreDraft"]
    },
    {
        key: "pressKit",
        project: "marketing",
        createdBy: "marketingLead",
        assignee: "designer",
        topic: "launch",
        board: "launch",
        title: "Press kit: logo, screenshots and founder quotes",
        status: "Completed",
        due: day(-1),
        attachments: ["brandGuidelines"]
    },
    {
        key: "newsletter",
        project: "marketing",
        createdBy: "marketingLead",
        assignee: "writer",
        topic: "content",
        board: "launch",
        title: "Newsletter: Small habits, big year",
        status: "Not Started",
        due: day(8),
        fields: [{field: "channel", options: ["email"]}],
        remindBeforeDue: true
    },
    {
        key: "widgetVideo",
        project: "marketing",
        createdBy: "marketingLead",
        assignee: "marketingLead",
        collaborators: ["designer"],
        topic: "social",
        board: "launch",
        title: "Short video: set up a widget in 20 seconds",
        status: "Not Started",
        start: day(5),
        due: day(7),
        fields: [{field: "channel", options: ["social"]}]
    },
    {
        key: "creatorOutreach",
        project: "marketing",
        createdBy: "marketingLead",
        assignee: "marketingLead",
        topic: "social",
        title: "Outreach to 5 wellness creators",
        status: "Started",
        due: day(4),
        fields: [{field: "channel", options: ["social"]}],
        checklist: {
            by: "marketingLead",
            title: "Creators",
            items: [
                {label: "Morning routine coach (40k followers)", done: true},
                {label: "Running club podcast", done: true},
                {label: "Study with me channel"},
                {label: "Sleep science newsletter"},
                {label: "Yoga teacher with a habit series"}
            ]
        }
    },
    {
        key: "releaseNotes",
        project: "marketing",
        createdBy: "productLead",
        assignee: "writer",
        topic: "content",
        title: "Release notes for the App Store and Google Play",
        status: "Not Started",
        due: day(7),
        fields: [{field: "channel", options: ["appStore"]}]
    },
    {
        key: "pricingCopy",
        project: "marketing",
        createdBy: "writer",
        assignee: "writer",
        topic: "content",
        title: "Update the pricing page copy for the annual plan",
        status: "Backlog",
        fields: [{field: "channel", options: ["blog"]}]
    },
    {
        key: "challenge",
        project: "marketing",
        createdBy: "marketingLead",
        topic: "social",
        title: "Idea: 30 day habit challenge campaign",
        status: "Backlog",
        fields: [{field: "channel", options: ["social", "email"]}]
    }
];

const companyTasks = (company: string): DemoTask[] => [
    {
        key: "hostingInvoice",
        project: "company",
        createdBy: "owner",
        assignee: "owner",
        title: "Pay the cloud hosting invoice",
        status: "Completed",
        due: day(-1)
    },
    {
        key: "hiring",
        project: "company",
        createdBy: "owner",
        assignee: "productLead",
        collaborators: ["androidEngineer"],
        title: "Hire a senior Android engineer",
        status: "Started",
        start: day(-10),
        due: day(15),
        description: "<p>The job post is live. 3 people are in the final round.</p>",
        comments: [
            {by: "androidEngineer", html: "<p>I can do the technical interviews on Tuesday and Thursday.</p>"}
        ]
    },
    {
        key: "developerAccount",
        project: "company",
        createdBy: "owner",
        assignee: "owner",
        title: "Renew the Apple Developer Program membership",
        status: "Not Started",
        due: day(2),
        remindBeforeDue: true
    },
    {
        key: "allHands",
        project: "company",
        createdBy: "owner",
        assignee: "owner",
        collaborators: ["productLead", "marketingLead"],
        title: "Monthly all-hands",
        status: "Not Started",
        start: day(3, 16),
        due: day(3, 17),
        description: "<p>Agenda: 2.4 launch, hiring, the numbers of the month, questions.</p>"
    },
    {
        key: "goals",
        project: "company",
        createdBy: "owner",
        assignee: "owner",
        title: "Set the goals for next quarter",
        status: "Not Started",
        due: day(6)
    },
    {
        key: "offsite",
        project: "company",
        createdBy: "owner",
        assignee: "marketingLead",
        title: `Plan the ${company} team offsite`,
        status: "Started",
        due: day(12),
        checklist: {
            by: "marketingLead",
            title: "Offsite",
            items: [
                {label: "Pick the dates", done: true},
                {label: "Book a place for 8 people"},
                {label: "Agenda: 1 day work, 1 day fun"},
                {label: "Travel budget"}
            ]
        }
    },
    {
        key: "handbook",
        project: "company",
        createdBy: "productLead",
        title: "Update the handbook: remote work policy",
        status: "Backlog"
    }
];

const releasePlanNote = (company: string) => `
<p>${company} 2.4 is the widgets release. Target: App Store submission at the end of the sprint.</p>
<h2>What is in it</h2>
<table>
<tr><th><p>Feature</p></th><th><p>Owner</p></th><th><p>Task</p></th><th><p>State</p></th></tr>
<tr><td><p>Home screen widgets</p></td><td><p>iOS</p></td><td><p>{{task:widgets}}</p></td><td><p>In progress</p></td></tr>
<tr><td><p>Apple Health sync</p></td><td><p>iOS</p></td><td><p>{{task:appleHealth}}</p></td><td><p>In review</p></td></tr>
<tr><td><p>Streak freeze</p></td><td><p>Backend</p></td><td><p>{{task:streakFreeze}}</p></td><td><p>In progress</p></td></tr>
<tr><td><p>New onboarding</p></td><td><p>Design</p></td><td><p>{{task:onboarding}}</p></td><td><p>In progress</p></td></tr>
<tr><td><p>Reminder fix</p></td><td><p>Android</p></td><td><p>{{task:dstReminders}}</p></td><td><p>Overdue</p></td></tr>
</table>
<h2>Not in this release</h2>
<ul><li><p>Android widgets: next release, after edge-to-edge ({{task:android15}}).</p></li><li><p>A feed of friends' streaks: cancelled after the interviews.</p></li></ul>
<h2>Before we submit</h2>
<ul data-type="taskList">
<li data-type="taskItem" data-checked="true"><div><p>Feature freeze</p></div></li>
<li data-type="taskItem" data-checked="false"><div><p>QA pass on the release candidate ({{task:releaseQa}})</p></div></li>
<li data-type="taskItem" data-checked="false"><div><p>Release notes ({{task:releaseNotes}})</p></div></li>
<li data-type="taskItem" data-checked="false"><div><p>New App Store screenshots ({{task:appStoreScreens}})</p></div></li>
</ul>`;

const weeklySyncNote = () => `
<p>Attendees: product and marketing.</p>
<h2>Updates</h2>
<ul>
<li><p>Widgets: small and medium work on device. Large is next ({{task:widgets}}).</p></li>
<li><p>Apple Health sync is in review. The permission text needs one more pass ({{task:appleHealth}}).</p></li>
<li><p>The reminder bug is the top support topic this week ({{task:dstReminders}}).</p></li>
</ul>
<h2>Decisions</h2>
<ol>
<li><p>Streak freeze is free once a week, twice a week for Pro.</p></li>
<li><p>We do not ship Android widgets in 2.4.</p></li>
</ol>
<h2>Action items</h2>
<ul data-type="taskList">
<li data-type="taskItem" data-checked="true"><div><p>Book the design review for tomorrow</p></div></li>
<li data-type="taskItem" data-checked="false"><div><p>TestFlight build for marketing screenshots</p></div></li>
<li data-type="taskItem" data-checked="false"><div><p>Reply to the reminder support emails after the fix</p></div></li>
</ul>`;

const interviewNote = () => `
<p>5 interviews with people who left during onboarding. 30 minutes each, on video.</p>
<h2>What we heard</h2>
<blockquote><p>"I wanted to track one thing. The app asked me about six goals."</p></blockquote>
<ul>
<li><p>4 of 5 people did not understand the goal picker.</p></li>
<li><p>3 of 5 people skipped the reminder screen, then forgot the app.</p></li>
<li><p>All of them liked the streak count. It is the reason they tried the app.</p></li>
</ul>
<h2>What we change</h2>
<p>The onboarding goes from 6 screens to 3 ({{task:onboarding}}). The reminder time is asked with a default, so one tap is enough.</p>`;

const blogDraftNote = (company: string) => `
<p><strong>Draft.</strong> For the 2.4 launch ({{task:blogPost}}).</p>
<h2>Your habits, one glance away</h2>
<p>Most habits are small. Drink a glass of water. Read 10 pages. Walk after lunch. Opening an app for each of them is a lot to ask, so with ${company} 2.4 you do not have to.</p>
<h3>Widgets for your home screen</h3>
<p>Check off a habit right from your home screen. The medium widget shows up to four habits, and the lock screen widget keeps your streak in sight.</p>
<h3>Apple Health does the counting</h3>
<p>Step and sleep habits now check themselves off. ${company} only reads your Health data, and it never leaves your phone.</p>
<h3>A streak freeze for busy days</h3>
<p>Missed a day? Your streak is safe. Each week you get one streak freeze, and Pro members get two.</p>`;

const launchMessagingNote = (company: string) => `
<h2>One line</h2>
<p>${company} 2.4 puts your habits on your home screen.</p>
<h2>Three points</h2>
<ol>
<li><p>Check off habits without opening the app.</p></li>
<li><p>Steps and sleep count themselves with Apple Health.</p></li>
<li><p>A streak freeze keeps one busy day from breaking a long streak.</p></li>
</ol>
<h2>Channels</h2>
<table>
<tr><th><p>Channel</p></th><th><p>Asset</p></th><th><p>Task</p></th></tr>
<tr><td><p>Blog</p></td><td><p>Launch post</p></td><td><p>{{task:blogPost}}</p></td></tr>
<tr><td><p>Email</p></td><td><p>Newsletter</p></td><td><p>{{task:newsletter}}</p></td></tr>
<tr><td><p>Social</p></td><td><p>20 second widget video</p></td><td><p>{{task:widgetVideo}}</p></td></tr>
<tr><td><p>App Store</p></td><td><p>New screenshots</p></td><td><p>{{task:appStoreScreens}}</p></td></tr>
</table>`;

const onboardingGuideNote = (company: string) => `
<p>Welcome to ${company}! This page lists what you need in your first week.</p>
<h2>Day 1</h2>
<ul data-type="taskList">
<li data-type="taskItem" data-checked="false"><div><p>Get access to the repositories and TestFlight</p></div></li>
<li data-type="taskItem" data-checked="false"><div><p>Read the 2.4 release plan</p></div></li>
<li data-type="taskItem" data-checked="false"><div><p>Set up the app on your phone and start one habit</p></div></li>
</ul>
<h2>How we work</h2>
<ul>
<li><p>Every piece of work is a task. If it is not a task, it is not planned.</p></li>
<li><p>We plan in two week sprints on the sprint board.</p></li>
<li><p>Decisions go into a note, so people who were not in the meeting can read them.</p></li>
</ul>`;

const designPrinciplesNote = () => `
<ol>
<li><p><strong>The streak is the hero.</strong> Every screen shows progress before it shows settings.</p></li>
<li><p><strong>One tap to check.</strong> Checking off a habit never needs more than one tap.</p></li>
<li><p><strong>Kind, not loud.</strong> We remind, we do not nag. No red badges for missed days.</p></li>
<li><p><strong>Calm colors.</strong> Bright colors are for success only.</p></li>
</ol>`;

const quarterGoalsNote = () => `
<p>Draft for the all-hands ({{task:goals}}).</p>
<table>
<tr><th><p>Goal</p></th><th><p>Now</p></th><th><p>Target</p></th></tr>
<tr><td><p>Day 7 retention</p></td><td><p>31%</p></td><td><p>38%</p></td></tr>
<tr><td><p>Trial to paid</p></td><td><p>9.2%</p></td><td><p>11%</p></td></tr>
<tr><td><p>App Store rating</p></td><td><p>4.6</p></td><td><p>4.7</p></td></tr>
</table>
<p>The onboarding redesign and the widgets are the two biggest bets for retention.</p>`;

export const demoContentOf = (company: string): DemoContent => ({
    workflowStatuses: [
        {project: "product", name: "In review", group: "STARTED"},
        {project: "product", name: "QA", group: "STARTED"}
    ],
    topics: [
        {key: "ios", project: "product", createdBy: "productLead", name: "iOS app", tag: "ios", color: "2863d9"},
        {key: "android", project: "product", createdBy: "productLead", name: "Android app", tag: "android", color: "3a9a4f"},
        {key: "backend", project: "product", createdBy: "productLead", name: "Backend", tag: "backend", color: "8a4fc4"},
        {key: "design", project: "product", createdBy: "productLead", name: "Design", tag: "design", color: "e08a2c"},
        {key: "launch", project: "marketing", createdBy: "marketingLead", name: "Launch", tag: "launch", color: "d9453b"},
        {key: "content", project: "marketing", createdBy: "marketingLead", name: "Content", tag: "content", color: "2863d9"},
        {key: "social", project: "marketing", createdBy: "marketingLead", name: "Social", tag: "social", color: "3a9a4f"}
    ],
    boards: [
        {key: "sprint", project: "product", createdBy: "productLead", title: "Sprint 24", due: day(7), color: "2863d9"},
        {key: "launch", project: "marketing", createdBy: "marketingLead", title: "2.4 launch", due: day(9), color: "e08a2c"},
        {key: "bugBash", project: "product", createdBy: "iosEngineer", title: "Bug bash", due: day(4), color: "d9453b"},
        {key: "sprint25", project: "product", createdBy: "productLead", title: "Sprint 25", due: day(17), color: "30a46c"}
    ],
    customFields: [
        {
            key: "priority",
            createdBy: "owner",
            name: "Priority",
            description: "How soon this needs to be done.",
            fieldType: "SELECT",
            showOnCard: true,
            options: [
                {key: "urgent", label: "Urgent", color: "d9453b"},
                {key: "high", label: "High", color: "e08a2c"},
                {key: "medium", label: "Medium", color: "2863d9"},
                {key: "low", label: "Low", color: "8a8f93"}
            ]
        },
        {
            key: "estimate",
            createdBy: "owner",
            name: "Estimate",
            description: "Story points.",
            fieldType: "NUMBER",
            showOnCard: true
        },
        {
            key: "platform",
            project: "product",
            createdBy: "productLead",
            name: "Platform",
            description: "Where the change ships.",
            fieldType: "SELECT",
            allowMultipleValues: true,
            showOnCard: true,
            options: [
                {key: "ios", label: "iOS", color: "2863d9"},
                {key: "android", label: "Android", color: "3a9a4f"},
                {key: "backend", label: "Backend", color: "8a4fc4"}
            ]
        },
        {
            key: "reviewer",
            project: "product",
            createdBy: "productLead",
            name: "Reviewer",
            description: "Who reviews the work before it is done.",
            fieldType: "MEMBER"
        },
        {
            key: "channel",
            project: "marketing",
            createdBy: "marketingLead",
            name: "Channel",
            description: "Where this goes out.",
            fieldType: "SELECT",
            allowMultipleValues: true,
            showOnCard: true,
            options: [
                {key: "blog", label: "Blog", color: "2863d9"},
                {key: "email", label: "Email", color: "e08a2c"},
                {key: "social", label: "Social", color: "3a9a4f"},
                {key: "appStore", label: "App Store", color: "8a4fc4"}
            ]
        }
    ],
    tasks: [...companyTasks(company), ...productTasks(company), ...marketingTasks(company)],
    notebooks: [
        {key: "product", createdBy: "productLead", title: "Product", description: "Plans, specs and meeting notes.", visibility: "PUBLIC_WITHIN_WORKSPACE"},
        {key: "marketing", createdBy: "marketingLead", title: "Marketing", description: "Launches, drafts and messaging.", visibility: "PUBLIC_WITHIN_WORKSPACE"},
        {key: "handbook", createdBy: "owner", title: "Handbook", description: "How we work.", visibility: "PUBLIC_WITHIN_WORKSPACE"}
    ],
    noteTags: [
        {key: "plan", notebook: "product", name: "Plan", color: "2863d9"},
        {key: "meeting", notebook: "product", name: "Meeting", color: "e08a2c"},
        {key: "research", notebook: "product", name: "Research", color: "3a9a4f"},
        {key: "draft", notebook: "marketing", name: "Draft", color: "8a8f93"}
    ],
    notes: [
        {key: "releasePlan", notebook: "product", createdBy: "productLead", title: `${company} 2.4 release plan`, html: releasePlanNote(company), tags: ["plan"]},
        {key: "weeklySync", notebook: "product", createdBy: "productLead", title: "Weekly product sync", html: weeklySyncNote(), tags: ["meeting"]},
        {key: "interviews", notebook: "product", createdBy: "designer", title: "User interviews: onboarding drop-off", html: interviewNote(), tags: ["research"]},
        {key: "designPrinciples", notebook: "product", createdBy: "designer", title: "Design principles", html: designPrinciplesNote()},
        {key: "blogDraft", notebook: "marketing", createdBy: "writer", title: "Blog draft: Your habits, one glance away", html: blogDraftNote(company), tags: ["draft"]},
        {key: "launchMessaging", notebook: "marketing", createdBy: "marketingLead", title: "2.4 launch messaging", html: launchMessagingNote(company)},
        {key: "onboardingGuide", notebook: "handbook", createdBy: "owner", title: "Your first week", html: onboardingGuideNote(company)},
        {key: "quarterGoals", notebook: "handbook", createdBy: "owner", title: "Goals for next quarter", html: quarterGoalsNote()}
    ],
    folders: [
        {key: "brand", createdBy: "marketingLead", name: "Brand", color: "e08a2c"},
        {key: "research", createdBy: "designer", name: "Research", color: "3a9a4f"},
        {key: "releases", createdBy: "productLead", name: "Releases", color: "2863d9"},
        {key: "finance", createdBy: "owner", name: "Finance", color: "8a4fc4"},
        {key: "meetings", createdBy: "productLead", name: "Meetings", color: "8a8f93"}
    ],
    workspaceFiles: [
        {file: "brandGuidelines", folder: "brand", createdBy: "marketingLead"},
        {file: "logo", folder: "brand", createdBy: "designer"},
        {file: "researchSummary", folder: "research", createdBy: "designer"},
        {file: "retentionCohorts", createdBy: "productLead"},
        {file: "releaseChecklist", createdBy: "productLead"},
        {file: "widgetMockups", folder: "releases", createdBy: "designer"},
        {file: "metricsReport", createdBy: "owner"}
    ]
});
