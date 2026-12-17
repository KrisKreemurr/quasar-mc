# Quasar MC: pulls the newest successful CI builds of all our mods straight into the instance mods folder (Prism or MultiMC).
# Needs the GitHub CLI once:  winget install GitHub.cli   then   gh auth login
# Run it by double-clicking update-mods.bat (or: powershell -ExecutionPolicy Bypass -File update-mods.ps1)

# Default: the Prism instance "26.4 NeoForge" (Prism calls the game folder "minecraft"), then the old MultiMC one.
# Another folder: update-mods.bat -Mods "C:\path\to\mods"
param(
    [string]$Mods = ""
)
# Older copies of this script pass their default (the MultiMC folder) when they rerun the updated script: treat it as unset.
$oldDefault = "G:\MultiMC\instances\26.3\.minecraft\mods"
if ($env:QUASAR_UPDATER_FRESH -and $Mods -eq $oldDefault -and -not $env:QUASAR_MODS_CHOSEN) { $Mods = "" }
$modsChosen = [bool]$Mods
if (-not $Mods) {
    $candidates = @(
        (Join-Path $env:APPDATA "PrismLauncher\instances\26.4 NeoForge\minecraft\mods"),
        "G:\MultiMC\instances\26.3\.minecraft\mods"
    )
    $Mods = $candidates | Where-Object { Test-Path $_ } | Select-Object -First 1
    if (-not $Mods) { $Mods = $candidates[0] }
}

# Minecraft version the pack is on: every fork builds it on its quasar/<version> branch.
$Mc = "26.4"
$Branch = "quasar/$Mc"

$ErrorActionPreference = "Stop"

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    Write-Host "GitHub CLI not found. Install it with:  winget install GitHub.cli   then run:  gh auth login" -ForegroundColor Red
    exit 1
}
gh auth status *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "GitHub CLI is installed but not signed in." -ForegroundColor Red
    Write-Host "Open a NEW Command Prompt (not as administrator) and run:  gh auth login" -ForegroundColor Red
    Write-Host "Choose GitHub.com, HTTPS, Login with a web browser, then enter the code at github.com/login/device." -ForegroundColor Red
    exit 1
}
# Keep this script itself up to date: fetch the newest copy from GitHub and rerun it if it changed.
if (-not $env:QUASAR_UPDATER_FRESH) {
    $self = $MyInvocation.MyCommand.Path
    $latest = gh api repos/KrisKreemurr/quasar-mc/contents/tools/update-mods.ps1 -H "Accept: application/vnd.github.raw" 2>$null
    if ($LASTEXITCODE -eq 0 -and $latest) {
        $text = ($latest -join "`r`n")
        $current = Get-Content $self -Raw
        if ($text.Trim() -ne $current.Trim()) {
            Write-Host "Updating the updater itself..." -ForegroundColor Cyan
            Set-Content -Path $self -Value $text -Encoding UTF8
            $env:QUASAR_UPDATER_FRESH = "1"
            if ($modsChosen) { $env:QUASAR_MODS_CHOSEN = "1" }
            & powershell -NoProfile -ExecutionPolicy Bypass -File $self -Mods $Mods
            exit $LASTEXITCODE
        }
    }
}

if (-not (Test-Path $Mods)) {
    Write-Host "Mods folder not found: $Mods" -ForegroundColor Red
    exit 1
}

# repo, branch, artifact name, jars to install, old jars to remove first
$sources = @(
    # quasar-mc builds 26.4 on quasar/26.4 until that branch is merged into main.
    @{ Repo = "KrisKreemurr/quasar-mc";         Branch = $Branch;       Artifact = "quasar-mc-mods";
       Take = @("quasarmc_core-*.jar", "quasarmc_lighting-*.jar", "quasarmc_quasium-*.jar", "quasarmc_unbound-*.jar", "quasarmc_studio-*.jar");
       Remove = @("quasarmc_core-*.jar", "quasarmc_lighting-*.jar", "quasarmc_quasium-*.jar", "quasarmc_unbound-*.jar", "quasarmc_studio-*.jar") },
    @{ Repo = "KrisKreemurr/quasar-figura";     Branch = $Branch;       Artifact = "figura-quasar-neoforge";
       Take = @("figura*.jar");
       Remove = @("figura*.jar") },
    # Horizons 26.4 is one NeoForge jar (Distant Horizons is built in); old DistantHorizons jars get removed.
    @{ Repo = "KrisKreemurr/quasar-horizons";   Branch = $Branch;       Artifact = "quasar-horizons-$Mc";
       Take = @("QuasarHorizons-*.jar");
       Remove = @("QuasarHorizons*.jar", "DistantHorizons*.jar") },
    @{ Repo = "KrisKreemurr/quasar-creativecore"; Branch = $Branch;     Artifact = "quasar-creativecore-$Mc";
       Take = @("CreativeCore_NEOFORGE_v*.jar");
       Remove = @("CreativeCore*.jar", "creativecore*.jar") },
    # LittleTiles: 26.4 port with the new chunk mesher (first build that should draw tiles - check in game)
    @{ Repo = "KrisKreemurr/quasar-littletiles"; Branch = $Branch;      Artifact = "quasar-littletiles-$Mc";
       Take = @("LittleTiles_BETA_v*.jar");
       Remove = @("LittleTiles*.jar", "littletiles*.jar") },
    # Meshelium fork (LGPL-3.0): mesh-shader terrain + Quasar lighting changes
    @{ Repo = "KrisKreemurr/quasar-meshelium"; Branch = $Branch;        Artifact = "quasar-meshelium-$Mc";
       Take = @("QuasarMeshelium-neoforge-*.jar");
       Remove = @("QuasarMeshelium*.jar", "meshelium*.jar", "Meshelium*.jar") },
    # Immersive Portals fork (Apache-2.0): seamless portals (renderer replaced by Quasar MC's)
    @{ Repo = "KrisKreemurr/quasar-immersiveportals"; Branch = $Branch; Artifact = "quasar-immersiveportals-$Mc";
       Take = @("QuasarImmersivePortals-*.jar");
       Remove = @("QuasarImmersivePortals*.jar", "immersive_portals*.jar", "immersive-portals*.jar", "imm_ptl*.jar") },
    # Diorama fork (MIT): 3D minimap/world map, Quasar performance fixes (later: GPS gate)
    @{ Repo = "KrisKreemurr/quasar-diorama"; Branch = $Branch;          Artifact = "quasar-diorama-$Mc";
       Take = @("QuasarDiorama-*.jar");
       Remove = @("QuasarDiorama*.jar", "diorama-*.jar") },
    # Create fork (from Create: Adapted, MIT): Vulkan-only (no Flywheel OpenGL backend). Replaces Create: Adapted.
    # Still needs the official Create 6.0.10 (1.21.1) jar in .minecraft\create_original.
    @{ Repo = "KrisKreemurr/quasar-create"; Branch = $Branch;           Artifact = "quasar-create-$Mc";
       Take = @("create-$Mc-*.jar");
       Remove = @("create-adapted-*.jar", "create-26.*.jar") },
    # Sound Physics Remastered fork (GPL-3.0, henkelmax): Immersive Portals level-swap fix; later jukebox filter, Create Doppler.
    @{ Repo = "KrisKreemurr/quasar-sound-physics-remastered"; Branch = $Branch; Artifact = "quasar-sound-physics-remastered-$Mc";
       Take = @("sound-physics-remastered*.jar");
       Remove = @("sound-physics-remastered*.jar", "sound_physics_perfected*.jar") },
    # Fairy Lights fork (MIT, lucalabs-de/FairyLightsFabric).
    @{ Repo = "KrisKreemurr/quasar-fairylights"; Branch = $Branch;      Artifact = "quasar-fairylights";
       Take = @("QuasarFairyLights-neoforge-*.jar");
       Remove = @("QuasarFairyLights*.jar", "fairylights*.jar", "fairy-lights*.jar") },
    # Plasmo Voice fork (LGPL-3.0): base for our voice chat (walkie-talkies, radios).
    @{ Repo = "KrisKreemurr/quasar-plasmo-voice"; Branch = $Branch;     Artifact = "quasar-plasmo-voice-$Mc"; Workflow = "quasar-build.yml";
       Take = @("plasmovoice-neoforge-$Mc-*.jar");
       Remove = @("plasmovoice*.jar", "PlasmoVoice*.jar", "plasmo-voice*.jar") },
    # Immersive Paintings fork (GPL-3.0, Luke100000). Needs Fzzy Config for NeoForge 26.4 in mods.
    @{ Repo = "KrisKreemurr/quasar-immersivepaintings"; Branch = $Branch; Artifact = "quasar-immersivepaintings-$Mc"; Workflow = "quasar-build.yml";
       Take = @("immersive_paintings-neoforge-*.jar");
       Remove = @("immersive_paintings*.jar", "immersive-paintings*.jar", "ImmersivePaintings*.jar") },
    # No Chat Reports fork (WTFPL, Aizistral): chat stays unsigned/unreportable.
    @{ Repo = "KrisKreemurr/quasar-no-chat-reports"; Branch = $Branch;  Artifact = "quasar-nochatreports-$Mc";
       Take = @("NoChatReports-NEOFORGE-MC$Mc-*.jar");
       Remove = @("NoChatReports*.jar", "nochatreports*.jar") },
    # FerriteCore fork (MIT, malte0811): memory savings for block states and models.
    @{ Repo = "KrisKreemurr/quasar-ferritecore"; Branch = $Branch;      Artifact = "quasar-ferritecore-$Mc"; Workflow = "build.yaml";
       Take = @("ferritecore-*-neoforge.jar");
       Remove = @("ferritecore*.jar", "FerriteCore*.jar") }
    # FrameGen fork (KrisKreemurr/quasar-framegen) is shelved (2026-12-14): not installed, and removed below.
)

# Shelved mods: deleted from the mods folder on every update until they come back into $sources.
$retired = @("framegen*.jar", "FrameGen*.jar")
foreach ($pattern in $retired) {
    Get-ChildItem $Mods -Filter $pattern | ForEach-Object { Write-Host "   - $($_.Name) (shelved)" -ForegroundColor Yellow; Remove-Item $_.FullName -Force }
}

$temp = Join-Path $env:TEMP "quasar-mods-update"

foreach ($s in $sources) {
    Write-Host "== $($s.Repo) ($($s.Branch))" -ForegroundColor Cyan
    $workflow = if ($s.Workflow) { $s.Workflow } else { "build.yml" }
    $runId = gh run list -R $s.Repo -b $s.Branch -w $workflow --status success -L 1 --json databaseId -q ".[0].databaseId"
    if (-not $runId) { Write-Host "   no successful build found, skipping" -ForegroundColor Yellow; continue }

    if (Test-Path $temp) { Remove-Item $temp -Recurse -Force }
    gh run download $runId -R $s.Repo -n $s.Artifact -D $temp
    if ($LASTEXITCODE -ne 0) { Write-Host "   download failed, skipping" -ForegroundColor Yellow; continue }

    $new = @()
    foreach ($pattern in $s.Take) {
        $new += Get-ChildItem $temp -Recurse -Filter $pattern | Where-Object { $_.Name -notmatch "-(sources|dev|all|javadoc|slim|remapped)\.jar$" }
    }
    if ($new.Count -eq 0) { Write-Host "   no jars in that build, skipping" -ForegroundColor Yellow; continue }

    foreach ($pattern in $s.Remove) {
        Get-ChildItem $Mods -Filter $pattern | ForEach-Object { Write-Host "   - $($_.Name)"; Remove-Item $_.FullName -Force }
    }
    foreach ($jar in $new) {
        Copy-Item $jar.FullName $Mods -Force
        Write-Host "   + $($jar.Name)  (build $runId)" -ForegroundColor Green
    }
}

if (Test-Path $temp) { Remove-Item $temp -Recurse -Force }
# Jars we don't build (Fzzy Config, Cloth Config, ...) have to be swapped by hand: point out any left from an older version.
$old = Get-ChildItem $Mods -Filter "*.jar" | Where-Object { $_.Name -match "26\.[0-9]" -and $_.Name -notmatch [regex]::Escape($Mc) }
if ($old) {
    Write-Host "These jars look like they're for another Minecraft version (need $Mc builds):" -ForegroundColor Yellow
    $old | ForEach-Object { Write-Host "   ? $($_.Name)" -ForegroundColor Yellow }
}
Write-Host "Done (Minecraft $Mc). Mods folder: $Mods" -ForegroundColor Cyan
