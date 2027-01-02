@echo off
setlocal

cd /d "%~dp0"

mvn install:install-file ^
  -Dfile=..\cat-client\target\cat-client-4.4.0-SNAPSHOT.jar ^
  -DpomFile=..\cat-client\target\pom.xml
