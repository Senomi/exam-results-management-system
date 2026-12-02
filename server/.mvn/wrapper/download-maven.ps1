param(
    [Parameter(Mandatory = $true)]
    [string]$Version,

    [Parameter(Mandatory = $true)]
    [string]$Destination
)

$ErrorActionPreference = 'Stop'

$distributionName = "apache-maven-$Version"
$mavenCommand = Join-Path (Join-Path $Destination $distributionName) 'bin\mvn.cmd'
if (Test-Path -LiteralPath $mavenCommand) {
    exit 0
}

$archivePath = Join-Path $Destination "$distributionName-bin.zip"
$downloadUrl = "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$Version/$distributionName-bin.zip"

try {
    New-Item -ItemType Directory -Path $Destination -Force | Out-Null
    Invoke-WebRequest -Uri $downloadUrl -OutFile $archivePath
    Expand-Archive -LiteralPath $archivePath -DestinationPath $Destination -Force

    if (-not (Test-Path -LiteralPath $mavenCommand)) {
        throw "The downloaded Maven distribution did not contain bin\mvn.cmd."
    }
}
finally {
    if (Test-Path -LiteralPath $archivePath) {
        Remove-Item -LiteralPath $archivePath -Force
    }
}
