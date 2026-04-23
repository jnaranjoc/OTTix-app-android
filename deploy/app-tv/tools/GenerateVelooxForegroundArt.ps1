# Genera el foreground adaptive de Veloox desde el banner maestro.
# Fuente: tools\brand\veloox-banner.png
# Destino: src\veloox\res\drawable-nodpi\ic_tv_launcher_foreground_art.png (1080x597, con alpha)
# Uso: .\GenerateVelooxForegroundArt.ps1

param(
    [string] $SourcePng = "$PSScriptRoot\brand\veloox-banner.png",
    [string] $OutPng = "$PSScriptRoot\..\src\veloox\res\drawable-nodpi\ic_tv_launcher_foreground_art.png",
    [int] $OutWidth = 1080,
    [int] $OutHeight = 597
)

Add-Type -AssemblyName System.Drawing

function Save-PngSafe([System.Drawing.Bitmap]$bmp, [string]$dest) {
    $tmp = [System.IO.Path]::GetTempFileName() + ".png"
    $bmp.Save($tmp, [System.Drawing.Imaging.ImageFormat]::Png)
    $dir = Split-Path $dest -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    Copy-Item -LiteralPath $tmp -Destination $dest -Force
    Remove-Item -LiteralPath $tmp -Force -ErrorAction SilentlyContinue
}

$srcPath = (Resolve-Path $SourcePng).Path
$src = [System.Drawing.Bitmap]::FromFile($srcPath)
$dst = New-Object System.Drawing.Bitmap $OutWidth, $OutHeight, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($dst)
$g.Clear([System.Drawing.Color]::Transparent)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.DrawImage($src, 0, 0, $OutWidth, $OutHeight)
$g.Dispose()
$src.Dispose()

Save-PngSafe $dst $OutPng
$dst.Dispose()
Write-Host "Wrote $OutPng ($OutWidth x $OutHeight) from $srcPath"
