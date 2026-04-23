# Genera ic_tv_launcher_fg_symbol.png: glifo blanco sobre alpha (fuente: ic_tv_launcher_art_source.png)
# para adaptive icon (fondo = @color/ic_launcher_background). Requiere System.Drawing.

param(
    [string] $SourcePng = "$PSScriptRoot\ic_tv_launcher_art_source.png",
    [string] $OutPng = "$PSScriptRoot\..\src\main\res\drawable-nodpi\ic_tv_launcher_fg_symbol.png",
    [int] $CanvasSize = 1080,
    [double] $LogoMaxFraction = 0.66
)

Add-Type -AssemblyName System.Drawing

function Test-IsGreenBackground([System.Drawing.Color]$c) {
    if ($c.A -lt 40) { return $false }
    # Blanco del logo
    if ($c.R -gt 195 -and $c.G -gt 195 -and $c.B -gt 195) { return $false }
    # Verde de la tarjeta / gradiente
    if ($c.G -gt $c.R + 18 -and $c.G -gt $c.B + 10 -and $c.G -gt 85) { return $true }
    if ($c.G -gt 100 -and $c.R -lt 120 -and $c.B -lt 120) { return $true }
    return $false
}

function Get-ForegroundColor([System.Drawing.Color]$c) {
    if ($c.A -lt 40) {
        return [System.Drawing.Color]::FromArgb(0, 255, 255, 255)
    }
    if (Test-IsGreenBackground $c) {
        return [System.Drawing.Color]::FromArgb(0, 255, 255, 255)
    }
    # Glifo: unificar a blanco opaco (anti-alias suave)
    $a = [int]$c.A
    if ($c.R -gt 160 -and $c.G -gt 160 -and $c.B -gt 160) {
        return [System.Drawing.Color]::FromArgb($a, 255, 255, 255)
    }
    return [System.Drawing.Color]::FromArgb(0, 255, 255, 255)
}

$src = [System.Drawing.Bitmap]::FromFile($SourcePng)
$w = $src.Width
$h = $src.Height
$cut = New-Object System.Drawing.Bitmap $w, $h

for ($y = 0; $y -lt $h; $y++) {
    for ($x = 0; $x -lt $w; $x++) {
        $c = $src.GetPixel($x, $y)
        $cut.SetPixel($x, $y, (Get-ForegroundColor $c))
    }
}

$minX = $w; $minY = $h; $maxX = 0; $maxY = 0
$hasAny = $false
for ($y = 0; $y -lt $h; $y++) {
    for ($x = 0; $x -lt $w; $x++) {
        $c = $cut.GetPixel($x, $y)
        if ($c.A -gt 20) {
            $hasAny = $true
            if ($x -lt $minX) { $minX = $x }
            if ($y -lt $minY) { $minY = $y }
            if ($x -gt $maxX) { $maxX = $x }
            if ($y -gt $maxY) { $maxY = $y }
        }
    }
}

if (-not $hasAny) {
    Write-Error "No quedó ningún píxel opaco tras quitar el verde."
    $src.Dispose(); $cut.Dispose()
    exit 1
}

$bw = $maxX - $minX + 1
$bh = $maxY - $minY + 1
$crop = New-Object System.Drawing.Bitmap $bw, $bh
for ($y = 0; $y -lt $bh; $y++) {
    for ($x = 0; $x -lt $bw; $x++) {
        $crop.SetPixel($x, $y, $cut.GetPixel($x + $minX, $y + $minY))
    }
}

$targetMax = [int][math]::Round($CanvasSize * $LogoMaxFraction)
$scale = [math]::Min($targetMax / $bw, $targetMax / $bh)
$nw = [int][math]::Max(1, [math]::Round($bw * $scale))
$nh = [int][math]::Max(1, [math]::Round($bh * $scale))

$scaled = New-Object System.Drawing.Bitmap $nw, $nh
$g = [System.Drawing.Graphics]::FromImage($scaled)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
$g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$rect = New-Object System.Drawing.Rectangle 0, 0, $nw, $nh
$g.DrawImage($crop, $rect)
$g.Dispose()

$out = New-Object System.Drawing.Bitmap $CanvasSize, $CanvasSize
$go = [System.Drawing.Graphics]::FromImage($out)
$go.Clear([System.Drawing.Color]::FromArgb(0, 0, 0, 0))
$go.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$ox = [int](($CanvasSize - $nw) / 2)
$oy = [int](($CanvasSize - $nh) / 2)
$go.DrawImage($scaled, $ox, $oy, $nw, $nh)
$go.Dispose()

$dir = Split-Path $OutPng -Parent
if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
$tmp = [System.IO.Path]::GetTempFileName() + ".png"
$out.Save($tmp, [System.Drawing.Imaging.ImageFormat]::Png)
Copy-Item -LiteralPath $tmp -Destination $OutPng -Force
Remove-Item -LiteralPath $tmp -Force -ErrorAction SilentlyContinue

Write-Host "OK -> $OutPng (${CanvasSize}x${CanvasSize}, logo ~$([int]($LogoMaxFraction*100))% max)"
$src.Dispose(); $cut.Dispose(); $crop.Dispose(); $scaled.Dispose(); $out.Dispose()
