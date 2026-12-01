# Changesets

Every user-visible change adds a changeset that describes it for the changelog and picks the version bump:

```sh
npx changeset
```

Merging changesets into `main` opens or updates the "Version Packages" pull request. Merging that pull request releases the version (see `.github/workflows/release.yml`). The version in `package.json` is the app's only version source; Gradle derives `versionName` and `versionCode` from it.
