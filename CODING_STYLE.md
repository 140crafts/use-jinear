# Jinear: Coding Style

House rules for writing code in this monorepo. Each rule names a real file you can open, so
the standard stays checkable instead of aspirational.

It covers release compatibility and comments for the whole repo, the Java backend, and the
first rules for `jinear-app`. More frontend sections come later.

## Release compatibility

Applies to every change that ships in a release: database changesets, properties, compose
files, mail templates and the API between `jinear-app` and `jinear-core`.

A self-hosted instance upgrades with `docker compose pull && docker compose up -d` and
rolls back by pinning the previous image tag. Nobody rewrites the files of an install, and
most people do not read the notes. The rules below keep those two commands safe.

### An upgrade must start with no manual change

- An existing install must start on the new version with its current
  `docker-compose.yaml`, `.env` and `.config/application.properties`.
- A new property carries a default in code: `@Value("${some.property:default}")`. A new
  environment variable carries a default in the compose template.
- A feature that needs configuration stays off until it is configured. It never stops the
  server from starting.

Reference: `config/properties/MailProperties.java` gives `spring.mail.host` an empty
default and treats an unset host as "mail is not configured".

### A release must roll back to the previous release

The previous version must run correctly on the database that the new version migrated,
with no database restore. A changeset is therefore additive. In the release that stops
using something, do not:

- drop or rename a table or a column;
- delete rows that the previous version reads;
- change the format or the meaning of data that the previous version reads;
- add a constraint that the writes of the previous version break.

Remove the unused thing one release later, when the version that needed it is no longer
the rollback target. The same applies to an API field or a property that the previous
version of another service in this repo still uses.

Reference: the "Rolling back" section of `v0.1.1682` in `docs/upgrading.md`. That release
added seven tables, and the older image ignores them.

### A one-way change needs explicit approval

A change that cannot meet the two rules above is a one-way change: after it, an instance
cannot start without manual work, or cannot go back to the previous version without a
database restore.

- Do not write a one-way change on your own judgment. Stop, say what becomes irreversible
  and why an additive change cannot do the job, and wait for the explicit approval of the
  maintainer.
- Approval is for one change. It does not carry to the next one.
- An approved one-way change is the first thing in its `docs/upgrading.md` entry and in
  its release post, together with the backup step.

## Comments

Applies to all code in this repo: `jinear-core` Java, `jinear-app` TypeScript and every other
project.

Write code that reads without comments. Put the explanation of a change in the commit message
or in the pull request, not in the code.

- Do not write Javadoc, JSDoc or block comments that explain a class, a method or a field.
- Do not write a comment that tells what the code does. Give the variable, the method or the
  constant a name that tells it.
- Do not leave commented-out code. Git keeps the old version.

A short `//` comment is permitted only when it records a constraint that the code cannot show,
and that a later cleanup would break if the reader did not know it. Keep it to one line when
possible.

- Legitimate: `jinear-app/src/keyboard/keymap.ts` keeps one line that explains why the task
  shortcuts use no digits and no Q: on a Turkish Mac, Option + Q types `@`, and Option + a digit
  types a symbol.
- Not legitimate: a Javadoc block on each pattern constant. `config/HtmlSanitizerConfig.java`
  has none: names such as `TABLE_WRAPPER_CLASS` and `CODE_LANGUAGE_CLASS` tell what each
  pattern permits.

An empty `//` line between the endpoints of an RTK Query API is a separator, not a comment.
Keep it, because it makes the endpoint list easier to read. Reference:
`jinear-app/src/store/api/richTextSyncApi.ts`.

Generated files, such as `jinear-core/jinear-core.ts`, and third-party code keep the comments
that their generator or their authors wrote.

## Naming

Applies to all code in this repo: classes, methods, variables, parameters, constants, files,
endpoints and keys.

A name tells everything that the thing holds or does. A long name is correct when the meaning
needs it. A short name that hides part of the meaning is a defect, because the reader then
guesses, and a wrong guess becomes a wrong review or a wrong fix.

- Name a method after everything it returns or changes. When a method returns more than its
  name says, rename the method.
- Name a variable or a parameter after what it really holds, not after a part of it.
- Do not shorten a name to make the line shorter. Break the line instead.
- When a change makes a name partly wrong, rename it in the same change.

- Legitimate: `retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(workspaceId, projectId)` for a
  method that returns the workspace fields and the fields of one team in one list.
- Not legitimate: `retrieveProjectFields` for that method, or `projectFields` and `taskFields` for its
  result. In the first draft of the custom fields in `TaskInitializeManager`, the name
  `projectFields` made the reader think that the required workspace fields were not checked.

## Backend - Java

Applies to `jinear-core` and any future Spring Boot service in this repo.

### Layering

```
controller  ->  manager  ->  service  ->  repository
```

Every arrow points one way. There are no shortcuts and no back edges.

- A controller injects managers, and nothing else.
- A manager injects services, validators and converters. Never a repository.
- A service injects its repository and its converters. Never a manager.
- A repository is Spring Data only.

Reference: `manager/task/TaskInitializeManager.java` calls only services and validators;
`service/task/TaskRetrieveService.java` owns `TaskRepository` and nothing above it.

### Controllers

A controller maps HTTP to a manager call. One line per endpoint.

```java
@PostMapping
@ResponseStatus(HttpStatus.CREATED)
public TaskResponse initializeTask(@Valid @RequestBody TaskInitializeRequest request) {
    return taskInitializeManager.initializeTask(request);
}
```

Canonical example: `controller/task/TaskController.java`.

Rules:

- Return the typed `*Response`. `ResponseEntity` is not a preferred return value; if a
  response object can carry the answer, use the response object. Set the status code with
  `@ResponseStatus(HttpStatus.X)` on the method.
- Request bodies arrive as `@Valid @RequestBody XxxRequest`. If the receiving type is known,
  declare it. Do not accept a `Map` or a `JsonNode` and pick fields out of it.
- No try/catch. `BusinessException` and friends are mapped globally in
  `controller/advice/GeneralApiAdvice.java`. Catching in a controller bypasses the localized
  error envelope every other endpoint returns.
- No logic, no validation, no conversion, no session lookup. The current account is resolved
  inside the manager through `SessionInfoService`, which is why
  `OauthConnectionController.listMyConnections()` takes no argument.
- Class level `@RequestMapping("v1/...")`; paging params are
  `@RequestParam(required = false, defaultValue = "0") Integer page`.

### Managers

A manager is the orchestration layer: it resolves the caller, delegates checks, runs the
flow through services, and assembles the response. It is annotated `@Service`.

Canonical example: `manager/task/TaskInitializeManager.java`.

Rules:

- Manage services. Do as little yourself as possible.
- Simple mappings and one line guards are fine here. When a mapping or a check grows long,
  gets reused, or needs its own tests, it earns its own class: a converter in
  `converter/<domain>/` or a validator in `validator/<domain>/`.
- Never inject a repository. If a manager needs a query, the service layer is missing a
  method.
- Never hold an entity. Managers work in DTOs.
- A multi step write flow gets a `@Transactional` boundary, and that boundary belongs in a
  service, not in the manager.

### Services

A service owns one repository and one concern. Split by verb rather than growing one god
class: `TaskRetrieveService`, `TaskUpdateService`, `TaskListingService`,
`TaskInitializeService`, `TaskSearchService`. Sub domains get sub packages
(`service/task/board`, `service/task/comment`).

Rules:

- Services accept VOs, ids and primitives. They return DTOs.
- Entity to DTO conversion happens in the service, through an injected converter.
- Entities do not exit a service. Services in the same domain may share an entity, but this
  is rarely needed, and when it happens it goes through a single method whose name announces
  it: `retrieveEntity(...)`, `retrieveWorkspaceEntityWithId(...)`. That is the only
  entity typed method a service exposes, and only same domain services may call it.

Canonical example: `service/task/TaskRetrieveService.java` - one `retrieveEntity(String)`
next to three DTO returning `retrieve(...)` overloads.

### Converters and validators

- Converters live in `converter/<domain>/` and are pure mappers: a `@Component` for
  hand written mapping (`converter/task/TaskDtoDetailedConverter.java`) or a MapStruct
  `@Mapper(componentModel = "spring")` interface for field for field mapping
  (`converter/task/TaskInitializeVoConverter.java`). A converter holds no orchestration.
- Validators live in `validator/<domain>/`, take ids or VOs, and throw. They hold no
  orchestration either.

### Model types

| Package | Role |
|---|---|
| `model/request/` | what the wire sends in, bean validated |
| `model/vo/` | what a service accepts |
| `model/dto/` | what a service returns |
| `model/response/` | what the wire sends out, extends `BaseResponse` with `@JsonProperty("data")` |
| `model/entity/` | JPA rows, never leave their domain's services |

Request to VO conversion is a converter's job, called from the manager.

### Types

- Always write the object type. Never `var`.
- No `Map<String, Object>`, `Map<Object, Object>`, `JsonNode` or bare `Object` as a
  parameter, field or return type when the shape is known. Define a class and wrap it.

Maps are not banned. What is banned is using a map as an escape hatch for an object you did
not define. The test is simple: if every key is a string literal written in the same method,
it is a class in disguise.

- Legitimate: `system/oauth/OauthTokenHelper.java` builds `Map<String, Object>` JWT claims,
  because that is the JJWT library's own API and the keys are open ended.
- Legitimate: a `Map<ProjectWorkflowStateGroup, List<ProjectWorkflowStatusDto>>` grouping, where
  the key is data.
- Not legitimate: a method that creates a `LinkedHashMap` and puts eleven literal keys into
  it before returning it. That is a response class. `OauthDiscoveryService` used to do exactly
  that and now returns `OauthServerMetadataResponse`.

The same applies to `JsonNode` and `ObjectNode`. Raw Jackson trees belong at a parse boundary
and must not travel past it. The MCP tool layer shows the shape: `McpToolArguments` holds the
one raw tree and hands out typed values, and every tool payload is a class in
`model/mcp/view/` whose JSON Schema is generated from it, rather than a tree built by hand
next to a schema written by hand.

### Naming and imports

- Wildcard imports are for framework packages only, matching what the codebase already does:
  `org.springframework.web.bind.annotation.*` in controllers (98 of 110 use it),
  `jakarta.persistence.*` in entities, `lombok.*`, `org.mapstruct.*`. Never wildcard a
  `co.jinear.core.*` package or `java.util`: name the types you use, so a reader can see
  where a class comes from without opening the IDE.
- No fully qualified class names written inline. Import the class.
- No dead code: an unused helper or an unreferenced schema is a maintenance cost with no
  reader.

### External protocol endpoints

Some endpoints have a body shape fixed by a specification we do not control: JSON-RPC for
MCP, and RFC 6749 / 7591 / 8414 / 9728 for OAuth. These are the one carve out:

- They do not extend `BaseResponse`, because the specification defines the envelope.
- They keep the specification's `snake_case` field names through `@JsonProperty`.
- `@RestControllerAdvice` error mapping does not apply; the specification defines the error
  body, so a dedicated error response type and its own advice carry it, as
  `controller/advice/McpApiAdvice.java` does for RFC 6750 challenges.
- `ResponseEntity` is allowed here, and only here, when the status code or a response header
  is part of the contract and therefore cannot travel in the body. `controller/mcp/McpController.java`
  needs it for JSON-RPC's 202 Accepted. It still holds no logic: the manager decides, the
  controller maps.

The carve out is about the envelope, not about types. A spec mandated body is still a typed
class. `Map<String, Object>` is not more standards compliant than
`OauthTokenResponse`, it is only less checked.

### Published documents

A public endpoint whose body is copied whole into another project is a published document.
`GET /v1/mcp/manifest` is one: its body is pasted into `jinear-site/lib/mcp-tools.generated.json`.

- It does not extend `BaseResponse`, so the body can be copied without stripping an envelope.
- It is still a typed class (`model/response/mcp/McpToolManifestResponse.java`), and the
  controller returns it directly, without `ResponseEntity`.
- It is pretty printed, so the copied file stays readable in a diff. Add the type to
  `config/jackson/PublishedDocumentJsonConfiguration.java`; never turn on indentation on the
  shared `ObjectMapper`.

## Frontend - jinear-app

Applies to `jinear-app/src`. "Font size" and "Colors and themes" are for the CSS and SCSS
modules. "Hook callbacks" is for the TypeScript.

### Font size

Do not set `font-size` in a component style. The text then uses the size of its parent, and
the global type scale in `jinear-app/src/styles/app.scss` sets that size: `body` is
`0.75rem`, and `h1` to `h4`, `.title`, `.subtitle` and `.subtitle2` give the larger sizes.
A size chosen by eye in one component does not match the text next to it.

- When text must be larger or smaller, use the element or the class from the type scale
  (`<h3>`, `.subtitle2`) instead of a new value.
- Set `font-size` only when the design gives a size for that element, and you know why the
  type scale cannot give it. Without that information, leave `font-size` out.

- Legitimate: the username `<span>` in
  `jinear-app/src/components/modal/materialAccessModal/materialAccessList/MaterialAccessList.tsx`
  has no `font-size`, so it matches the rest of the modal.
- Not legitimate: the first version of `.ownerLabel` in the same component's
  `MaterialAccessList.module.css` had `font-size: 0.875rem`. It was larger than the username
  next to it and looked out of place.

### Colors and themes

The app has many themes: the Jinear themes and themes from VS Code, JetBrains and other popular
editors, in light and dark. A theme sets the color variables through
`jinear-app/src/theme/themeVariables.ts`. A color that does not come from these variables stays
the same on every theme, so it can be unreadable or out of place on some of them.

- Use the theme variables:
  - backgrounds, surfaces and lines: `--c-primary`, `--c-primary-shade-0`, `--c-primary-shade-1`;
  - text: `--c-text-color`, `--c-secondary-shade-0`, `--c-secondary-shade-1`;
  - highlight: `--c-accent`;
  - error and success states: `--c-ERROR_RED`, `--c-SUCCESS_GREEN`.
- Do not write a hex or rgb value, or a fixed brand color such as `--c-JINEAR_ORANGE` or
  `--c-BABY_POWDER`, in a component style.
- Text on a colored background uses the pair of that background: `--c-on-accent` on
  `--c-accent`. A color that a user chose, such as a topic color, gets its text color from
  `getTextColor` in `jinear-app/src/util/colorHelper.ts`. `--c-ERROR_RED` has no pair, so do not
  put text on a red background.
- Use color for a state, not for decoration. An action, also a remove action, uses the normal
  text color, and an icon can show what it does. Keep `--c-ERROR_RED` for an error message or a
  failed state.
- Before you finish, look at a new color with one light and one dark theme from the theme picker.

- Legitimate: the `.brandColor` button variant in
  `jinear-app/src/components/button/index.module.css` uses `--c-accent` with `--c-on-accent`.
  `jinear-app/src/components/taskDetail/taskActionBar/changeTopicButton/ChangeTopicButton.tsx`
  uses `getTextColor` for the text on the topic color.
- Not legitimate: the delete button in
  `jinear-app/src/components/form/topicForm/TopicForm.module.css` puts the fixed white
  `--c-BABY_POWDER` on `--c-ERROR_RED`. The first version of the "Görevin Konusunu Kaldır" button
  in the topic picker used `--c-ERROR_RED` as the text color of a normal action, and it looked
  wrong.

### Hook callbacks

Pass an arrow function to a React hook: `useEffect`, `useLayoutEffect`, `useMemo`,
`useCallback` and the other hooks that take a callback.

- Write `useEffect(() => { ... }, [dependencies])`.
- Do not use a named function expression to tell what the callback does. Give the variables and
  the functions that the callback uses names that tell it. If the reason cannot be shown in a
  name and a cleanup would break it, write a short constraint comment (see "Comments").

- Legitimate: the effect in
  `jinear-app/src/components/modal/taskOverviewModal/TaskOverviewModal.tsx` that closes the modal
  when the page changes is `useEffect(() => { ... }, [currentPathname, dispatch])`.
- Not legitimate: the first version of the same effect was
  `useEffect(function closeWhenALinkInsideNavigatesToAnotherPage() { ... }, [...])`. The name
  explained the effect, but it broke the arrow function style of the rest of the app.
