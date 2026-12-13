#!/bin/bash
# Tests backend Scolaria — reprise sur cache .m2 entre tentatives
set -u
cd /home/z/my-project/backend || exit 1
export JAVA_HOME=/home/z/my-project/tools/jdk-21.0.13.1+2
export PATH="$JAVA_HOME/bin:$PATH"
/home/z/my-project/tools/apache-maven-3.9.9/bin/mvn -Dmaven.repo.local=/home/z/my-project/.m2/repository -B test 2>&1 | tail -60
echo "EXIT_CODE=$?"
