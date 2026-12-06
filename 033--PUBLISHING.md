# Publishing version 0.24.1 on GitHub

## Repository contents

Use the contents of this public source tree as the repository root: `README.md`, `.gitignore`, `.gitattributes`, the Gradle files, and the `app`, `scripts`, `tests`, `data`, `translations`, `docs` and `media` directories.

The source ZIP contains the same tree under `vitamins-minerals-public/`. Do not upload the parent private workspace. Generated `build/` and `artifacts/` directories, local SDK/JDK configuration and signing keys are not repository contents. The included ignore rules keep those files out of Git.

No code license has been selected. Add a license only after the project owner has chosen its terms.

## Release metadata

| Field | Value |
| --- | --- |
| Tag | `v0.24.1` |
| Title | `Vitamins & Minerals 0.24.1` |
| Description | Copy the contents of [releases/0.24.1.md](releases/0.24.1.md) |
| Target | The commit containing these public 0.24.1 sources |
| Application ID | `org.vitamins.guide` |
| Version code | `28` |

The repository is [vaulthunt3r/Vitamins-Minerals](https://github.com/vaulthunt3r/Vitamins-Minerals). README and video links point to its `v0.24.1` release.

## Release assets

Attach these six files from `artifacts/` and `artifacts/video-0.24.1/`:

1. `vitamins-minerals-0.24.1.apk` — the **one universal application APK**.
2. `vitamins-minerals-public-0.24.1-source.zip` — the curated source archive.
3. `vitamins-minerals-0.24.1-presentation.mp4` — the 66-second video, without audio.
4. `video-project-0.24.1.zip` — video sources and screenshot assets.
5. `subtitles-ru.srt` — Russian subtitles.
6. `SHA256SUMS.txt` — checksums for the five files above.

The instrumentation APK, `.idsig` sidecar, build logs, emulator files and keystores are not release assets. GitHub also provides automatic source archives for the release tag; those are source downloads, not additional app variants.

The source ZIP can be regenerated with:

```powershell
python scripts/package-source.py
```

After changing either release asset, regenerate the checksums from the repository root:

```powershell
$releaseAssets = @(
    'artifacts/vitamins-minerals-0.24.1.apk',
    'artifacts/vitamins-minerals-public-0.24.1-source.zip',
    'artifacts/video-0.24.1/vitamins-minerals-0.24.1-presentation.mp4',
    'artifacts/video-0.24.1/video-project-0.24.1.zip',
    'artifacts/video-0.24.1/subtitles-ru.srt'
)
$checksumLines = foreach ($asset in $releaseAssets) {
    $digest = (Get-FileHash -LiteralPath $asset -Algorithm SHA256).Hash.ToLowerInvariant()
    '{0}  {1}' -f $digest, [IO.Path]::GetFileName($asset)
}
$checksumLines | Set-Content -LiteralPath artifacts/SHA256SUMS.txt -Encoding ascii
```

The supplied APK has already passed the checks listed in the release description. Documentation and packaging edits do not require rebuilding that APK. A code/content change does require a new build and the applicable checks before publishing updated bytes.

## Signing

The prepared APK retains its existing development signing identity. It was successfully installed over the supplied public 0.24.0 build. Keep this fact in the release description. No new production key has been created as part of this publication preparation.

For a future production signing setup, keep the private key outside the repository and plan update compatibility before changing the signing identity. A freshly generated local key does not match the supplied APK's certificate. See [Android app signing](https://developer.android.com/studio/publish/app-signing).

## GitHub steps

Push the public source commit to the repository, create a draft release for `v0.24.1`, paste the prepared description, attach all six assets and verify their displayed names. Review the draft before publishing. See [GitHub's release instructions](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository).

These preparation files do not create a repository, push a commit or publish a release.
