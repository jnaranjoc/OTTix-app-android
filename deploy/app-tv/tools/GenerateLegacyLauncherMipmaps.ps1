# Genera mipmap-*/ic_launcher.png (fallback API < 26 y launchers TV que ignoran adaptive).
# Lienzo = color de marca liso + glifo blanco centrado (sin “recuadro” verde).
# Uso: .\GenerateLegacyLauncherMipmaps.ps1

param(
    [string] $LogoPng = "$PSScriptRoot\..\src\main\res\drawable-nodpi\ic_tv_launcher_fg_symbol.png",
    # Para mipmap legacy en TV, usar glifo limpio con alpha (sin recuadro redondeado embebido).
    [string] $VelooxIconPng = "$PSScriptRoot\..\src\main\res\drawable-nodpi\ic_tv_launcher_fg_symbol.png",
    [double] $LogoMaxFraction = 0.64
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

function New-MipmapSet([string]$FlavorResRoot, [string]$BgHex, [string]$LogoPath) {
    $bg = Convert-HexToColor $BgHex
    $logoSrc = [System.Drawing.Bitmap]::FromFile((Resolve-Path $LogoPath))

    $map = @{
        "mipmap-mdpi"    = 48
        "mipmap-hdpi"    = 72
        "mipmap-xhdpi"   = 96
        "mipmap-xxhdpi"  = 144
        "mipmap-xxxhdpi" = 192
    }

    foreach ($entry in $map.GetEnumerator()) {
        $folder = $entry.Key
        $dim = $entry.Value
        $out = Join-Path $FlavorResRoot "$folder\ic_launcher.png"

        $canvas = New-Object System.Drawing.Bitmap $dim, $dim
        $g = [System.Drawing.Graphics]::FromImage($canvas)
        $g.Clear($bg)
        $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
        $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias

        $maxLogo = [int][math]::Round($dim * $LogoMaxFraction)
        $scale = [math]::Min($maxLogo / $logoSrc.Width, $maxLogo / $logoSrc.Height)
        $lw = [int][math]::Max(1, [math]::Round($logoSrc.Width * $scale))
        $lh = [int][math]::Max(1, [math]::Round($logoSrc.Height * $scale))
        $lx = [int](($dim - $lw) / 2)
        $ly = [int](($dim - $lh) / 2)
        $g.DrawImage($logoSrc, $lx, $ly, $lw, $lh)
        $g.Dispose()

        Save-PngSafe $canvas $out
        $roundOut = Join-Path $FlavorResRoot "$folder\ic_launcher_round.png"
        Save-PngSafe $canvas $roundOut
        $canvas.Dispose()
        Write-Host "Wrote $out"
        Write-Host "Wrote $roundOut"
    }
    $logoSrc.Dispose()
}

$base = Join-Path $PSScriptRoot "..\src"
# Veloox: mismo tono medio que el degradado del adaptive (evitar #0D4F3C oscuro en API < 26 / launchers que usan PNG).
New-MipmapSet (Join-Path $base "veloox\res") "#4CB848" $VelooxIconPng
New-MipmapSet (Join-Path $base "ottix\res") "#0F172A" $LogoPng
Write-Host "Done."
