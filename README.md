# WhereRebirth

[简体中文](README.zh-CN.md) | English

WhereRebirth is an offline-restored Android local-life application based on a discontinued legacy project. It runs as a self-contained demo for learning, compatibility research, and remembrance.

## Demo mode

The original backend and push/share services are retired. Everything needed by the demo is bundled locally:

- **Login:** any non-empty phone number and password (or verification code) succeeds. The UI shows that the account is not verified on this device.
- **API data:** Retrofit requests are answered by editable JSON fixtures under `app/src/main/assets/mock/api/`.
- **Web pages and video:** policy information, banner introductions, sample logistics and news articles are local; news videos use a bundled six-second silent demo clip.
- **Images:** banners, food, hotels, travel, mall, jobs, news, and avatars use bundled local images in `app/src/main/res/drawable-nodpi/`.
- **Third-party login/share:** Facebook and Google buttons return a local demo account; sharing opens the system share sheet.
- **Push:** JPush/JCore and the Mob ShareSDK were removed. No push service or commercial share SDK is initialized.
- **Maps:** Google Maps screens remain in the project but require your own API key for live map tiles.

## Build

```bash
./gradlew :app:assembleDevDebug
```

Toolchain: Gradle 8.13, AGP 8.13.0, Kotlin 2.0.21, Java/JVM 17, compileSdk 36, minSdk 29.

Gradle 8.13 does not run on Java 25. Use JDK 17 for the Gradle JVM.

## Code formatting

The IDE uses the root [`.editorconfig`](.editorconfig): indentation is four spaces by default and two spaces for JSON, HTML, CSS and JS; Java, Kotlin and Gradle Kotlin scripts use a reference width of 120 columns. Keep at most one blank line between code blocks, remove unnecessary blank lines at block boundaries, and end source files with one newline. Preserve meaningful whitespace in strings, CDATA and resource text.

In Android Studio, open `Settings > Editor > Code Style`, click the gear icon, choose `Import Scheme > IntelliJ IDEA code style XML`, and import [`tools/code-style.xml`](tools/code-style.xml). Enable EditorConfig support, then use `Code > Reformat Code`; optimizing imports and rearranging declarations are not required.

## Local API mock data

The legacy backend is no longer available, so API requests are satisfied locally while retaining the original Retrofit, RxJava, and `BaseObserver` call chain.

All 287 interface methods have fixtures, covering shopping, jobs, food, hotels, travel, accounts, bills, news, points and messages. Pagination respects the requested page, and search matches local names, titles, descriptions and addresses. Order and collection tabs and category levels apply local filters; news and order details follow the selected IDs. See the [Mock data guide](app/src/main/assets/mock/README.md) for the module inventory, supported parameters and maintenance workflow.

These are static demo snapshots. Submissions, cancellations, collections, payments and form saves return local acknowledgements without persisting business changes; reloading a page restores its JSON snapshot. Balances, amounts, payment success and résumé-generation notices are examples. Résumés retain their native preview without exporting an actual PDF. Map tiles and manually opened external websites still require networking.

### Files

- `app/src/main/assets/mock/api/`: one response fixture per `RetrofitApi` method.
- `app/src/main/assets/mock/api/_index.json`: mapping between Retrofit method names, fixture filenames, and return types.
- `app/src/main/java/com/jiechengsheng/city/api/LocalMockInterceptor.kt`: loads fixture files and creates local HTTP responses.
- `app/src/main/java/com/jiechengsheng/city/api/LocalMockResponses.kt`: checks response envelopes and handles pagination, search, collection filters and news relationships; adjacent helpers maintain order and category rules.
- `app/src/main/java/com/jiechengsheng/city/api/MockJsonFactory.kt`: generates fallback JSON from JavaBean types.
- `app/src/test/java/com/jiechengsheng/city/api/GenerateApiMocksTest.kt`: regenerates every fixture.
- `app/src/test/java/com/jiechengsheng/city/api/ValidateApiMocksTest.kt`: verifies that every fixture parses against its declared JavaBean type.
- `app/src/test/java/com/jiechengsheng/city/api/ApiRequestContractsTest.kt`: executes every method through an in-memory interceptor and checks request declarations, local media and web assets.

At runtime, the response's `code`, `message` and `data` envelope and declared return type are checked first. Missing, malformed or incompatible fixtures fall back to generated JSON. Valid error fixtures retain the existing `onError` chain.

Overloaded Retrofit methods use a parameter-type suffix in the filename to prevent collisions.

### Validate fixtures

```bash
./gradlew :app:testDevDebugUnitTest
```

The regular unit suite checks all JSON, request declarations, resource paths, pagination and list relationships. Mock assets and resources are registered as test inputs, so edits trigger another run; `--rerun-tasks` can also force one. The generator is skipped during regular tests to protect hand-edited data.

### Regenerate all fixtures

Enable the generator explicitly when rebuilding baseline samples. For a new method or changed Bean, usually edit the relevant fixture and validate it. **The following command overwrites every hand-edited fixture**, including home-page data and relationships between API IDs. Preserve those changes first.

```bash
./gradlew :app:testDevDebugUnitTest --tests "com.jiechengsheng.city.api.GenerateApiMocksTest" -PgenerateApiMocks=true --rerun-tasks
```

The generator creates complete `JcsResponse<T>` payloads, five records for collection and pagination responses, and type-aware sample values (ids, status flags, names, local image resources). After regenerating, re-apply any bespoke home/job/news fixtures if needed.

### Customize an API response

1. Find the API method in `app/src/main/assets/mock/api/_index.json`.
2. Open the referenced fixture.
3. Keep the `code`, `message`, and `data` envelope expected by `JcsResponse<T>`.
4. Preserve discriminators such as `module_type`, `content_type`, status values, and IDs.
   For paginated responses, `data.data` contains the complete local dataset and `per_page` sets the page size. Keep related news, order and category IDs consistent.
5. Run the validation test above and build the app.

Local images are referenced as `android.resource://com.jiechengsheng.city/drawable/<name>` or `.../mipmap/<name>`.
Bundled web pages are under `app/src/main/assets/mock/web/`, and the local news video is `app/src/main/res/raw/mock_news_demo.mp4`.

### Demo images and app icon

- `app/src/main/res/drawable-nodpi/`: compressed JPEG demo photos and `mock_logo.png`.
- `app/src/main/res/drawable/ic_module_*.xml`: vector icons for the home service grid.
- `app/src/main/res/drawable/ic_launcher_foreground.xml` and `ic_launcher_background.xml`: adaptive app icon.
- `app/src/main/res/mipmap-anydpi-v26/ic_app_logo*.xml`: launcher icon entry points.

## Removed commercial components

- JPush/JCore: dependencies, manifest receivers/services/providers, and `libjcore*.so` removed.
- Mob ShareSDK / MobSDK Gradle plugin: removed; sharing uses `Intent.ACTION_SEND`, and third-party login is simulated locally.
- Facebook SDK and Facebook App Links integration: removed.
- Jiaozi/ijkplayer video player: replaced by the GSYVideoPlayer already used by hotel media pages. The remaining `libijk*.so` files are GSY's native playback engines; remove the GSY dependencies only if video playback is not needed.

## Local configuration

The repository contains no production credentials, private account details, API tokens, passwords, or contact information. Configure your own Google Maps key locally if you need live map tiles. The offline mock mode does not require a running backend.

## License and attribution

The original project and its dependencies may have separate copyright and licensing terms. This repository does not claim ownership of the legacy source code and does not add a blanket open-source license. Confirm redistribution rights and add an appropriate license only after obtaining the necessary authorization.

See [AGENTS.md](AGENTS.md) for engineering rules and the [development record](docs/DEVELOPMENT_HISTORY.en.md) for revisions and actual checks.
