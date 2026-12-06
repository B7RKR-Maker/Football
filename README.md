# ClubFirst

ClubFirst is a multi-competition football companion for Android. It is designed around leagues, cups, fixtures, results, locally calculated tables, match statistics where available, goal-scorer records where available, club match histories and a football news feed.

## Current build

- Version: 0.3.0 (versionCode 4)
- Android: Kotlin + Jetpack Compose + Material 3
- No paid football API, API key, login or subscription is required.
- Match data is loaded from public CSV files published by [open-matchday](https://github.com/oladeeayo/open-matchday). The project currently catalogues 80 competitions across Europe and other regions.
- The app calculates league tables from completed results rather than displaying invented standings.
- Goal-scorer views are shown only where the source provides goal-event rows.
- News headlines are read from the BBC Sport football RSS feed. Full articles remain on the publisher's website.
- The selected competition, scorer records and news feed are cached locally; the app attempts to refresh them from their published sources and falls back to cached copies when offline.

## Data sources and limitations

**Match data:** [open-matchday](https://github.com/oladeeayo/open-matchday), which aggregates publicly accessible, keyless sources and publishes normalised CSV files. It is updated daily, not live. Detailed statistics and goal events vary by competition. Null or missing statistics are not treated as zero. Source attribution is displayed in the app.

The open-matchday compilation is stated by its maintainers to be for informational, non-commercial use with attribution. Its underlying providers retain their own rights and terms. ClubFirst is an independent personal project and is not affiliated with any league, club, federation, broadcaster or data provider.

**Official competition websites:** the app links to official league/federation websites for additional club and competition context. Free-to-view official images, logos and graphics are not automatically free to republish. ClubFirst does not bundle official marks or copyrighted editorial photography without permission.

**News:** BBC Sport RSS headlines and short summaries are attributed. The full article opens at BBC Sport.

## Important product scope

The app does not claim to provide live in-play scores, complete player biographies, full squad lists, injuries, line-ups, xG or complete player season statistics. Those details are displayed only when a verifiable source and appropriate reuse rights are available. No made-up fixtures, scores, player facts or statistics are shown.

## Build

Open the project in Android Studio or run:

```bash
gradle assembleDebug
```

GitHub Actions builds a debug APK on pushes to the main branch and can also be started manually.
