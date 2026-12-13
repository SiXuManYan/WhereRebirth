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

## December 4, 2026: Local JSON migration audit and completion

Audit all 287 `RetrofitApi` methods, 287 indexed fixtures, response Beans, consumers and web entry points outside Retrofit. File coverage was complete, but invalid request declarations, repeated first-page responses, mismatched details, conflicting category IDs and remote pages/videos remained. The 101 `JsonElement` and two `Object` methods only acknowledge success in current consumers, so their empty objects need no fabricated fields. Method counts by path group and supported parameters are maintained in the [Mock data guide](../app/src/main/assets/mock/README.md).

Continue and review the workspace's existing 70 JSON edits and 16 icons, retaining existing wording and media while completing local behavior. Add `LocalMockResponses` and order/category helpers for pagination, keywords, collection/order tabs and list relationships. Common categories resolve parents and levels from one tree, correcting ID conflicts with home and category entry points. Paginated arrays represent complete local datasets instead of retaining server totals from old snapshots. Order and news details keep their Bean structures; unknown order IDs retain a demo template.

Change `getBillRefundInfo` to a query parameter, fixing Retrofit's rejection of a `@Path` without a URL placeholder; remove the trailing newline from `modifyCvCertificate`. Policy, privacy, disclaimer, terms, banner and logistics pages use bilingual local HTML, and sharing drops retired links. News uses a six-second silent H.264 demo clip made from existing photos, with source preserved in `tools/generate_mock_video.swift`; the script refuses to overwrite an existing output. News entry points have distinct IDs, and details follow the selected title, publisher and media type.

Validate the `code`, `message` and `data` envelope and Bean type. Missing, malformed or null-success data uses generated responses, while valid errors preserve API codes and explicit nulls. Gate regeneration behind `-PgenerateApiMocks=true`, skipping writes in ordinary tests. Register Mock assets and resources as Gradle test inputs, updating the former requirement to force every fixture-validation rerun. Historical verification procedures remain unchanged.

For this revision, run `./gradlew :app:testDevDebugUnitTest :app:assembleDevDebug` with JDK 17 successfully. Of 27 tests, 26 pass and the asset generator is intentionally skipped. Request-contract tests execute all 287 requests and actual JSON through an in-memory interceptor, asserting no generated fallback is used. Other checks cover index/Beans, in-memory fallback generation, local resources/web dependencies, page boundaries and empty results, keywords, category levels and order/news relationships. Integration exposed Gson omitting null pagination/error fields; enable `serializeNulls` and confirm the regression cases pass.

Static checks include JSON syntax, unique category nodes, bilingual documentation and local links, source differences and `git diff --check`. macOS `AVAssetReader` also decodes the clip: 640×360, 6.0 seconds, 72 frames, 368,865 bytes. Existing Kapt language fallback, deprecated-API and resource-default warnings remain. No Lint, installation, device/emulator or release verification runs for this revision; interactive testing is left to the author. This remains a static demo without business persistence, real payments, full server filtering or PDF export. Root READMEs, the Mock data guide and both unreleased changelogs are synchronized.

## December 4, 2026: Source whitespace cleanup

Apply the existing style rules to Java, Kotlin, Gradle Kotlin scripts, XML and Gradle properties: collapse repeated blank lines, remove unnecessary blank lines at block boundaries and file ends, and leave one final newline on source and configuration files. Review 866 Java/Kotlin/KTS files, 706 XML files and three properties files; update 910 files and remove 2,469 blank lines. Preserve string, character and raw-string literals, comment text, CDATA, XML attributes and resource text. Add formatting rules and Android Studio scheme import, EditorConfig and Reformat Code steps to both root READMEs. This is engineering-only maintenance, so the user changelogs are unchanged.

Compare all 866 source files before and after with Android Studio's bundled Kotlin/Java lexers: all 490,018 tokens and comment boundaries match. The 585 Kotlin/KTS PSI trees are identical, with no change in parse errors. All 706 XML files parse, and their element structure, attributes and resource text match. `git diff --check`, repeated-blank-line and source-file final-newline checks pass. No Gradle build, unit tests, Lint or device verification ran. The worktree already contained 1,287 modified files and two untracked files at task start; preserve that local work without staging, committing or pushing it.

## December 13, 2026: Review fixes and build cleanup

Apply fixes from a code review item by item. In 47 paginated lists, the first-page branch only called `setNewInstance` and `checkDisableLoadMoreIfNotFullPage`, leaving BRVAH's load state unresolved, so automatic load-more could stay broken after refresh and paging overlapped. Use `loadMoreComplete()` there instead; it performs the same not-full-page check internally. Change `BaseMvpObserver.onError` from the mistaken `showLoading` to `hideLoading`. Make `BaseModel` own a `CompositeDisposable`, register requests through `doOnSubscribe` and clear it from `detachView`, fixing disposal of only the last request. Release banners in `HomeFragment` and `MallHomeChildFragment` inside `onDestroyView` before the binding is nulled, avoiding `onDestroy` access to a null binding.

Clean up the build and base code: remove unneeded multidex for minSdk 29 and references to the nonexistent `app/libs` directory; drop unused storage, phone, Wi-Fi and wake-lock permissions; disable `allowBackup` and remove the explicit cleartext switch; correct the FileProvider authority and paths, the sample instrumented-test package and the language helper's lock object. Use `BigDecimal.valueOf` in the money helper, and make `formatPrice` use the rounded value. Parse deep-link numeric IDs with `toIntOrNull`. Run the header interceptor before the local Mock. Cache Mock assets in memory. Remove the ineffective Gson adapter registration for `JsonElement` and add the disclaimer string missing from `values-en`.

With explicit author approval, remove unreferenced resources and dead pages: 20 layouts, 61 drawables, 41 mipmaps and eight dead-page source files (QRActivity and StoreRecommendActivity with their presenters, views and banner helper), plus both Activity declarations in the manifest. `mock_city_1`/`mock_city_2` are byte-identical to `mock_banner_1`/`mock_banner_3`; repoint 16 JSON files to the latter and delete the duplicates. Keep `StoreRecommendAdapter`, still used by `StoreFilterActivity`, and the `mock_*` images referenced by name through JSON `android.resource` URIs.

Verification with JDK 17: `./gradlew :app:compileDevDebugSources :app:processDevDebugMainManifest` and `./gradlew :app:processDevDebugResources :app:testDevDebugUnitTest` both succeeded, including the existing unit tests. No Lint, installation or device/emulator verification ran; interactive testing is left to the author. Repository hosts, `allowMainThreadQueries`, Activity `configChanges` and system UI compatibility need separate validation and remain unchanged.
