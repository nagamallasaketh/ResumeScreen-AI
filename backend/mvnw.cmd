@echo off
rem Maven Wrapper - no install needed
set "MVNW_DIR=%~dp0"
rem Strip trailing backslash (it breaks Java argument parsing)
if "%MVNW_DIR:~-1%"=="\" set "MVNW_DIR=%MVNW_DIR:~0,-1%"
if defined JAVA_HOME (
    "%JAVA_HOME%\bin\java.exe" -Dmaven.multiModuleProjectDirectory="%MVNW_DIR%" -cp "%MVNW_DIR%\.mvn\wrapper\maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain %*
) else (
    java -Dmaven.multiModuleProjectDirectory="%MVNW_DIR%" -cp "%MVNW_DIR%\.mvn\wrapper\maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain %*
)
