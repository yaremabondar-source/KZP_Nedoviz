@echo off
rem Switch the console to UTF-8 so Ukrainian text is shown correctly, then run the app.
chcp 65001 >nul
java -jar "%~dp0target\kzp-parcels-1.4.0.jar" %*
