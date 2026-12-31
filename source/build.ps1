$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
Set-Location $PSScriptRoot
$work=Join-Path $env:LOCALAPPDATA TaigaBuild
python common.py
python buildprep.py
Push-Location $work
try {
 java -jar tr.jar mc.jar imc.jar inter.tiny official intermediary --ignoreConflicts
 java -jar tr.jar imc.jar named.jar yarn.tiny intermediary named --ignoreConflicts
 Get-ChildItem fabric*.jar | ForEach-Object {java -jar tr.jar $_.Name "lib/$($_.Name)" yarn.tiny intermediary named imc.jar --ignoreConflicts}
} finally {Pop-Location}
.\compile.ps1
python assets.py
python armory.py
python locations.py
python journal.py
python verify.py
