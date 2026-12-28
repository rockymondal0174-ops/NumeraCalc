@echo off
set KEYSTORE_PATH=numera-release.jks
set KEY_ALIAS=numera-release
echo Generating 4096-bit RSA release keystore at %KEYSTORE_PATH%
keytool -genkeypair -v -keystore %KEYSTORE_PATH% -alias %KEY_ALIAS% -keyalg RSA -keysize 4096 -validity 10000
echo.
echo Copy keystore.properties.template to keystore.properties, fill passwords, then run:
echo   gradlew.bat assembleRelease bundleRelease
