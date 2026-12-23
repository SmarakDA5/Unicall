param(
    [string[]]$Targets = @("aarch64-linux-android", "armv7-linux-androideabi"),
    [string]$MinApi = "26"
)
$ErrorActionPreference = "Stop"

$env:PATH = "$env:USERPROFILE\.cargo\bin;$env:PATH"
$RepoRoot = Split-Path -Parent $PSScriptRoot
$RustDir = Join-Path $RepoRoot "rust"
$OutBase = Join-Path $RepoRoot "core\rust\src\main\jniLibs"
$SdkRoot = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "$env:LOCALAPPDATA\Android\Sdk" }
$NdkDir = Get-ChildItem (Join-Path $SdkRoot "ndk") -Directory | Sort-Object Name -Descending | Select-Object -First 1 -ExpandProperty FullName
$BinDir = Join-Path $NdkDir "toolchains\llvm\prebuilt\windows-x86_64\bin"

$AbiMap = @{
    "aarch64-linux-android" = @{ Abi = "arm64-v8a"; Clang = "aarch64-linux-android$MinApi-clang.cmd"; EnvKey = "CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER" }
    "armv7-linux-androideabi" = @{ Abi = "armeabi-v7a"; Clang = "armv7a-linux-androideabi$MinApi-clang.cmd"; EnvKey = "CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER" }
}

Push-Location $RustDir
try {
    foreach ($target in $Targets) {
        $info = $AbiMap[$target]
        $linker = Join-Path $BinDir $info.Clang
        Set-Item -Path "Env:$($info.EnvKey)" -Value $linker
        cargo build --release --target $target
        if ($LASTEXITCODE -ne 0) { throw "cargo build failed for $target" }
        $dest = Join-Path $OutBase $info.Abi
        New-Item -ItemType Directory -Force -Path $dest | Out-Null
        Copy-Item (Join-Path $RustDir "target\$target\release\libunicall_core.so") (Join-Path $dest "libunicall_core.so") -Force
    }
} finally {
    Pop-Location
}
