# Tests the launcher's checkers of the disc image and of the title update on this PC against the real files, which it only reads.
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$bin = "$root\tools\android\jdk21\bin"
$out = "$root\logs\launcher-test"
New-Item -ItemType Directory -Force "$out\classes" | Out-Null
$iso = (Get-ChildItem -LiteralPath $root -Filter '*.iso' | Select-Object -First 1).FullName
& "$bin\javac.exe" -encoding UTF-8 -d "$out\classes" "$root\android\java\com\shift2\recomp\Disc.java" "$root\android\java\com\shift2\recomp\DiscSearch.java" "$root\android\java\com\shift2\recomp\Update.java" "$root\android\tests\DiscTest.java" "$root\android\tests\UpdateTest.java"
if ($LASTEXITCODE) { exit 1 }
& "$bin\java.exe" '-Djava.awt.headless=true' -cp "$out\classes" com.shift2.recomp.DiscTest $iso $out
if ($LASTEXITCODE) { exit 1 }
$update = (Get-ChildItem -LiteralPath $root -Filter 'TU_*' | Select-Object -First 1).FullName
& "$bin\java.exe" -cp "$out\classes" com.shift2.recomp.UpdateTest $update "$root\update" "$out\update"
exit $LASTEXITCODE
