# Draws the app logo (white dumbbell on a blue rounded square) with Windows' built-in drawing library.
# Writes PNGs used inside the app and app.ico used for GymManagement.exe, into src\main\resources\com\gym\icons\.
# Usage (from the project folder):  powershell -ExecutionPolicy Bypass -File scripts\make-icon.ps1

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
Set-Location (Split-Path $PSScriptRoot)
$out = 'src\main\resources\com\gym\icons'
New-Item -ItemType Directory -Force $out | Out-Null

function New-RoundRect([float]$x, [float]$y, [float]$w, [float]$h, [float]$r) {
    $p = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = 2 * $r
    $p.AddArc($x, $y, $d, $d, 180, 90)
    $p.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $p.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90)
    $p.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $p.CloseFigure()
    return $p
}

# Master drawing on a 256 x 256 grid; smaller sizes are drawn from the same shapes, scaled.
function Draw-Logo([int]$size) {
    $bmp = New-Object System.Drawing.Bitmap $size, $size, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = 'AntiAlias'
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.ScaleTransform($size / 256.0, $size / 256.0)

    $blue = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 30, 136, 229))   # #1e88e5, the app accent
    $white = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::White)
    $g.FillPath($blue, (New-RoundRect 0 0 256 256 52))

    # dumbbell: bar, two big plates, two small outer plates (symmetric)
    $g.FillPath($white, (New-RoundRect 78 116 100 24 6))     # bar
    $g.FillPath($white, (New-RoundRect 50 66 32 124 10))     # left big plate
    $g.FillPath($white, (New-RoundRect 174 66 32 124 10))    # right big plate
    $g.FillPath($white, (New-RoundRect 26 92 26 72 8))       # left small plate
    $g.FillPath($white, (New-RoundRect 204 92 26 72 8))      # right small plate

    $g.Dispose()
    return $bmp
}

$sizes = 16, 24, 32, 48, 64, 128, 256
$pngs = @{}
foreach ($s in $sizes) {
    $bmp = Draw-Logo $s
    $ms = New-Object System.IO.MemoryStream
    $bmp.Save($ms, [System.Drawing.Imaging.ImageFormat]::Png)
    $pngs[$s] = $ms.ToArray()
    $bmp.Save((Join-Path $out "logo-$s.png"), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

# .ico = small header + one directory entry per size + the PNG bytes (PNG-in-ICO, supported since Windows Vista)
$ico = New-Object System.IO.MemoryStream
$w = New-Object System.IO.BinaryWriter $ico
$w.Write([uint16]0); $w.Write([uint16]1); $w.Write([uint16]$sizes.Count)
$offset = 6 + 16 * $sizes.Count
foreach ($s in $sizes) {
    $b = if ($s -ge 256) { 0 } else { $s }                  # 0 means 256 in the ICO format
    $w.Write([byte]$b); $w.Write([byte]$b); $w.Write([byte]0); $w.Write([byte]0)
    $w.Write([uint16]1); $w.Write([uint16]32)
    $w.Write([uint32]$pngs[$s].Length); $w.Write([uint32]$offset)
    $offset += $pngs[$s].Length
}
foreach ($s in $sizes) { $w.Write($pngs[$s]) }
$w.Flush()
[System.IO.File]::WriteAllBytes((Join-Path (Get-Location) "$out\app.ico"), $ico.ToArray())
Write-Host "Done: $out\logo-*.png and $out\app.ico"
