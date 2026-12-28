# Decisions

## 2026-12-28: release v1.2.0 with repo-guard not approved

**Result of the check:** repo-guard 1.0.0 (run on the VPS) did not approve the repository.

- Two medium findings about a personal e-mail address in history. They point to a commit on a side branch
  (pull request #1), not on `main` or in any tag. The likely source is its `Co-authored-by` line, which carries
  the maintainer's public contact address.
- Not verified: Gradle dependency versions for the root build script, dependency licenses (covered by an
  existing waiver), and the APK artifact.

**Decision (maintainer, Dellanio):** disregard the e-mail finding and publish v1.2.0. History is not rewritten.

**Scope:** this applies to v1.2.0. No waiver was added, so later runs will report the same finding.
