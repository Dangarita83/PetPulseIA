$src = "C:\Users\david\.gemini\antigravity\scratch\PetpulseIA\app\src\main\java\com\proyecto\putpulseia"
$dst = "C:\Users\david\.gemini\antigravity\scratch\PetpulseIA\app\src\main\java\com\proyecto\petpulseia"

Write-Host "Source directory: $src"
Write-Host "Destination directory: $dst"

if (-not (Test-Path $src)) {
    Write-Warning "Source directory does not exist!"
    exit 0
}

# Recursively copy all directories and files
Get-ChildItem -Path $src -Recurse | ForEach-Object {
    $relPath = $_.FullName.Substring($src.Length)
    $targetPath = Join-Path -Path $dst -ChildPath $relPath
    
    if ($_.PSIsContainer) {
        if (-not (Test-Path $targetPath)) {
            New-Item -ItemType Directory -Path $targetPath -Force | Out-Null
            Write-Host "Created folder: $targetPath"
        }
    } else {
        $parentDir = Split-Path -Path $targetPath -Parent
        if (-not (Test-Path $parentDir)) {
            New-Item -ItemType Directory -Path $parentDir -Force | Out-Null
        }
        Copy-Item -Path $_.FullName -Destination $targetPath -Force
        Write-Host "Copied file: $($_.FullName) -> $targetPath"
    }
}

# Delete the old folder
if (Test-Path $src) {
    Remove-Item -Path $src -Recurse -Force
    Write-Host "Deleted source directory: $src"
}

Write-Host "Done!"
