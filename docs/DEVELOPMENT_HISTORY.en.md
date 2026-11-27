# Engineering maintenance record

Historical dates and verification claims below apply only to the recorded revisions. Current usage is documented in [README](../README.md).

### November 20, 2026: Agent completion and implementation principles

Long-term guidance is maintained in [AGENTS.md](../AGENTS.md). This revision adds four requirements: update relevant Markdown and version records when work is complete; correct outdated or inaccurate technical descriptions; avoid excessive defensive logic; and synchronize remote changes again before committing and pushing a large task, resolving conflicts before delivery. User-visible changes belong in user release notes, while engineering maintenance is recorded here.

Only engineering documents change. Static checks cover rule consistency, preservation of prior content, newly added local links and `git diff --check`; no build, tests, Lint or device verification ran.

## November 27, 2026: Chinese documentation and existing English alignment

Move bilingual README engineering records into their corresponding development records, preserving dates and links. Chinese Mock validation gains the English version's `--rerun-tasks` requirement and explanation; asset instructions use `./gradlew`, quoted test filters and forced reruns. Align English project purpose with remembrance and demo sign-in with phone number. Preserve unrelated local source/asset changes outside this commit.

Only documentation changed. Checks cover differences, facts/destinations, local links/anchors, Markdown structure and `git diff --check`. No build, tests, Lint, installation, device/emulator or release ran. Historical checks apply to their original revisions; no uncertain fact was deleted.

## November 27, 2026: User changelogs added

Add root `CHANGELOG.md` / `CHANGELOG.en.md` from committed baselines `81a1bd7`, `74f6668`, `8b2dcb0`, `79afda4` and `66a82d7`: restoration, local Mock data, demo sign-in/sharing, removed SDKs and page data. Both languages match dates, status and limits. Demo accounts, balances, orders and payments do not restore real services. Preserve 86 existing local source/asset edits without committing or describing them as delivered changes.

Only Markdown changed. Checks cover source evidence, dates/versions/release status, preserved history, language alignment, local links/anchors and `git diff --check`. No build, tests, Lint, installation, devices/emulators, profiling or release ran. Chinese-only projects receive no bulk translations or new in-app entries.
