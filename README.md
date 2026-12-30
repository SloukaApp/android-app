# Sloŭka for Android

## Verify dictionary lookup locally

Use Android SDK 37.0, Build Tools 36.0.0 and the project Gradle wrapper. The
backend must already have an active dictionary release. Use a confirmed local
test account. For a new account, get the confirmation code from local Mailpit
at `http://localhost:8025`.

For an Android emulator on API 24 or later, forward requests to the host through
the emulator gateway.

```sh
./gradlew :app:installDebug -PsloukaDebugApiBaseUrl=http://10.0.2.2:8000/api/v1/
```

For a USB device with debugging enabled, forward its loopback port to the host.

```sh
adb reverse tcp:8000 tcp:8000
./gradlew :app:installDebug -PsloukaDebugApiBaseUrl=http://127.0.0.1:8000/api/v1/
```

The override installs `com.slouka.app.local` with separate account and deck
storage. The property accepts only localhost, 127.0.0.1 or 10.0.2.2 and the
`/api/v1/` path. Only debug includes the local HTTP exceptions. Release always
uses `https://api.slouka.csmmark.me/api/v1/`. To verify this, generate both
configurations with the override and inspect their BuildConfig and merged manifests.

```sh
./gradlew :app:generateDebugBuildConfig :app:generateReleaseBuildConfig \
  :app:processDebugMainManifest :app:processReleaseMainManifest \
  -PsloukaDebugApiBaseUrl=http://10.0.2.2:8000/api/v1/
```

The release `DEBUG_API_BASE_URL` must be empty. The release manifest must have
no reference to `debug_network_security_config`.

## Checks

Run `./gradlew :app:testDebugUnitTest` for offline HTTP and state tests. The
five JSON responses under `app/src/test/resources/words` are synthetic copies
of the shared backend fixtures for SloukaApp/backend#19. Run
`./gradlew :app:connectedDebugAndroidTest` with a device for Compose tests.

For a live check, record the build, device, API environment and dictionary
release. Sign in, then check the following with the local dataset.

- Search for `слова`, `СЛОВА` and `сло́ва`. Verify the stress in `сло́ва`, the
  readings of `сабакамі` under `саба́ка`, separate homonyms and adjacent pages.
- Open `пёс`, follow a linked synonym, then return. An ambiguous synonym without
  a word ID has no link. A word with only grammar can start a manual card.
- Choose definitions from different sources, tap **+**, edit a field, select a
  deck, save and reopen the card. Check each example and dictionary name.
- Switch to translation and verify both meanings of `собака`. Return to the
  dictionary and check that the selected article and result order are intact.
