# Contributing

Thanks for helping. This is a small personal project, so keep changes focused.

1. Open an issue first for anything bigger than a bug fix, so we agree on the approach.
2. Branch from `main`, one topic per pull request.
3. Write a failing unit test first for logic changes (`app/src/test/`), then make it pass.
4. Before opening the pull request run:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:lintRelease
   ```
5. Never add the `INTERNET` permission or any analytics, ads or tracking: CI rejects such builds.
6. User-facing text goes in `strings.xml` in all five languages (en, pt-BR, es, fr, zh-CN).

Code style: Kotlin official style, Compose with Material 3, design tokens from [DESIGN.md](DESIGN.md).
