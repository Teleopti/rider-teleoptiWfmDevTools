# Starts Claude Code with a repo-local config dir, so it has its own login,
# settings and history, separate from ~\.claude.
# First run: type /login inside Claude to sign in with the account you want.
# Arguments are passed through to claude, e.g. .\claude-local.ps1 --continue

$configDir = Join-Path $PSScriptRoot '.claude-session'
New-Item -ItemType Directory -Force $configDir | Out-Null

$previous = $env:CLAUDE_CONFIG_DIR
try {
    $env:CLAUDE_CONFIG_DIR = $configDir
    Push-Location $PSScriptRoot
    claude @args
}
finally {
    Pop-Location
    $env:CLAUDE_CONFIG_DIR = $previous
}
