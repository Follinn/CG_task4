#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mvn "$@" package
lib="$HOME/.m2/repository/org/openjfx"
dest=target/Vertex
mkdir -p "$dest/lib"
for component in base graphics controls; do
    cp "$lib/javafx-$component/18.0.1/javafx-$component-18.0.1-linux.jar" "$dest/lib/"
done
cp target/vertex-studio-1.0.jar "$dest/lib/"
if [ ! -x "$dest/runtime/bin/java" ]; then
    jlink --add-modules java.base,java.xml,java.desktop,java.logging,java.prefs,jdk.unsupported,jdk.unsupported.desktop,jdk.localedata,java.management,java.scripting \
          --strip-debug --no-header-files --no-man-pages --include-locales=en,ru --output "$dest/runtime"
fi
cat > "$dest/Vertex" <<'RUN'
#!/usr/bin/env bash
set -eu
base="$(cd "$(dirname "$0")" && pwd)"
exec "$base/runtime/bin/java" -Dprism.order=sw -Djavafx.cachedir="${XDG_CACHE_HOME:-$HOME/.cache}/vertex/fx" \
    --module-path "$base/lib" --add-modules javafx.controls -cp "$base/lib/vertex-studio-1.0.jar" com.cgvsu.Main "$@"
RUN
chmod +x "$dest/Vertex"
tar -C target -czf target/Vertex-Linux-x64.tar.gz Vertex
