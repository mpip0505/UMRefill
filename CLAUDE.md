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

Issues are labelled `phase 1` or `phase 2`. Phase 2 ended 2026-12-11; phase 3 (remaining features, testing 14–27 Dec, video and report) starts 2026-12-12 and has no issues yet. Snapshot as of 2026-12-11:

| Issue | Phase | Member | GitHub | Task | Type | State |
|---|---|---|---|---|---|---|
| — | — | Afif | `mpip0505` | Repo owner: skeleton, architecture/data layer, design brief, writes the issues, reviews and merges | — | ongoing |
| #2 | 1 | Member 1 & 2 | `wong-yanwen`, Tian Jun (`Tianjun06`) | Survey refill points in FSKTM + one other faculty, entry points, shortest paths, x/y % positions, evidence to `docs/evidence/` | survey | open (FBL done; FSKTM maps + graphs in PR #19, changes requested; FSKTM evidence pending) |
| #3 | 1 | Member 1 & 2 | `wong-yanwen` | Floor maps in app by faculty → level → entrance/stair, with a **computed (non-static) path** to nearest working point | code: `ui/floorguide/` | closed (#11, #22; FSKTM floors in PR #19) |
| #4 | 1 | Member 3 | `123EFD` | Admin login page + login/logout button on Account tab, UM-email only, Admin tab visibility | code: `ui/account/` | closed (#8) |
| #5 | 1 | Member 4 | `AustinCYK` | Deliverables, report/video requirements, weekly updates | docs | closed |
| #6 | 1 | Member 5 | `25-ESTHERKONG` | Interview KK office and Dean's office on how refill stations are managed | research | closed (#26) |
| #9 | 1 | Member 4 | `AustinCYK` | [Task A] Floor list (FR2.1) + point list with Working-only and type filters (FR2.2, FR2.3) | code: `ui/browse/`, `PointListFragment` | closed (#25) |
| #10 | 1 | Member 5 | `25-ESTHERKONG` | [Task B] Impact tab (FR5.1, FR5.2) + Log refill button on `PointDetailActivity` | code: `ui/impact/` | closed (#24) |
| #12 | 1 | Afif | `mpip0505` | Floor guide follow-ups from #11: `Floor.building`, `EntryPoint.kind`, lint fixes, computed-path docs | code + docs | closed (#20) |
| #13 | 2 | Member 1 | `wong-yanwen` | [Task C] Report a point (FR4.1, FR4.2) + `ReportClassifier` keyword rules (FR6.2) | code: `ui/report/`, `ai/` | closed (#18) |
| #14 | 2 | Member 3 | `123EFD` | [Task D] Admin report queue (FR4.3), manage points + CSV (FR5.3), `FaultFlagger` (FR6.3) | code: `ui/admin/`, `ai/` | closed (#17) |
| #15 | 2 | Afif | `mpip0505` | [Task E] Point detail page (FR3.3) + QR scan (FR3.4) | code: `PointDetailActivity`, `ui/scan/` | closed (#23) |

Open PR: #19 FSKTM pathfinding (`Tianjun06`), changes requested 2026-12-11: fix `FakeImpactRepositoryTest` point IDs (1/3 → 101/103) after merging `main`, convert FSKTM maps to WebP ≤1080 px.

Still unassigned (phase 3): FR1.2 reset password + `SessionManager` persistence, FR6.1 photo check (ML Kit), Room storage, QR testing with printed codes on a real phone (FR3.4), test matrix and NFR1/NFR2 measurements.

When starting work on an issue, check its body (`gh issue view <n>`) for files, branch name and "Done when".

## Open inconsistencies (resolve before building the affected screens)

- **Reporting login:** the design brief implies anyone can update a status; README/PRD require UM email login to report.
- **Name:** brief uses "UM Refill", code/README use "UMRefill".

## Rules

- Java + XML only (no Kotlin/Compose). Do not change AGP, Gradle or SDK versions.
- Screens use repository interfaces via `ServiceLocator`, never `new FakeXxxRepository()`.
- UI text goes in `strings.xml`, with BM in `values-ms`.
- Feature branch + PR into `main` with one review; no direct pushes to `main`.
- Don't commit `.idea/` changes unless intended.
