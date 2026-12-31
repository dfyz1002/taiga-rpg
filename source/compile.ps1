$src=$PWD.Path
Push-Location "$env:LOCALAPPDATA\TaigaBuild"

javac -encoding UTF-8 -proc:none -cp "named.jar;lib/*" -d classes "$src\Guide.java" "$src\Looks.java" "$src\Progress.java" "$src\Patrol.java"
if ($LASTEXITCODE -eq 0) {
 jar cf dev.jar -C classes .
 java -jar tr.jar dev.jar guide.jar yarn.tiny named intermediary named.jar --ignoreConflicts
}
if ($LASTEXITCODE -ne 0) {throw "compile failed"}
Pop-Location
