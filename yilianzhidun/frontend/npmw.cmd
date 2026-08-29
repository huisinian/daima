@echo off
setlocal

set "PATH=%~dp0..\node_modules\.bin;%PATH%"

npm.cmd %*