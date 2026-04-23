# Banner de prueba: rojo puro 320x180 (solo veloox, para comprobar qué asset usa el mosaico).
param(
    [string] $OutDir = "$PSScriptRoot\..\src\veloox\res\drawable-nodpi"
)
Add-Type -AssemblyName System.Drawing
$w, $h = 320, 180
$bmp = New-Object System.Drawing.Bitmap $w, $h
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.Clear([System.Drawing.Color]::FromArgb(255, 255, 0, 0))
$g.Dispose()
if (-not (Test-Path $OutDir)) { New-Item -ItemType Directory -Path $OutDir -Force | Out-Null }
$dest = Join-Path $OutDir "ic_tv_banner.png"
$tmp = [System.IO.Path]::GetTempFileName() + ".png"
$bmp.Save($tmp, [System.Drawing.Imaging.ImageFormat]::Png)
$bmp.Dispose()
Copy-Item -LiteralPath $tmp -Destination $dest -Force
Remove-Item -LiteralPath $tmp -Force
Write-Host "Wrote $dest"
