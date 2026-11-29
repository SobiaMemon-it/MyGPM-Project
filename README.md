# MyGPM

MyGPM is a student-management monorepo. The current integration milestone is
**Student authentication + `StudentContext` integration**.

```text
MyGPM
|-- student-app   Android student client
|-- cr-app        Android CR/teacher client foundation
|-- admin-web     Future administration frontend
|-- supabase      Database migrations, RLS, and authorization tests
`-- docs          Shared integration contracts
```

Students self-register with an enrollment number, real email address, and
password, then log in with that email and password through Supabase Auth. The
enrollment number remains academic application data and is never converted
into an artificial email address. The app restores the SDK-managed session and
loads the authenticated student's profile, student entity, class, shift, and
department through RLS. Academically incomplete registrations receive an
explicit message until real class and student data is assigned. The CR app
shares the same session and database-derived-role architecture, but its
attendance UI is not part of this milestone.

## Local Supabase

Install Docker and the Supabase CLI, then run from the repository root:

```powershell
supabase start
supabase db reset --local
```

The reset applies every migration and the intentionally credential-free
`supabase/seed.sql`. To run the repository's SQL assertion suite against the
running local database:

```powershell
Get-Content -LiteralPath 'supabase/tests/rls_authorization.sql' -Raw |
  docker exec -i supabase_db_mygpm-student-portal psql --set ON_ERROR_STOP=1 --username postgres --dbname postgres --file -
```

The suite is a self-contained psql assertion script rather than a pgTAP/TAP
file, so it is run directly instead of with `supabase test db`.

## Student App configuration

Copy `student-app/local.properties.example` to
`student-app/local.properties`, retain Android Studio's `sdk.dir`, and provide
the local or hosted project values:

```properties
MYGPM_SUPABASE_URL=<project-url>
MYGPM_SUPABASE_PUBLISHABLE_KEY=<public-publishable-or-anon-key>
```

Only a public client key belongs in an Android app. Never place a privileged
key in either Android project. `local.properties` and dotenv files are ignored
by Git.

Enable email signup in the hosted project's Authentication settings before
testing self-registration. If email confirmation is enabled there, students
must confirm their address before login. Do not commit test passwords. Exact
identity relationships, signup security, emulator networking notes, and
failure behavior are documented in
[`docs/student-integration-contract.md`](docs/student-integration-contract.md).

Open `student-app` in Android Studio or run:

```powershell
Set-Location student-app
.\gradlew.bat assembleDebug test
```

The CR project can be checked independently with the equivalent commands from
`cr-app`.

## Scope

Admin Web, the complete CR dashboard, attendance workflows, notices,
assignments, resources, previous papers, curriculum, notifications, storage,
and bulk imports remain future work. The current code establishes only the
authentication, identity, RLS, and typed-context foundation needed by those
features.
