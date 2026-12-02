@echo off
cd /d "%~dp0"
if not exist bin mkdir bin
echo Mengompilasi MixuePOS...
javac -encoding UTF-8 -d bin -cp "lib\postgresql-42.7.14.jar" --module-path "C:\Users\Wira\javafx\javafx-sdk-27\lib" --add-modules javafx.controls,javafx.fxml src\model\*.java src\dao\*.java src\gui\*.java src\cli\*.java src\App.java
if errorlevel 1 (
    echo Kompilasi gagal!
    pause
    exit /b 1
)
copy /y "src\gui\mixue.css" "bin\gui\mixue.css" >nul
echo Menjalankan MixuePOS GUI...
java -cp "bin;lib\postgresql-42.7.14.jar" --module-path "C:\Users\Wira\javafx\javafx-sdk-27\lib" --add-modules javafx.controls,javafx.fxml --enable-native-access=javafx.graphics App
pause
