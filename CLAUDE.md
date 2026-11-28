# CLAUDE.md

Context for Claude Code sessions on this repo. Read `README.md` (overview, stack, structure) and `CONTRIBUTING.md` (workflow) first.

## Key docs

- `docs/UMRefill Product Requirements Document.md`: requirements (FR/NFR IDs used everywhere)
- `docs/design/DESIGN_BRIEF.md`: personas, hard rules, screens. Check every UI change against its hard rules.
- `docs/AI_USAGE_LOG.md`: **add a row the same day for any AI-assisted work** (course requirement)
- `docs/evidence/`: surveys, interviews, photos, test results

## Who is working on what

Source of truth is GitHub Issues. Refresh before relying on this table:
`gh issue list --state all --json number,title,state,assignees`

Issues are labelled `phase 1` or `phase 2`. Snapshot as of 2026-11-28:

| Issue | Phase | Member | GitHub | Task | Type | State |
|---|---|---|---|---|---|---|
| #2 | 1 | Member 1 & 2 | `wong-yanwen` (Member 2 not yet assigned) | Survey refill points in FSKTM + one other faculty, entry points, shortest paths, x/y % positions, evidence to `docs/evidence/` | survey | open (FSKTM survey + evidence pending) |
| #3 | 1 | Member 1 & 2 | `wong-yanwen` | Floor maps in app by faculty → level → entrance/stair, with a **computed (non-static) path** to nearest working point. Depends on #2 | code: `ui/floorguide/` | open (FBL merged in #11, FSKTM pending) |
| #4 | 1 | Member 3 | `123EFD` | Admin login page + login/logout button on Account tab, UM-email only, Admin tab visibility | code: `ui/account/` | done (#8), issue still open |
| #5 | 1 | Member 4 | `AustinCYK` | Deliverables, report/video requirements, weekly updates | docs | closed |
| #6 | 1 | Member 5 | `25-ESTHERKONG` | Interview KK office and Dean's office on how refill stations are managed | research | closed |
| #9 | 1 | Member 5 | `25-ESTHERKONG` | [Task A] Floor list (FR2.1) + point list with Working-only and type filters (FR2.2, FR2.3) | code: `ui/browse/`, `PointListFragment` | open |
| #10 | 1 | Member 4 | `AustinCYK` | [Task B] Impact tab (FR5.1, FR5.2) + Log refill button on `PointDetailActivity` | code: `ui/impact/` | open |
| #12 | 1 | Afif | `mpip0505` | Floor guide follow-ups from #11: `Floor.building`, `EntryPoint.kind`, lint fixes, computed-path docs | code + docs | open |
| #13 | 2 | Member 1 | `wong-yanwen` | [Task C] Report a point (FR4.1, FR4.2) + `ReportClassifier` keyword rules (FR6.2) | code: `ui/report/`, `ai/` | open |
| #14 | 2 | Member 3 | `123EFD` | [Task D] Admin report queue (FR4.3), manage points + CSV (FR5.3), `FaultFlagger` (FR6.3) | code: `ui/admin/`, `ai/` | open |
| #15 | 2 | Afif | `mpip0505` | [Task E] Point detail page (FR3.3) + QR scan (FR3.4) | code: `PointDetailActivity`, `ui/scan/` | open |

Still unassigned: FR1.2 reset password + `SessionManager` persistence, FR6.1 photo check (ML Kit), Room storage.
| — | Afif | `mpip0505` | Repo owner: skeleton, architecture/data layer, design brief, writes the issues | |

When starting work on an issue, check its body (`gh issue view <n>`) for files, branch name and "Done when".

## Open inconsistencies (resolve before building the affected screens)

- **Pathway:** issue #3 requires an app-drawn path (graph/A*), while README and the design brief describe a static plan with pins and "no turn-by-turn directions". A computed path overlay is not live navigation, but README, PRD FR3.2 and the brief need updating once #3 picks an approach.
- **Reporting login:** the design brief implies anyone can update a status; README/PRD require UM email login to report.
- **Name:** brief uses "UM Refill", code/README use "UMRefill".

## Rules

- Java + XML only (no Kotlin/Compose). Do not change AGP, Gradle or SDK versions.
- Screens use repository interfaces via `ServiceLocator`, never `new FakeXxxRepository()`.
- UI text goes in `strings.xml`, with BM in `values-ms`.
- Feature branch + PR into `main` with one review; no direct pushes to `main`.
- Don't commit `.idea/` changes unless intended.
