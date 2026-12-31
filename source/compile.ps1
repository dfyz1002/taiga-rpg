$src=$PWD.Path
Push-Location "$env:LOCALAPPDATA\TaigaBuild"

$classes = Join-Path $PWD ('classes-' + [guid]::NewGuid())
$sources = Get-ChildItem -LiteralPath $src -Filter '*.java' -File | Where-Object Name -ne 'Probe.java'
javac -encoding UTF-8 -proc:none -cp "named.jar;lib/*" -d $classes $sources.FullName
if ($LASTEXITCODE -eq 0) {
 jar cf dev.jar -C $classes .
 $mapped = "$classes.jar"
 java -jar tr.jar dev.jar $mapped yarn.tiny named intermediary named.jar --ignoreConflicts
 if ($LASTEXITCODE -eq 0) { Move-Item -LiteralPath $mapped -Destination guide.jar -Force }
}
if ($LASTEXITCODE -ne 0) {throw "compile failed"}
Pop-Location
