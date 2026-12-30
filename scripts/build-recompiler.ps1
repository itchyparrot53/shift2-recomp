# Builds the recompiler for this PC from tools/rexglue, and translates the game's program (port/assets/default.xex)
# to C++ in port/generated with it. build-android.ps1 needs that. Without the program it writes stand-ins (make-standin.py).
param([int]$Jobs = [Math]::Max(2, [int]([Environment]::ProcessorCount / 2)))
. "$PSScriptRoot\dev-env.ps1"
$env:CMAKE_PREFIX_PATH = $null
if (-not (Test-Path "$root\port\assets\default.xex")) {
  python "$PSScriptRoot\make-standin.py" codegen "$root\port\shift2_manifest.toml"
  exit $LASTEXITCODE
}
(Get-Process -Id $PID).PriorityClass = 'BelowNormal'
$engine = "$root\tools\rexglue"; $tool = "$engine\out\win-amd64\rexglue.exe"
if (-not (Test-Path $tool)) {
  Push-Location $engine
  if (-not (Test-Path 'out\build\win-amd64\CMakeCache.txt')) {
    cmake --preset win-amd64 -DREXGLUE_BUILD_TESTS=OFF -DCMAKE_BUILD_WITH_INSTALL_RPATH=ON
    if ($LASTEXITCODE) { throw 'configure failed' }
  }
  cmake --build out/build/win-amd64 --config Release --target rexglue --parallel $Jobs
  if ($LASTEXITCODE) { throw 'build failed' }
  Pop-Location
}
Set-Location "$root\port"
& $tool codegen shift2_manifest.toml --force
if ($LASTEXITCODE -or -not (Test-Path 'generated\default\sources.cmake')) { throw 'the translation failed' }
exit 0
