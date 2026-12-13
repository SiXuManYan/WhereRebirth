# WhereRebirth Changelog

[简体中文](CHANGELOG.md)

Historical entries recover local-demo changes using their original committed-source dates; current changes are marked unreleased. The old services have shut down; this project does not restore real accounts, payments, transactions or push services. Historical package-release status is unconfirmed. Dates are not release dates, and no new version number is assigned.

## Unreleased · 2026-12-13

- Fix the loading dialog remaining visible after a failed request.
- Fix load-more becoming unavailable after a list refresh.
- Fix a possible crash when leaving the home or mall-home page while releasing its banner.
- The demo app no longer requests unused storage-write, phone-state, call, Wi-Fi-state or wake-lock permissions, and disables system auto backup and cleartext network traffic.

## Unreleased · 2026-12-04

- Add local pages for policy information, banner introductions and sample logistics; share local-demo descriptions instead of links to the retired backend.
- Use a bundled demo clip for news lists, home, search, collections and recommended videos, keeping selected news IDs, titles and media types in detail views.
- Support local pagination, keyword search and order/collection tab filters. Correct category levels and home-entry ID relationships, and align states and goods between lists and details for five order modules.
- Fix a bill-refund request rejected by Retrofit before reaching local responses. Accounts, orders, payments and saves remain static demo snapshots without persisting business changes.

## Source revision · 2026-11-07

- Replace placeholder responses for home, jobs, news, shopping, food, hotels, travel, account and order pages with browsable local demo data, reducing empty/random placeholders and mismatched fields.
- Preserve corresponding states, IDs and page relationships while continuing to serve local JSON without contacting the old server. Displayed orders, balances and payment results are demonstrations.

## Source revision · 2026-10-23

- Allow any nonempty phone number plus password or verification code, explicitly identifying local demo mode without validating a real account. Third-party sign-in returns a demo account.
- Remove the former commercial push/sharing and Facebook service dependencies instead of starting their SDKs; use the system share sheet.
- Correct numeric/Boolean types in mock JSON. Missing files or files incompatible with the declared type fall back to generated responses, reducing parsing failures.
- Use system permission requests and the project's existing video component.

## Source revision · 2026-08-05

- Update Android tooling and ViewBinding integration while retaining access to existing demo pages; minimum Android version is 10.

## Source revision · 2026-08-04

- Add local mock responses for the former APIs so offline demonstrations no longer require the discontinued backend.

## Restoration baseline · 2026-08-03

- Preserve the old local-services application's pages and interactions for learning, compatibility research and remembrance.
- Local demo images and API data are not uploaded. Live map tiles still require networking and a separately configured Maps key; they are outside offline Mock capabilities.

Displayed content is for local demonstrations and does not mean real business services have been restored.
