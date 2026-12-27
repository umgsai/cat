# Run after clean verify. The publish job receives the exact files from the verification job.
[CmdletBinding()]
param(
    [string] $Tag,
    [string] $RepositoryUrl,
    [string] $RepositoryId = 'github'
)

$ErrorActionPreference = 'Stop'
$targetDir = Join-Path $PSScriptRoot 'target'
$client = ([xml](Get-Content -Raw -LiteralPath "$PSScriptRoot/pom.xml")).project
$version = $client.version
if ($version -cnotmatch '^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(-SNAPSHOT)?$') {
    throw "Invalid Java client version $version"
}
if ($Tag -or $RepositoryUrl) {
    if ($version.EndsWith('-SNAPSHOT') -or $Tag -cne "java-client-v$version") {
        throw "Release tag '$Tag' must match a stable client version (found $version)"
    }
}

$pom = ([xml](Get-Content -Raw -LiteralPath "$targetDir/pom.xml")).project
if ($pom.groupId -cne 'com.dianping.cat' -or $pom.artifactId -cne 'cat-client' -or $pom.version -cne $version) {
    throw 'Packaged POM does not match the standalone Java client'
}
if ($pom.dependencies.dependency.groupId -contains 'io.netty') {
    throw 'Expected a dependency-reduced POM with private Netty classes'
}

$name = "cat-client-$version"
$files = @("$name.jar", "$name-sources.jar", "$name-javadoc.jar", 'pom.xml')
$checksums = foreach ($file in $files) {
    $digest = Get-FileHash -Algorithm SHA256 -LiteralPath "$targetDir/$file"
    "$($digest.Hash.ToLowerInvariant())  $file"
}
$manifest = Join-Path $targetDir 'SHA256SUMS'
if (!$RepositoryUrl) {
    $checksums | Set-Content -LiteralPath $manifest -Encoding ascii
    $checksums
    return
}

if (Compare-Object $checksums (Get-Content -LiteralPath $manifest) -CaseSensitive -SyncWindow 0) {
    throw 'Release files differ from the verified artifacts'
}
$deployArgs = @(
    '-B', '-ntp', '-f', "$PSScriptRoot/pom.xml",
    'org.apache.maven.plugins:maven-deploy-plugin:3.1.4:deploy-file',
    "-DrepositoryId=$RepositoryId", "-Durl=$RepositoryUrl",
    "-DpomFile=$targetDir/pom.xml", "-Dfile=$targetDir/$name.jar",
    "-Dsources=$targetDir/$name-sources.jar", "-Djavadoc=$targetDir/$name-javadoc.jar"
)
& mvn @deployArgs
if ($LASTEXITCODE -ne 0) {
    throw "Maven deployment failed with exit code $LASTEXITCODE"
}
