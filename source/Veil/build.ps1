$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
$src=$PSScriptRoot
$work="$env:LOCALAPPDATA\TaigaBuild"
Push-Location $work
try {
 javac -proc:none -encoding UTF-8 -cp "named.jar;lib/*" -d veilclasses "$src\Hunt.java" "$src\Apparition.java"
 jar cf veil-dev.jar -C veilclasses .
 java -jar tr.jar veil-dev.jar veil-remap.jar yarn.tiny named intermediary named.jar --ignoreConflicts
} finally {Pop-Location}
Push-Location $src
try {python build.py} finally {Pop-Location}
