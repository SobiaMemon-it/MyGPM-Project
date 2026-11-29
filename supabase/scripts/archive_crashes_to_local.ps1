<#
.SYNOPSIS
  Copies crash reports from the hosted Supabase project into the local development
  database, then advances a local watermark so the next run only takes new rows.

.DESCRIPTION
  `supabase db pull` does not move data; it pulls schema only. This is the data path.

  It works in three steps, all using tooling already present in this repository:

    1. LOCAL  - create the watermark table (safe to re-run)
    2. CLOUD  - emit INSERT statements for rows newer than the local watermark
    3. LOCAL  - replay them, then advance the watermark

  Notes:
    * `supabase db query --local` refuses multi-statement files, so the LOCAL steps
      pipe through the local container's psql instead.
    * The CLOUD step emits a box-drawn table, so the borders are stripped before
      replay. Anything that is not a complete insert statement is discarded, which
      keeps a truncated or unexpected response from corrupting the local database.

.EXAMPLE
  .\supabase\scripts\archive_crashes_to_local.ps1
#>
[CmdletBinding()]
param(
    [string]$LocalContainer = 'supabase_db_mygpm-student-portal',
    [string]$Watermark = '2000-01-01'
)

# Native tools here (docker, supabase) write notices and progress to stderr, which
# PowerShell surfaces as error records. Success is therefore determined by exit code,
# checked explicitly below, rather than by stderr being empty.
$ErrorActionPreference = 'Continue'
# $PSScriptRoot is <repo>\supabase\scripts, so two levels up is the repository root.
$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
Push-Location $repoRoot

function Invoke-LocalSql([string]$title, [string]$sql) {
    Write-Host "==> $title" -ForegroundColor Cyan
    $sql | docker exec -i $LocalContainer psql --username postgres --dbname postgres `
        --set ON_ERROR_STOP=1 --file - | Out-String | Write-Host
    if ($LASTEXITCODE -ne 0) { throw "$title failed" }
}

try {
    # 1. Watermark table (local only; never pushed to cloud).
    Invoke-LocalSql 'creating local archive watermark' `
        (Get-Content -LiteralPath 'supabase\scripts\archive_crashes_local_setup.sql' -Raw)

    # 2. Export from cloud, starting after whatever is already archived locally.
    Write-Host '==> reading local watermark' -ForegroundColor Cyan
    $watermarkSql = 'select archived_through from public.crash_archive_state where id = 1;'
    $localWatermark = ($watermarkSql | docker exec -i $LocalContainer psql --username postgres `
        --dbname postgres --tuples-only --no-align --set ON_ERROR_STOP=1 --file - | Out-String).Trim()
    if ([string]::IsNullOrWhiteSpace($localWatermark)) { $localWatermark = '2000-01-01' }
    Write-Host "    archived through $localWatermark"

    Write-Host '==> exporting from cloud' -ForegroundColor Cyan
    # The cloud script carries a placeholder timestamp; substitute the local watermark
    # into a temp copy so only genuinely new rows are exported.
    $cloudQueryFile = Join-Path $env:TEMP 'mygpm-crash-export.sql'
    (Get-Content -LiteralPath 'supabase\scripts\archive_crashes_from_cloud.sql' -Raw) `
        -replace "timestamptz '\d{4}-\d{2}-\d{2}[^']*'", "timestamptz '$localWatermark'" `
        | Set-Content -LiteralPath $cloudQueryFile -Encoding UTF8

    $raw = (supabase db query --linked --file $cloudQueryFile 2>&1 | Out-String)
    if ($LASTEXITCODE -ne 0) { throw 'cloud export failed' }

    # The CLI prints a box-drawn table around the result. Rather than try to strip the
    # border characters (which depend on console encoding), pull the statements out by
    # pattern and require each to be complete. Anything truncated or unexpected is
    # discarded, so a malformed response cannot corrupt the local database.
    $statements = @()
    foreach ($match in [regex]::Matches($raw, 'insert into public\.crash_reports[^;]*;')) {
        $statements += $match.Value
    }

    if ($statements.Count -eq 0) {
        Write-Host 'nothing new to archive' -ForegroundColor Yellow
    } else {
        Write-Host "==> replaying $($statements.Count) row(s) into local" -ForegroundColor Cyan
        $replayFile = Join-Path $env:TEMP 'mygpm-crash-replay.sql'
        Set-Content -LiteralPath $replayFile -Value $statements -Encoding UTF8
        Invoke-LocalSql 'replaying archived rows' (Get-Content -LiteralPath $replayFile -Raw)

        # 3. Advance the watermark so the next run starts here.
        Invoke-LocalSql 'advancing watermark' `
            (Get-Content -LiteralPath 'supabase\scripts\archive_crashes_mark_done.sql' -Raw)
    }

    Write-Host 'done' -ForegroundColor Green
}
finally {
    Pop-Location
}