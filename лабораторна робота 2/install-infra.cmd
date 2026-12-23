@echo off
rem Копіює службові файли GitHub і Maven Wrapper у приховані теки .github і .mvn.
rem Віддалений помічник не може записувати в .github і .mvn, тому їх розміщено в _infra.
rem Наявні файли НЕ перезаписуються (/XC /XN /XO), додаються лише відсутні.
chcp 65001 >nul
cd /d "%~dp0"
robocopy "_infra\github" ".github" /E /XC /XN /XO /NFL /NDL /NJH /NJS >nul
robocopy "_infra\mvn" ".mvn" /E /XC /XN /XO /NFL /NDL /NJH /NJS >nul
echo Готово: відсутні файли додано в .github і .mvn. Теку _infra тепер можна видалити.
pause
