@echo off
chcp 65001 >nul
cd /d "%~dp0"
robocopy "_infra\github" ".github" /E /XC /XN /XO /NFL /NDL /NJH /NJS >nul
robocopy "_infra\mvn" ".mvn" /E /XC /XN /XO /NFL /NDL /NJH /NJS >nul
echo Готово: відсутні файли додано в .github і .mvn. Теку _infra тепер можна видалити.
pause
