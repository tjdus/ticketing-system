#!/bin/sh

##############################################################################
# Gradle start up script for UN*X
##############################################################################

# Determine the Java command to use to start the JVM.
if [ -n "$JAVA_HOME" ] ; then
    JAVACMD="$JAVA_HOME/bin/java"
    if [ ! -x "$JAVACMD" ] ; then
        echo "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME" >&2
        exit 1
    fi
else
    JAVACMD=java
fi

# Locate the script itself, resolving symlinks
SCRIPT="$0"
while [ -h "$SCRIPT" ]; do
    SCRIPT_LINK=$(ls -ld "$SCRIPT")
    SCRIPT_LINK=$(expr "$SCRIPT_LINK" : '.*-> \(.*\)$')
    if expr "$SCRIPT_LINK" : '/.*' > /dev/null; then
        SCRIPT="$SCRIPT_LINK"
    else
        SCRIPT=$(dirname "$SCRIPT")/"$SCRIPT_LINK"
    fi
done

# Set APP_HOME to the directory containing this script
APP_HOME=$(cd "$(dirname "$SCRIPT")" && pwd)

# Set classpath to the wrapper jar
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

# Execute Gradle
exec "$JAVACMD" \
    "-Dorg.gradle.appname=gradlew" \
    -classpath "$CLASSPATH" \
    org.gradle.wrapper.GradleWrapperMain \
    "$@"
