# Security policy

## Reporting a vulnerability

Please report it privately at
<https://github.com/dellanio/easy-file-explorer/security/advisories/new> (GitHub private vulnerability reporting).
Do not open a public issue for security problems.

You can expect a first answer within 7 days. Fixes ship as a new release; the report stays private until
then.

## Scope

The app runs with "All files access" and no network access. Issues that matter most: anything that could
delete, overwrite or expose files without the user's choice (copy/move/trash/cleaner/ZIP extraction), the
`FileProvider` used for sharing, and the release signing and CI pipeline.

## Supported versions

Only the latest release gets fixes.
