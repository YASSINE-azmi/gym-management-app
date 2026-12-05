# Builds a self-contained Windows app (Java included) so the gym PC needs nothing installed.
# Output: target\dist\GymManagement\GymManagement.exe  and  target\dist\GymManagement-<version>.zip
# Usage (from the project folder):  powershell -ExecutionPolicy Bypass -File scripts\package.ps1
# shortcut: makes a portable folder + zip, not a setup .exe/.msi (that needs the WiX Toolset installed);
#           add "--type exe" to the jpackage call once WiX is installed if an installer is wanted.

$ErrorActionPreference = 'Stop'
$version = '2.0'   # shown in Windows file properties and in the zip name
Set-Location (Split-Path $PSScriptRoot)   # project root

function Invoke-Step([string]$what, [scriptblock]$cmd) {
    Write-Host "==> $what"
    & $cmd
    if ($LASTEXITCODE -ne 0) { throw "$what failed (exit code $LASTEXITCODE)" }
}

$javaHome = ((cmd /c "java -XshowSettings:properties -version 2>&1") | Select-String 'java.home').ToString().Split('=')[1].Trim()
$jlink = Join-Path $javaHome 'bin\jlink.exe'
$jpackage = Join-Path $javaHome 'bin\jpackage.exe'
if (-not (Test-Path $jpackage)) { throw "jpackage not found in $javaHome. A full JDK 25 is required." }

# Only remove this script's own outputs: a full "mvn clean" often fails here because OneDrive locks files in target\
Remove-Item -Recurse -Force target\libs, target\appmods, target\runtime, target\dist -ErrorAction SilentlyContinue
Remove-Item -Force target\gym-management-app-*.jar -ErrorAction SilentlyContinue

Invoke-Step 'Build and test' { .\mvnw.cmd -B -q package }
Invoke-Step 'Copy libraries' { .\mvnw.cmd -B -q dependency:copy-dependencies '-DincludeScope=runtime' '-DoutputDirectory=target/libs' }

# JavaFX goes into the Java runtime (java.sql.rowset is required by the sqlite-jdbc module); the app jar and the other libraries stay as application modules.
# The plain javafx-*.jar files (no "-win") are empty placeholders and must be skipped.
$fxJars = (Get-ChildItem target\libs -Filter 'javafx-*-win.jar').FullName -join ';'
New-Item -ItemType Directory -Force target\appmods | Out-Null
Copy-Item target\gym-management-app-*.jar target\appmods
# every other library (SQLite, ZXing, ...) stays an application module next to the app
Get-ChildItem target\libs -Filter *.jar | Where-Object Name -notlike 'javafx-*' | Copy-Item -Destination target\appmods

Invoke-Step 'Create Java runtime (jlink)' {
    & $jlink --module-path $fxJars `
        --add-modules 'javafx.controls,javafx.fxml,java.sql,java.sql.rowset,java.logging' `
        --strip-debug --no-header-files --no-man-pages `
        --output target\runtime
}

Invoke-Step 'Create app (jpackage)' {
    & $jpackage --type app-image --name GymManagement --app-version $version `
        --icon src\main\resources\com\gym\icons\app.ico `
        --dest target\dist `
        --runtime-image target\runtime `
        --module-path target\appmods `
        --module com.gym/com.gym.App `
        --java-options '--enable-native-access=javafx.graphics,org.xerial.sqlitejdbc'
}

Compress-Archive -Path target\dist\GymManagement -DestinationPath "target\dist\GymManagement-$version.zip" -Force
Write-Host "Done: target\dist\GymManagement\GymManagement.exe and target\dist\GymManagement-$version.zip"
