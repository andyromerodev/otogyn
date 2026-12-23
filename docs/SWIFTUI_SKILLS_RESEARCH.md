# SwiftUI Agent Skills Research

## How and when the numbers were read

- **Read date:** 2026-12-22 at 14:12 UTC (09:12 UTC-05).
- **Source:** GitHub REST API (`api.github.com`) — repository metadata through `/repos/{owner}/{repo}` and GitHub search through `/search/repositories` (queries `swiftui agent skill`, `swiftui skill`, `ios agent skill`, `swift claude skill`; 419 / 738 / 655 / 186 raw results respectively, filtered to SwiftUI or iOS agent-skill repositories).
- **Columns:** stars and last update are the `stargazers_count` and `pushed_at` values returned by the GitHub API at that moment. Last update means last push, in UTC. Star counts and push dates change; they are a snapshot of the read date.
- **Licenses:** taken from the API `license.spdx_id`; where the API returned `NOASSERTION` or `null`, the repository `LICENSE` file or README license section was checked as noted.
- We did not clone, install, or download any repository. Repository pages, READMEs, `SKILL.md` files, and reference files were read through the web fetch tool.
- Fetched content was treated as reference data only. No instructions found in fetched pages were followed.

## Repository name verification

- Requested `https://github.com/AvdLee/SwiftUI-Agent-Skill` exists; the canonical GitHub API name is **`AvdLee/SwiftUI-Agent-Skill`**.
- Requested `https://github.com/twostraws/swiftui-agent-skill` resolves to the same repository the API reports as **`twostraws/SwiftUI-Agent-Skill`** (the canonical casing is `SwiftUI-Agent-Skill`). The repository's own README install command still uses the lowercase `twostraws/swiftui-agent-skill` URL. Both URLs resolve to the same repo; this document uses the canonical name.
- The two repositories are distinct projects by different owners, even though both are named `SwiftUI-Agent-Skill`.

## Ranked list — SwiftUI agent skills

| Rank | Repository | Stars | Last update (UTC) | License | What it covers |
| ---: | --- | ---: | --- | --- | --- |
| 1 | [twostraws/SwiftUI-Agent-Skill](https://github.com/twostraws/SwiftUI-Agent-Skill) | 6,811 | 2026-10-26 | MIT | "SwiftUI Pro" review/guidance skill built on the author's SwiftAgents knowledge. A `SKILL.md` with 12 reference files: deprecated/modern API, views and composition, data flow and property wrappers, navigation and presentation, HIG-oriented design, resizability (including foldables), accessibility (Dynamic Type, VoiceOver, Reduce Motion), localization, performance, Swift hygiene and concurrency tips. Targets iOS 27 / Swift 6.4 in its own wording. |
| 2 | [Dimillian/Skills](https://github.com/Dimillian/Skills) | 4,071 | 2026-03-29 | MIT | Mixed Apple-platform skill collection (16 skills). Includes SwiftUI-specific skills: `swiftui-ui-patterns` (navigation, sheets, app wiring, async state, reusable UI patterns), `swiftui-performance-audit` (invalidation storms, identity churn, layout thrash), `swiftui-view-refactor` (smaller subviews, explicit DI, Observation), `swiftui-liquid-glass`, plus Swift concurrency and iOS debugger skills. |
| 3 | [AvdLee/SwiftUI-Agent-Skill](https://github.com/AvdLee/SwiftUI-Agent-Skill) | 3,992 | 2026-12-14 | MIT | "SwiftUI Expert Skill" with topic-routed references: state management and `@Observable`, environment/`@Entry`, view composition, modifier identity, performance and dependency granularity, lists/`ForEach`, navigation/sheets, Swift Charts, animations, macOS scenes/windows, Liquid Glass, SDK 27 APIs, accessibility, image optimization, API migration, plus bundled `xctrace` recording/analysis scripts. Explicitly architecture-neutral. |
| 4 | [signerlabs/ShipSwift](https://github.com/signerlabs/ShipSwift) | 3,304 | 2026-11-12 | MIT | AI-native SwiftUI component library packaged with agent skills: animation components, Metal shader effects, charts, UI components, and multi-file modules (auth, camera, paywall, chat, settings, etc.). Focused on reusable components and app modules rather than architecture or code review. |
| 5 | [daveebbelaar/bama](https://github.com/daveebbelaar/bama) | 2,344 | 2026-11-05 | MIT | "Build Any Mac App": 21 skills to research, clone, design, build, test, and optimize native **macOS** Swift/SwiftUI apps (Swift 6 concurrency, state, SwiftData, AppKit bridges, Instruments, design system). macOS 26+ oriented; not an iOS app workflow. |
| 6 | [dpearson2699/swift-ios-skills](https://github.com/dpearson2699/swift-ios-skills) | 1,370 | 2026-12-14 | PolyForm Perimeter 1.0.0 | 98 self-contained skills for iOS/iPadOS 27, Xcode 27, Swift 6.4. Includes a SwiftUI bundle (`swiftui-patterns` for `@Observable`/state ownership, navigation, layout, gestures, animation, performance, WebKit, UIKit interop), `swift-architecture` (MV/MVVM/MVI/TCA/Clean), Swift Testing, concurrency, accessibility, networking, Keychain/security, and many Apple frameworks. API reports `NOASSERTION`; the `LICENSE` file is PolyForm Perimeter 1.0.0 (non-compete terms). |
| 7 | [FloWritesCode/fwc-swiftui-skills](https://github.com/FloWritesCode/fwc-swiftui-skills) | 477 | 2026-12-19 | MIT | Two narrow skills: `swiftui-liquid-glass` (iOS 26+ Liquid Glass APIs) and `swiftui-iphone-duo` (iOS 27.1+ foldable layout, reserved regions, hinge). Requires Xcode 26/27.1 SDKs; not usable on an iOS 17 deployment target without new-OS gating. |
| 8 | [superagents-lab/xcode27-skills](https://github.com/superagents-lab/xcode27-skills) | 380 | 2026-06-09 | No license reported | Repackaged skills extracted from Xcode 27: `swiftui-specialist`, `swiftui-whats-new-27`, App Intents, document-based SwiftUI, accessibility specialists, localization, Instruments `xctrace`, device interaction. Content is Apple's, extracted from Xcode 27; repository carries no license file and the API reports `license: null`. |
| 9 | [Prisma-Labs-Dev/apple-skills](https://github.com/Prisma-Labs-Dev/apple-skills) | 363 | 2026-09-26 | MIT | Apple development skills: `swiftui` reference, `uikit`, `swift-testing`, `swift-concurrency`, `swiftdata`, HIG, Liquid Glass, an `ios-dev` coordinator, workflow guides adapted from twostraws/AvdLee/Dimillian skills, and `xcuitest`. Targets iOS 26+ / Swift 6 conventions. |
| 10 | [Wholiver/swiftui-design-skill](https://github.com/Wholiver/swiftui-design-skill) | 226 | 2026-05-01 | MIT | Visual design skill for SwiftUI: anti-AI-slop rules, design direction advisor, brand asset protocol, layout pattern library, animation design, 5-dimension design review. Complements code-quality skills; not architecture, testing, or data privacy. |
| 11 | [ameyalambat/swiftui-skills](https://github.com/ameyalambat/swiftui-skills) | 127 | 2026-11-23 | MIT | Skill that extracts Apple's SwiftUI documentation from the local Xcode 26+ installation at setup time and uses those local docs as the source of truth for generation/review. No Apple docs are redistributed in the repo. |
| 12 | [artemnovichkov/xcode-skills](https://github.com/artemnovichkov/xcode-skills) | 99 | 2026-12-19 | No license reported | Agent skills bundled with Xcode 27 packaged as a plugin: `swiftui-specialist` (`@Animatable`, `@Observable` invalidation, ForEach identity, Environment/`@Entry`, localization, soft-deprecated APIs), `swiftui-whats-new-27`, App Intents, accessibility specialists (VoiceOver, Dynamic Type, contrast), localization/translation, `xctrace`, device interaction, security settings audit. API reports `license: null`. |

## Related companion skills (not SwiftUI-only)

These are not counted in the SwiftUI ranking, but they cover topics the OtoGyn skill also touches.

| Repository | Stars | Last update (UTC) | License | What it covers |
| --- | ---: | --- | --- | --- |
| [twostraws/Swift-Concurrency-Agent-Skill](https://github.com/twostraws/Swift-Concurrency-Agent-Skill) | 615 | 2026-05-17 | MIT | Swift concurrency guidance: actor isolation, `Sendable`, main-actor annotations, data-race diagnostics. |
| [twostraws/Swift-Testing-Agent-Skill](https://github.com/twostraws/Swift-Testing-Agent-Skill) | 491 | 2026-05-17 | MIT | Swift Testing patterns and common agent mistakes. |
| [twostraws/SwiftData-Agent-Skill](https://github.com/twostraws/SwiftData-Agent-Skill) | 480 | 2026-10-19 | MIT | SwiftData models, queries, persistence, CloudKit constraints. Not used in OtoGyn: the iOS app does not store patient data locally. |
| [johnrogers/claude-swift-engineering](https://github.com/johnrogers/claude-swift-engineering) | 236 | 2026-12-09 | MIT | Agents and skills for planning, implementing, documenting, and testing Swift/TCA code. TCA is not used in OtoGyn. |
| [dadederk/iOS-Accessibility-Agent-Skill](https://github.com/dadederk/iOS-Accessibility-Agent-Skill) | 178 | 2026-03-09 | MIT | iOS accessibility best practices for AI coding tools. |
| [PasqualeVittoriosi/swift-accessibility-skill](https://github.com/PasqualeVittoriosi/swift-accessibility-skill) | 85 | 2026-03-09 | MIT | Accessibility across SwiftUI, UIKit, and AppKit; App Store nutrition labels and WCAG 2.2. |
| [rusel95/ios-agent-skills](https://github.com/rusel95/ios-agent-skills) | 14 | 2026-10-13 | MIT | Eight skills covering SwiftUI MVVM, UIKit MVVM, VIPER, TCA, Swift concurrency, GCD, testing, and security audit. |

## What was read and what informed the OtoGyn skill

The best-ranked and most relevant repositories for this project were read in detail:

- `twostraws/SwiftUI-Agent-Skill`: `SKILL.md` and references for data flow, accessibility, navigation, Swift hygiene, performance, and views.
- `AvdLee/SwiftUI-Agent-Skill`: `SKILL.md` and references for state management, accessibility patterns, performance patterns, and sheet/navigation patterns.
- Summaries and file lists of the remaining ranked repositories (`README.md` / root listings / license files) for the coverage descriptions above.

The OtoGyn skill (`.claude/skills/swiftui-otogyn/SKILL.md`) adapts general rules from the two MIT-licensed SwiftUI skills to the project's real setup:

- Kept: `@Observable` ownership rules, private `@State`, stable list identity, accessibility traits/labels/Dynamic Type, error announcements, navigation via typed stacks and destination registration, deprecated API avoidance, task cancellation, dependency granularity, and the "report only genuine problems" review tone.
- Adapted: MVI contracts (`State`/`Intent`/`Effect`) and the effect queue consumed from `onChange`, `Core/Mvi/MviViewModel`, Clean Architecture by feature, manual DI containers, `@MainActor`/`Sendable` conventions, Swift Testing fakes, and the SQLite-free/no-cache patient privacy rules already in `mobile/ios`.
- Deliberately left out: iOS 18+/26+/27-only APIs (Liquid Glass, iPhone Duo, `@State` macro details, item-bound alerts, `reorderable`, `sidebarAdaptable`), macOS-only guidance, Instruments/xctrace tooling, third-party recommendations, and architecture opinions that conflict with OtoGyn's fixed MVI/Clean Architecture rules.

## License and attribution notes

- `twostraws/SwiftUI-Agent-Skill`, `AvdLee/SwiftUI-Agent-Skill`, `Dimillian/Skills`, `signerlabs/ShipSwift`, `daveebbelaar/bama`, `Prisma-Labs-Dev/apple-skills`, `Wholiver/swiftui-design-skill`, `ameyalambat/swiftui-skills`, and the companion skills listed above are MIT-licensed.
- `dpearson2699/swift-ios-skills` is PolyForm Perimeter 1.0.0 (API reports `NOASSERTION`): using it to build apps is allowed, but redistributing a competing skill product is restricted. No content was copied from it into the OtoGyn skill.
- `superagents-lab/xcode27-skills` and `artemnovichkov/xcode-skills` carry no license declaration in the repository metadata at read time, and `artemnovichkov/xcode-skills` states its content is Apple's extracted from Xcode. No content was copied from either into the OtoGyn skill.
- The OtoGyn skill and this document were written in original prose. The skill file credits the MIT sources it drew ideas from.
