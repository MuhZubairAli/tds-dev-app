@echo off
rem Keeps running: plays a sound when Claude needs you (watch.bat stuck, or a message in tools\out\alert.txt)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0alert.ps1"
