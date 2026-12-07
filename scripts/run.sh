#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
chapter="${1:-chapter-01-chat}"
module="$chapter"
profile=()
case "$chapter" in
  chapter-1[5-9]|chapter-20) module=advance-chapters; profile=("--spring.profiles.active=$chapter");;
  chapter-*) ;;
  *) echo '请传入章节目录，例如 chapter-01-chat 或 chapter-15' >&2; exit 2;;
esac
[[ -f "$module/pom.xml" ]] || { echo '章节不存在' >&2; exit 2; }
if [[ -f .env ]]; then set -a; source .env; set +a; fi
if [[ "$chapter" != chapter-10-mcp-server && "$chapter" != chapter-18 && ( -z "${ZHIPU_API_KEY:-}" || "${ZHIPU_API_KEY:-}" == replace-me ) ]]; then
 echo '请先在 .env 或环境变量中设置 ZHIPU_API_KEY' >&2; exit 2
fi
if [[ -n "${MAVEN_CMD:-}" ]]; then mvn_cmd="$MAVEN_CMD"
elif command -v mvn >/dev/null; then mvn_cmd=mvn
elif [[ -x /Users/simon/Developer/apache-maven-3.6.3/bin/mvn ]]; then mvn_cmd=/Users/simon/Developer/apache-maven-3.6.3/bin/mvn
else echo '未找到 Maven，请设置 MAVEN_CMD=/绝对路径/bin/mvn' >&2; exit 2; fi
java_cmd=java
if [[ -n "${JAVA_HOME:-}" ]]; then java_cmd="$JAVA_HOME/bin/java"; fi
if [[ "$module" == advance-chapters ]]; then
  "$mvn_cmd" -Padvanced -pl "$module" -am package -DskipTests
  exec "$java_cmd" -jar "$module/target/$module-1.0.0-SNAPSHOT.jar" "${profile[@]}"
fi
"$mvn_cmd" -pl "$module" -am package -DskipTests
exec "$java_cmd" -jar "$module/target/$module-1.0.0-SNAPSHOT.jar"
