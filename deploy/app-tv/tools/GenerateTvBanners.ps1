# Banner TV Leanback: manifiesto main @drawable/ic_tv_banner (mismo nombre en sabores).
# - Flavor OTTIX:   ottix\res\drawable-nodpi\ic_tv_banner.png
# - Flavor VELOOX:  PNG ic_tv_banner (verde) en drawable*; logo = solo glifo (main), NUNCA foreground_art
#   (ese PNG es para adaptive icon; si se usa en el 16:9, Appstore/Biblioteca repite el wordmark "Veloox").
# Cada APK solo incluye main + su flavor; nunca se mezclan ottix y veloox en un mismo build.
# Uso: .\GenerateTvBanners.ps1
# Nota: para el adaptive foreground (tile cuadrado), usar .\GenerateVelooxForegroundArt.ps1.

param(
    [string] $LogoPng = "$PSScriptRoot\..\src\main\res\drawable-nodpi\ic_tv_launcher_fg_symbol.png",
    [string] $VelooxBannerPng = "$PSScriptRoot\brand\veloox-banner.png",
    [double] $LogoMaxHeightFraction = 0.62
)

Add-Type -AssemblyName System.Drawing

function Convert-HexToColor([string]$hex) {
    $h = $hex.TrimStart('#')
    return [System.Drawing.Color]::FromArgb(255,
        [Convert]::ToInt32($h.Substring(0, 2), 16),
        [Convert]::ToInt32($h.Substring(2, 2), 16),
        [Convert]::ToInt32($h.Substring(4, 2), 16))
}

function Save-PngSafe([System.Drawing.Bitmap]$bmp, [string]$dest) {
    $tmp = [System.IO.Path]::GetTempFileName() + ".png"
    $bmp.Save($tmp, [System.Drawing.Imaging.ImageFormat]::Png)
    $dir = Split-Path $dest -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    Copy-Item -LiteralPath $tmp -Destination $dest -Force
    Remove-Item -LiteralPath $tmp -Force -ErrorAction SilentlyContinue
}

function New-ScaledBitmapFromSource([string]$SourcePath, [int]$W, [int]$H) {
    $src = [System.Drawing.Bitmap]::FromFile((Resolve-Path $SourcePath))
    $fmt = [System.Drawing.Imaging.PixelFormat]::Format32bppRgb
    $dst = New-Object System.Drawing.Bitmap $W, $H, $fmt
    $g = [System.Drawing.Graphics]::FromImage($dst)
    $g.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceOver
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear([System.Drawing.Color]::Black)
    $g.DrawImage($src, 0, 0, $W, $H)
    $g.Dispose()
    $src.Dispose()
    return $dst
}

# Render a RGB sin canal alpha "vacío" en el fondo (ayuda a launchers TV que rellenan de negro)
# Gradiente vertical = simétrico izq/der. Logo ancho = llena el 16:9 sin “caja” chica centrada.
function New-VelooxGradientBannerBitmap(
    [int] $W,
    [int] $H,
    [string] $LogoPath,
    [double] $MaxLogoFraction = 0.62,
    [double] $MaxLogoWidthFraction = 0.78) {

    $logoSrc = [System.Drawing.Bitmap]::FromFile((Resolve-Path $LogoPath))
    $fmt = [System.Drawing.Imaging.PixelFormat]::Format32bppRgb
    $canvas = New-Object System.Drawing.Bitmap $W, $H, $fmt
    $g = [System.Drawing.Graphics]::FromImage($canvas)
    $g.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceOver
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias

    $rect = New-Object System.Drawing.Rectangle 0, 0, $W, $H
    $cStart = Convert-HexToColor "#2EB32E"
    $cEnd = Convert-HexToColor "#6CC144"
    $vGrad = [System.Drawing.Drawing2D.LinearGradientMode]::Vertical
    $brush = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect, $cStart, $cEnd, $vGrad)
    $g.FillRectangle($brush, 0, 0, $W, $H)
    $brush.Dispose()

    $maxH = [int][math]::Round($H * $MaxLogoFraction)
    $maxW = [int][math]::Round($W * $MaxLogoWidthFraction)
    $scale = [math]::Min($maxH / $logoSrc.Height, $maxW / $logoSrc.Width)
    $lw = [int][math]::Max(1, [math]::Round($logoSrc.Width * $scale))
    $lh = [int][math]::Max(1, [math]::Round($logoSrc.Height * $scale))
    $lx = [int](($W - $lw) / 2)
    $ly = [int](($H - $lh) / 2)
    $g.DrawImage($logoSrc, $lx, $ly, $lw, $lh)
    $g.Dispose()
    $logoSrc.Dispose()
    return $canvas
}

# Solo OTTIX (ruta $FlavorResRoot = ...\ottix\res)
function New-BannerSolid([string] $FlavorResRoot, [string] $BgHex) {
    $bg = Convert-HexToColor $BgHex
    $logoSrc = [System.Drawing.Bitmap]::FromFile((Resolve-Path $LogoPng))
    $out = Join-Path $FlavorResRoot "drawable-nodpi\ic_tv_banner.png"
    $W, $H = 320, 180

    $fmt = [System.Drawing.Imaging.PixelFormat]::Format32bppRgb
    $canvas = New-Object System.Drawing.Bitmap $W, $H, $fmt
    $g = [System.Drawing.Graphics]::FromImage($canvas)
    $g.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceOver
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear($bg)

    $maxH = [int][math]::Round($H * $LogoMaxHeightFraction)
    $maxW = [int][math]::Round($W * 0.42)
    $scale = [math]::Min($maxH / $logoSrc.Height, $maxW / $logoSrc.Width)
    $lw = [int][math]::Max(1, [math]::Round($logoSrc.Width * $scale))
    $lh = [int][math]::Max(1, [math]::Round($logoSrc.Height * $scale))
    $lx = [int](($W - $lw) / 2)
    $ly = [int](($H - $lh) / 2)
    $g.DrawImage($logoSrc, $lx, $ly, $lw, $lh)
    $g.Dispose()

    Save-PngSafe $canvas $out
    $canvas.Dispose()
    $logoSrc.Dispose()
    Write-Host "Wrote $out"
}

function New-VelooxBannersForFireTv([string] $FlavorResRoot, [double] $MaxLogoFrac) {
    $bannerSource = (Resolve-Path $VelooxBannerPng).Path
    # 16:9 en cada bucket; sin drawable-nodpi (evita bitmap 320px usado 1:1 en TV alta → bandas grises).
    $scales = @(
        @{ Dir = "drawable";        W = 320;   H = 180 },
        @{ Dir = "drawable-hdpi";   W = 480;   H = 270 },
        @{ Dir = "drawable-xhdpi";  W = 640;   H = 360 },
        @{ Dir = "drawable-xxhdpi"; W = 960;   H = 540 },
        @{ Dir = "drawable-xxxhdpi"; W = 1280; H = 720 }
    )

    foreach ($s in $scales) {
        $outDir = Join-Path $FlavorResRoot $s.Dir
        if (-not (Test-Path $outDir)) { New-Item -ItemType Directory -Path $outDir -Force | Out-Null }
        $out = Join-Path $outDir "ic_tv_banner.png"
        $bmp = New-ScaledBitmapFromSource -SourcePath $bannerSource -W $s.W -H $s.H
        Save-PngSafe $bmp $out
        $bmp.Dispose()
        Write-Host "Wrote $out ($($s.W)x$($s.H))"
    }
}

$base = Join-Path $PSScriptRoot "..\src"
New-VelooxBannersForFireTv -FlavorResRoot (Join-Path $base "veloox\res") -MaxLogoFrac $LogoMaxHeightFraction
# Ottix: 320x180 en drawable-nodpi.
$ottixRoot = Join-Path $base "ottix\res"
New-BannerSolid $ottixRoot "#0F172A"
Write-Host "Done."
