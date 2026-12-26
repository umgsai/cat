@echo off
setlocal

cd /d "%~dp0"

mvn install:install-file ^
  -Dfile=..\cat-client\target\cat-client-4.2.0.jar ^
  -DpomFile=..\cat-client\target\pom.xml
