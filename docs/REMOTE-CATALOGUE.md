# Remote catalogue: trust boundary (31B4A, inactive)

## Slice 31B4B2 — current checkpoint (2026-12-11)

Owner verified cumulative 31B4A–31B4B1: all binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 51s (44 tasks, 23 executed, 21 up-to-date); non-streaming ADB install Success on Galaxy M31 Android 12 (158785590-byte APK). Exact Gradle test count not printed. Prior manual acceptance and sister-app pilot remain pending.

31B4B2 completes the status-only catalogue interface. `BundledCatalogueStatus` derives a read-only snapshot from the same immutable `graph.catalog` used by the existing voice library, not the remote coordinator. A new accessible heading/card after search controls shows the actual bundled version and count of downloadable pack entries (independent of search/filter, installation and speaker count), distinguishes unreadable catalogue (`Catalog.EMPTY`) from a valid empty one, states that online refresh is unavailable, and provides expandable offline and download/update guidance. Failure advice no longer recommends reinstalling: reopen, check app updates or contact support; preserve app data. The offline details do not claim an unreadable list can be browsed. No remote refresh button, no fabricated last-refresh time, no new cache read, network request, background task, permissions, dependencies, model changes or persistent format changes. Existing downloads and installed voice rows remain unchanged. VersionName 1.0.1/versionCode 2, debug suffix slice31B4B2. Bundled catalogue version 2, seven downloadable entries. RinisoSpeech 1.1.2 remains a candidate, not propagated. No Git/Play actions.

Verification: `bash tools/sandbox/verify-31B4B2.sh` completed with 108/108 focused JVM tests passed (103 existing catalogue security tests + five new status tests), actual Kotlin logic, JCA RSA, filesystem and simulated HTTPS/concurrency, repository JUnit stand-in. Static checker: 126 Kotlin files, zero warnings, two known omitted assets. 505 app @Test annotations, not a full test run count. Full Android Gradle compilation, Compose layout, TalkBack and actual device checks remain pending. No server contacted. The five new tests cover actual catalogue version/count, unavailable sentinel, valid empty catalogue, multi-speaker pack counting and invalid version. Download tests from 31B4B1 were not rerun in this checkpoint; owner Windows run passed. See verification logs and diff.

Manual checks: build/install cumulatively; open Voices; confirm version 2 and seven downloadable pack entries independent of filters; expand/collapse offline details, rotate screen, check large fonts and TalkBack; with airplane mode enabled browse the catalogue and speak with a ready installed voice; do not expect new model download to succeed without internet; verify existing download/confirmation/retry flow after reconnecting. No hidden network action on opening or expanding status. No live remote integration or refresh exposed.

Decision: defer production online activation and prioritise directly useful local features. The remote security code remains in source but is not production-ready. All prior activation gates remain: durable immutable download attempt metadata and startup recovery; lock ordering and complete live inventory/filesystem ownership; licence acceptance at enqueue; cache loss recovery for remote IDs; approved production endpoint/key; model archive redirect security, platform TLS/cookie/authenticator/proxy review, expiry/withdrawal/key migration, independent parser/model/licence review and end-to-end tests. Do not simply enable fetch or replace the authoritative bundled catalogue. No actual refresh timestamp exists. Card adds some vertical scrolling; manual layout verification remains open.

Next: 31C1 local installed-voice previews (explicit user tap, no automatic playback, no default voice change, clear ownership/cancellation; check actual engine support), then 31C2 evaluate previews before download using curated, licensed, integrity-checked audio samples; avoid claiming a preview exists until audio is available. Then 32A+ Indian-language expansion with verified model/licence/size/quality and real-device benchmarks, 33A+ international languages, 34 Tamil feasibility, 35+ advanced speech and release. Keep versionCode 2 until Play upload confirmed. Deliver cumulative source and self-contained handover each checkpoint.

## Earlier checkpoint history (superseded where inconsistent)

## Slice 31B4B1 — current checkpoint (2026-12-11)

Owner requested continuation without a new build log. 31B3C is the last confirmed Windows build/test/install (39s, 44 tasks, APK 158768734 bytes); 31B4A and 31B4B1 require cumulative Windows verification. Prior 31B4A 103/103 focused security test result is historical, not a fresh run.

Stage 1 live ownership wiring: AppGraph creates a process-owned coordinator on the existing startup worker with the trusted bundled asset, app-private no-backup cache path, shared owner lock, empty key ring and null fetcher. The existing bundled CatalogJson catalogue remains authoritative for the library and speech-speed lookup; no remote catalogue is published and no fetch or cache read/write is triggered by disabled initialize. VoiceLibrary accepts the same lock, captures the install entry during its final attempt claim, and exposes a conservative inventory admission check under that lock: require first scan, no tracked download IDs (including unknown IDs), no install/delete claims, and no reported scan problems. The check does not start a scan or infer active entry metadata. The production UI now passes its confirmed CatalogEntry at enqueue; stale entry changes reject with CATALOGUE_CHANGED and a retry message. Existing download ID cancellation, scheduling and archive checks remain in place. No new dependencies, permissions, model files, production keys, server, automatic network requests or persistent schema changes. VersionName 1.0.1/versionCode 2, debug suffix slice31B4B1. RinisoSpeech 1.1.2 candidate remains isolated.

Verification: 38/38 selected library tests passed (5 new, 33 previous), using the actual VoiceLibrary and simulated DownloadManager/archive dependencies. Reproduce `bash tools/sandbox/verify-31B4B1-download.sh` (Kotlin/JVM, repository JUnit stand-in; simulated archive/Android dependency substitutes, no real archive install); existing security harness `bash tools/sandbox/verify-31B4A.sh`. Static checker: 124 Kotlin files, 0 warnings, 2 known omitted assets. 500 app @Test annotations (495+5); actual Gradle reports authoritative. Full Android compilation, AppGraph lifecycle, Compose resources, manual device behavior remain pending. No actual server contacted. 

Important gates: this is disabled integration, not safe live remote publication. The shared lock covers library claims, not every filesystem or store mutation. Inventory is an in-memory snapshot and scan readiness is not proof of complete disk inventory. Existing persisted IDs lack immutable entry metadata; implement durable pinned attempt records and startup recovery before permitting remote downloads. Resolve lock ordering and publication, cache-loss recovery for tracked remote IDs, licence acceptance at enqueue, model download redirects, platform TLS, expiry/withdrawal, key migration and independent parser/model review before activation. Startup coordinator parse adds a small unmeasured background cost. Do not just replace the bundled source getter with coordinator.catalogue() or enable fetch. Do not claim end-to-end remote integration verified. No Git or Play changes.

Next: 31B4B2 status-only offline catalogue interface with clearly disabled refresh; split durable download ownership and actual publication into explicit activation gates, or defer activation while shipping local previews (31C) and curated bundled language expansion (32A+, 33A+, Tamil feasibility 34). User wants cumulative source and self-contained handover every checkpoint. Preserve versionCode 2 until confirmed Play upload. Manual feature checks and sister-app pilot remain outstanding.

## Earlier checkpoint history (superseded where inconsistent)

## Slice 31B4A — current checkpoint

Owner verified 31B3C: binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 39s (44 tasks, 16 executed, 28 up-to-date); Galaxy M31 Android 12 online; non-streaming ADB installation Success, APK 158768734 bytes. Exact Gradle test count not printed. Manual feature acceptance and sister-app pilot still pending.

31B4A adds inactive `CatalogueRefreshCoordinator`: single-flight ownership, explicit initialize/refresh/cancel/close, distinct status/outcome/failure categories, network fetch outside the owner lock, fresh installed/download snapshots inside the same lock as cache admission and publication, cache reauthentication before publication, defensive reparsing for catalogue readers, bundled fallback if cache blocked, and preservation of last committed catalogue on failed retrieval or failed update. Cancel/close invalidate an in-flight candidate before admission; cancelled workers retain their slot until exit. Observed committed version/hash retained in memory to detect missing, lower or conflicting history within one owner lifetime. No live app wiring, production URL or signing pin; bundled catalogue remains the only active source. No new permissions/dependencies, no versionCode change, no Git/Play actions. VersionName 1.0.1, versionCode 2, debug suffix slice31B4A; RinisoSpeech 1.1.2 candidate unchanged.

Verification: 103/103 focused JVM tests passed (85 previous + 18 new coordinator tests). Reproduce `bash tools/sandbox/verify-31B4A.sh` from QVoice root (Kotlin/JVM 17, JCA RSA, real temporary files, injected retrieval and write failures, real threads/latches, local JUnit stand-in). Initial run 101/101; final run 103/103. 495 app @Test annotations (477+18); actual Gradle report authoritative. Static checker: 124 Kotlin files, zero warnings, two known omitted binary assets. Full Android Gradle and real device lifecycle/network verification pending. No live server contacted.

Ownership contract and limitations: future single-process owner must use one coordinator per cache, same trusted APK baseline and current pin set, app-private noBackupFilesDir, share ownerLock with all installed/download mutations and admission, and keep it held across catalogue read + enqueue. Snapshot provider must be non-reentrant and provide actual stable installed/download state. No main-thread IO; future owner must schedule background calls and avoid UI contention during short lock sections (cache IO/crypto can still take time). `cancel` revokes admission but does not forcibly interrupt blocking HTTPS; no replacement until worker exits. Commit is non-cancellable once its locked section begins (thread interruption checked immediately before acceptance). `close` may wait for commit already underway. No listener/flow, no automatic refresh, no active UI or download manager integration. Fallback does not reset remote history; if cache is blocked, explicit recovery remains required. In-memory observed history does not protect against deletion across process restarts, privileged rollback, app reinstall or power loss. No remote catalogue activation until actual download redirects, live inventory and licensing gates, recovery/expiry/retirement, key migration, platform cookie/authenticator/proxy handling, real Android TLS and independent parser/model review are verified. Existing model downloads are unchanged. Coarse failure categories deliberately omit remote exception text.

Next: 31B4B (may subdivide into B1/B2): integrate lifecycle and status with real owner and download admission; keep production refresh disabled until owner-reviewed endpoint/key and all activation gates; user-controlled refresh and bundled fallback, no automatic network requests. Then 31C previews, 32A+ Indian-language voice expansion, 33A+ international, 34 Tamil feasibility, 35+ advanced speech and release. Preserve versionCode 2 until confirmed Play upload. Deliver cumulative source and self-contained handover each checkpoint.

## Historical documentation (superseded where inconsistent)

## Slice 31B3B — current checkpoint (2026-12-10)

Owner verified 31B3A: all binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 35s (44 tasks, 16 executed, 28 up-to-date); Galaxy M31 Android 12 online; non-streaming ADB install Success (158752350-byte APK). Exact Gradle test count not printed. Prior manual feature acceptance and RinisoSpeech 1.1.2 sister-app pilot remain pending.

31B3B adds inactive `AuthenticatedCatalogueCache`, using two bounded signed-record slots and a 44-byte committed anchor (magic, slot, catalogue version, SHA-256 of exact payload). Reverify current pins, schema, bundled baseline, anchor hash/version on load. Fresh only if anchor and both final records absent. Stage candidate to inactive slot with file sync and atomic same-directory rename, then atomically replace anchor; previous anchor/record stays valid until commit. Reject older/conflicting signed candidates through CatalogueUpdatePolicy; require supplied installed/active snapshots before commit. Interrupted update before anchor swap leaves previous committed record usable; missing/corrupt anchor or active record blocks remote operation rather than choosing older slot. With surviving anchor, `restoreExact` requires exact committed payload and currently trusted signature, rechecks baseline and supplied snapshots, and atomically repairs active slot. No implicit history reset or non-atomic move fallback. No production caller, no endpoint/key, no runtime catalogue changes, no permissions/dependencies, no native changes, no ads/analytics, no Git/Play actions. VersionName 1.0.1, versionCode 2, debug suffix slice31B3B. Bundled catalogue remains only active source.

Verification: 69/69 focused JVM tests passed (19 schema + 16 authentication + 19 policy + 15 new cache tests); real temporary filesystem, JCA RSA and injected IO exceptions just before atomic rename, not actual process kill or power loss. `bash tools/sandbox/verify-31B3B.sh`. Static checker 120 Kotlin files, 0 warnings, only two known missing binary asset errors. Expected cumulative 461 app @Test annotations (446+15); actual Gradle test report authoritative. Full Android Gradle/Android filesystem testing pending. No production keys generated. New tests cover fresh/unchanged, persistence across instances, rollback and same-version conflicts, failure before either rename, retry, orphan first commit, corrupted/deleted active record, exact recovery, deleted/corrupt/oversize anchor, invalid signature, removed key, oversized record, changed baseline and active snapshot admission. See verification log and diff.

Decisions/limitations: anchor is local state, not cryptographically protected from a privileged adversary restoring old anchor+record together; deletion of ALL history, reinstall or backup rollback can reset local history. Future owner must use app-private noBackupFilesDir, single process and serialize live download/installed snapshots and publication under ownership lock; process-wide cache mutex alone is not a cross-process lock. Load does not capture installed/active snapshots; do not publish parsed view directly, reparse authenticated bytes and check live state. First commit interrupted after record rename but before anchor rename, or missing/corrupt anchor with remnants, blocks remote operations until explicitly reviewed recovery/migration; no automatic reset. If active record corrupt and exact signed payload unavailable, remote remains blocked. A changed APK baseline or removed key may block recovery; planned migration/rotation handling needed before activation. No time expiry, emergency withdrawal or privileged tamper resistance. File fd.sync and atomic rename are not directory fsync; full power-loss durability not established, and atomic replacement support must be checked on actual Android/Windows. Crash-left temporary files may accumulate; cleanup policy pending. Bundled fallback does not change remote accepted history. No current device behaviour expected to change. Independent parser/model/licence/signing review still needed.

Next: 31B3C bounded HTTPS network retrieval with exact endpoint allowlist, redirect policy, timeouts, size bounds, authentication and offline failure handling; keep inactive. 31B4 user-controlled refresh, coordination with installed/download ownership, fallback and recovery UX; activation only after owner-reviewed key/endpoint, freshness/retirement/migration decisions, Android provider and filesystem checks, independent review and end-to-end verification. 31C previews, 32A+ Indian voices, 33A+ international, 34 Tamil feasibility, 35+ advanced speech and release. Preserve versionCode 2 until confirmed Play upload. Deliver cumulative source and self-contained handover every checkpoint.

## Historical protocol and schema details (superseded where inconsistent)

# Remote catalogue: trust boundary (31B3A, inactive)

The active catalogue is still the bundled APK asset, read by CatalogJson. No
remote endpoint, production key, cache, UI refresh, scheduler or install path is active.
RemoteCatalogueSchema.parseUntrusted takes raw UTF-8 bytes and returns an
**unauthenticated** candidate. Structural validity is not authenticity, licence
provenance, model safety, approval to publish or permission to download.
Never feed this candidate to VoiceLibrary until all subsequent trust checks pass.

## Payload schema 1

Same shape as the bundled catalogue; stricter interpretation, no implicit
coercion, no unknown fields, no duplicate object keys (including escaped aliases).
Raw bytes <= 1 MiB; strict UTF-8, no BOM, trailing document, comments, unpaired
surrogates or non-JSON whitespace. Depth <= 16 (root depth 0), <= 100,000 values,
strings <= 4096 UTF-16 code units, numeric tokens <= 64 characters. Integers must
be JSON integer tokens, not strings, fractions, exponents or overflowing values.

| Object | Required fields | Optional fields |
|---|---|---|
| root | schema=1, positive Int version, voices (1..256) | none |
| entry | manifest, download, installedSize (1..4 GiB), summary | acceptance, speedHint |
| download | url, sha256 (64 lowercase hex, not all zero), size (1..2 GiB), format=tar.bz2, root=pack ID | none |
| manifest | schema=1, id, family, name, positive Int version, sampleRate 8000..96000, languages (1..64), quality, files, espeakData, speakers (1..256), defaultSpeaker, license | languageConfig |
| speaker | sid (0..4095), key, name, gender | languages (empty means all), quality |
| licence | name, holder, url | none |
| language config entry | espeakVoice | lexicons, dictDir, ruleFsts |

Bounds on individual fields and arrays are specified in the code. IDs are
ASCII, safe as path segments, unique case-insensitively; built-in and retired
IDs reserved. Speaker keys and numeric IDs unique; default exists. Languages
use a conservative canonical primary/script/region BCP-47 subset and are
covered by speakers. Kokoro requires one language per speaker and an exact
load config for each language. Strict enum values; no silent fallback.

Initial remote policy permits **VITS/Piper, Kokoro, Supertonic** only. VITS and
Kokoro use shared eSpeak data; Supertonic uses none. Required file roles depend
on family; Supertonic has exactly the seven existing roles and its model is the
vector estimator. No arbitrary source metadata or cloning families. Path
segments are conservative ASCII, no dot segments, traversal, hidden files,
backslashes, comma-separated native path injection, absolute/drive paths or
manifest filename. Individual path max 240 characters; path arrays max 32.
Display strings reject controls and format chars, leading/trailing whitespace.
This deliberately excludes some legitimate filenames/locale spellings and
format characters; any expansion requires explicit review and regression tests.

Download URL must exactly match one of QVoice's own releases (`voices-<n>`,
D-069; since D-073 no other origin) for the pack ID; HTTPS metadata link only to github.com or
huggingface.co, no userinfo, explicit port, query, fragment, escaped or dot
segments. **This is an initial URL policy, not TLS certificate pinning or
redirect validation**. Existing model archive hash and extraction checks
remain unchanged. Licence name must match a bundled text, with OpenRAIL-M
acceptance mandatory and no click-through for MIT/Apache-2.0. These are
metadata consistency checks; signers must independently verify upstream model
and training-data licensing. Speed hint is optional finite number 0.01..20.

## Remaining trust gates

31B2: implemented detached signature verification with `AuthenticatedCatalogue.verify`.
It accepts only bytes authenticated by a locally pinned public key, then invokes the
strict schema parser. The authenticated result is not a publication decision.
No production key is pinned: `ProductionCatalogueTrust.ring()` is deliberately empty.

### Signature protocol v1

Detached sidecar is exactly three LF-terminated ASCII lines (no CR, BOM, spaces,
extra lines or JSON):

```
QVOICE-CATALOGUE-SIG-V1
<64 lowercase hexadecimal SHA-256 of DER SubjectPublicKeyInfo>
<canonical standard Base64 signature, padded where required>
```

The signed message is the exact ASCII bytes of the first two lines including
both LF separators, followed immediately by the unchanged catalogue payload
bytes. There is no trailing delimiter added to the payload. The sidecar header
binds the protocol and fixes the algorithm to RSASSA-PKCS1-v1_5 with SHA-256
(JCA `SHA256withRSA`); no attacker-selected algorithms, hash-only fallback or
unsigned mode. Key ID is covered by the signature. Use the standard crypto
provider, not custom RSA or hashing algorithms. API reference:
https://developer.android.com/reference/java/security/Signature and
https://developer.android.com/reference/java/util/Base64 (minSdk 26).

Bounds: payload 1..1,048,576 bytes; detached sidecar 1..1024 bytes; up to eight
pinned X.509 SPKI DER RSA keys, each 1..1024 bytes, 3072 or 4096-bit modulus,
public exponent 65537. Reject malformed/noncanonical or duplicate pins, unknown
signers, noncanonical Base64, wrong signature length, wrong protocol, invalid
signatures and provider failures. Trust ring is assembled from reviewed local
pins only, never remote metadata, server TLS certificates or the cached catalogue.
Input arrays are snapshotted; authenticated original bytes and signature are
returned as defensive copies for later cache/reverification. SHA-256 of exact
payload is available for the future same-version conflict check. Do not mutate
parsed catalogue objects; cache only original signed bytes. Schema exceptions
remain separate from authentication failures. Treat either as rejection.

### Key ownership and rotation

Owner must generate/hold production private key offline, separate from APK signing
keys, and supply only the public SPKI DER and its independently checked fingerprint.
No private signing material belongs in chat, Git, project ZIPs or handovers. Test
keys are generated in memory at test runtime and never pinned for production.
For planned rotation, ship an app update with old and new public keys before
switching the signing key; later ship an update removing the old pin. Reverification
must use the current trust ring. Remote content cannot expand the trust ring.
This does not implement emergency remote revocation, expiry, anti-rollback or
multi-signature overlap for clients that have not installed a keyring update.
A compromised still-pinned key is trusted until replaced/revoked by client policy.
An old correctly signed catalogue can still pass authentication. Do not activate
until the following gates are implemented and verified. Actual Android provider
and DER-encoding interoperability need physical-device verification.

31B3: bounded network reads (before allocation), HTTPS and explicit redirect
allowlist for catalogue and model retrieval, no user identifiers/text, timeouts,
cache authenticated original bytes + signature atomically, reverify on every
load, monotonic version high-water mark including bundled floor, same-version
hash conflict rejection, policy for per-pack identity/version/hash/licence
changes and immutable in-flight download entry ownership. Preserve installed
voices and accepted licence decisions; do not silently change licence terms.
Define freshness/expiry, rollback recovery, deletion/reinstall behaviour and
key revocation policy. Review existing DownloadManager redirect behaviour before
remote metadata can reach it. No partial publication; last known good or bundled
fallback. No security claim until full pipeline is enabled and verified.

31B4: opt-in/manual refresh, source/status and last-success timestamp, clear
error/disabled states, no automatic downloading or selection, offline operation,
concurrent refresh ownership. Endpoint and signing/hosting policy need owner
approval before production activation. Review parser fuzzing and real API 26+
compatibility, licensing and native model validation before release. Existing
manual checks and sister-app pilot remain pending. No production key generated.


## 31B3A — pure update admission, inactive

`CatalogueUpdatePolicy.evaluate` compares candidate with trusted APK asset and
last committed authenticated bytes. Equal catalogue revision requires exact
payload byte equality; higher revision must contain every existing pack, each
at its previous or higher pack version. Any entry change needs a pack version
increase. Existing family, licence (name/holder/link plus acceptance), default
speaker, speaker key/ID/gender and effective languages are protected. Additions
and compatible versioned changes allowed. Installed manifest and source hash/URL
must match if candidate has equal pack revision; lower revisions and case-alias
collisions reject. Unrelated installed manifests are left alone. Active download
entries must match exactly. No persistence or app integration is implied. Caller
must serialize snapshot, evaluation, durable commit and publication, reverify
history using current pins, and never treat missing/corrupt history as first run.
Only use raw signed bytes for cache and reparse before publication. The parsed
object view is not a trust boundary. Pure policy cannot detect a publisher
relabeling obsolete model bytes with higher revisions, or freeze/expiry. Additive
policy forbids removal (including emergency withdrawal); retirement/revocation
and migration need explicit separate policy before activation. Version bump for
presentation changes may cause redundant updates. Production trust remains empty.


## Slice 31B3C — current checkpoint (2026-12-10)

Owner verified 31B3B: binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 24s (44 tasks, 16 executed, 28 up-to-date); Galaxy M31 Android 12 online; non-streaming ADB installation Success, APK 158768734 bytes. Exact Gradle test count not printed; manual acceptance and sister-app pilot still pending.

31B3C implements inactive `CatalogueEndpoints` and `CatalogueRetrieval`: exact locally configured same-origin HTTPS endpoint pair, no explicit ports, userinfo, query, fragment, encoded/dot segments, IP literals or noncanonical hosts; only HTTP 200, no redirects (even same origin), require final URL match. GET only, no explicit user identifiers, text, tokens or request body, disable URL cache and request identity encoding; use default platform TLS and hostname verification without overrides. Reject partial/encoded responses, malformed/duplicate content length and conflicting transfer framing as exposed by platform, empty/truncated bodies and over-limit streamed bodies. Read signature first (1..1024 bytes) and payload second (1..1 MiB); 10s connect and read timeouts, cooperative 30s elapsed budget checks and thread interruption checks around operations. Always close body and disconnect in finally. Authenticate exact bytes with current local pins, then strict schema; return candidate only, do not mutate cache or publish. Empty trust ring rejects before any connection. No production endpoint/key/caller; no app behavior changes. Version 1.0.1, versionCode 2, debug suffix slice31B3C, no dependencies, new permissions, ads, analytics, Git/Play actions. Bundled catalogue remains only active source.

Verification: 85/85 focused JVM tests passed (69 existing security tests + 16 retrieval tests) using simulated HttpsURLConnection, actual JCA RSA, strict schema and real temp filesystem for explicit cache commit boundary. Reproduce `bash tools/sandbox/verify-31B3C.sh`. Static checker 122 Kotlin files, zero warnings, two known omitted bundled asset errors. 477 app @Test annotations (461+16), actual Gradle report authoritative. Initial 84/84 run passed; added cache boundary test, fixed its fixture string escaping after one compile failure, final 85/85 passed. Full Android build and actual TLS/DNS/HTTP provider behavior remain pending. No live server contacted.

Decisions/limitations: no redirect allowlist exceptions, no production endpoint or signing pin. Signature/payload publication mismatch fails safely; no app-level automatic retries. Total deadline is cooperative, not a hard cancellation guarantee: DNS, TLS negotiation, blocking response headers or read/close may overrun it; Android may try multiple addresses. HTTP headers are interpreted by platform, not a custom wire parser. No custom TLS certificate pins, no guarantee against platform-wide cookie/authenticator/proxy settings; review those and live transport before enabling. Host validation constrains locally reviewed names, not DNS resolution to public IP addresses. Existing model archive DownloadManager redirects remain unchanged and must be reviewed before remote publication. Cache history remains untouched by retrieval, including offline/failure; caller must reverify with current pins and capture live installed/download state under publication ownership lock, then explicitly commit and reparse before publishing. Existing local cache corruption/rollback, full-history deletion, key migration, freshness/expiry and emergency model withdrawal limitations remain. No independently measured network timing or Android TLS acceptance. Do not expose retrieval or enable background polling.

Next: 31B4A integrate inactive refresh coordinator with lifecycle/request ownership, fresh snapshots and cache acceptance, then 31B4B user-controlled refresh UX, status and safe offline fallback; activate only after owner-reviewed endpoint/key, real Android TLS tests, model archive redirect review, freshness/retirement and migration decisions, parser/model/licence review and end-to-end acceptance. 31C previews, 32A+ Indian-language voices, 33A+ international, 34 Tamil feasibility, 35+ advanced speech, release. Preserve versionCode 2 until Play upload confirmed; retain cumulative source and self-contained handover each checkpoint.

Transport references: https://developer.android.com/reference/java/net/HttpURLConnection and https://developer.android.com/reference/javax/net/ssl/HttpsURLConnection .
