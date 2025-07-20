@echo off
REM Custom Maven Launcher to Fix SSL Certificate Issues
echo ========================================
echo Custom Maven SSL Certificate Fix
echo ========================================

REM Set Java and Maven paths explicitly
set JAVA_CMD="C:\Program Files\Zulu\zulu-11\bin\java.exe"
set MAVEN_HOME=C:\Program Files\apache-maven-3.9.6
set MAVEN_CONF=%MAVEN_HOME%\conf

REM Clear problematic Java options
set _JAVA_OPTIONS=

REM Set Maven options for SSL bypass
set MAVEN_OPTS=-Dmaven.wagon.http.ssl.insecure=true -Dmaven.wagon.http.ssl.allowall=true -Dmaven.wagon.http.ssl.ignore.validity.dates=true -Dmaven.wagon.http.pool=false -Xms512m -Xmx2048m

REM Set Maven classpath
set CLASSWORLDS_LAUNCHER=org.codehaus.plexus.classworlds.launcher.Launcher
set MAVEN_CLASSPATH=%MAVEN_HOME%\boot\plexus-classworlds-*.jar

REM Echo settings for debugging
echo Java Command: %JAVA_CMD%
echo Maven Home: %MAVEN_HOME%
echo Maven Options: %MAVEN_OPTS%
echo Working Directory: %cd%

REM Run Maven with explicit paths and SSL bypass
%JAVA_CMD% %MAVEN_OPTS% -classpath "%MAVEN_HOME%\boot\plexus-classworlds-2.7.0.jar" "-Dclassworlds.conf=%MAVEN_HOME%\bin\m2.conf" "-Dmaven.home=%MAVEN_HOME%" "-Dlibrary.jansi.path=%MAVEN_HOME%\lib\jansi-native" "-Dmaven.multiModuleProjectDirectory=%cd%" %CLASSWORLDS_LAUNCHER% %*
