# shellcheck shell=bash
# Installing a real loader server outside Gradle, each download checked against the SHA-1 its maven
# lists before it's used. SOURCE this. Ported from ../Commitment d7581d7 scripts/server-jars.sh (TODO.md
# 85.G M13): NeoForge, and Quilt (85.F F.3a). Fabric and Quilt clients (85.F F.3b). Forge's server (85.H H.2) and
# client (H.3).
#
#   loader_server neoforge 26.1.0.19-beta "$REPO/run/real/neoforge/26.1/26.1.0.19-beta/server"
#   loader_server forge 26.3-66.1.0 "$REPO/run/real/forge/26.3/66.1.0/server"   # Forge's maven version, <mc>-<build>
#   QUILT_INSTALLER_VERSION=0.15.1 loader_server quilt 0.30.1 "$REPO/run/real/quilt/26.1/0.30.1/server" 26.1
#   loader_args neoforge 26.1.0.19-beta   # the argument file to hand java, relative to that dir
#   loader_client neoforge 26.1.0.19-beta "$REPO/run/real/neoforge/26.1/26.1.0.19-beta/client"   # a client (M14)
#   FABRIC_INSTALLER_VERSION=1.1.2 loader_client fabric 0.19.3 "$REPO/run/real/fabric/26.3/0.19.3/client" 26.3
#   loader_client forge 26.3-66.1.0 "$REPO/run/real/forge/26.3/66.1.0/client"   # a Forge client (H.3)
#
# Every function prints what it did to stderr and returns non-zero on failure, leaving no half-written
# file behind. Paths are absolute (the caller passes them), never relative to the shell's cwd.

NEOFORGE_MAVEN=https://maven.neoforged.net/releases/net/neoforged/neoforge
FORGE_MAVEN=https://maven.minecraftforge.net/net/minecraftforge/forge
QUILT_INSTALLER_MAVEN=https://maven.quiltmc.org/repository/release/org/quiltmc/quilt-installer
FABRIC_INSTALLER_MAVEN=https://maven.fabricmc.net/net/fabricmc/fabric-installer
# Where installer jars are kept between runs. The caller sources this after setting REPO.
INSTALLERS_DIR="${INSTALLERS_DIR:-$REPO/run/real/installers}"

# fetch_checked <url> <sha1> <dest>: downloads to <dest>.tmp and moves it into place only when the SHA-1
# matches. A <dest> that already matches is kept, and a mismatch keeps NOTHING.
fetch_checked() {
    local url="$1" sha1="$2" dest="$3"
    if [[ ! "$sha1" =~ ^[0-9a-f]{40}$ ]]; then
        echo "server-jars: no SHA-1 to check $url against (got '$sha1')" >&2
        return 1
    fi
    if [[ -f "$dest" && "$(sha1sum "$dest" | cut -d' ' -f1)" == "$sha1" ]]; then
        return 0
    fi
    mkdir -p "$(dirname "$dest")"
    echo "server-jars: downloading $url" >&2
    if ! curl -fsS --max-time 300 -o "$dest.tmp" "$url"; then
        rm -f -- "$dest.tmp"
        echo "server-jars: download failed: $url" >&2
        return 1
    fi
    if [[ "$(sha1sum "$dest.tmp" | cut -d' ' -f1)" != "$sha1" ]]; then
        rm -f -- "$dest.tmp"
        echo "server-jars: $url doesn't match its SHA-1 $sha1; not using it" >&2
        return 1
    fi
    mv -- "$dest.tmp" "$dest"
    echo "server-jars: $dest (SHA-1 $sha1)" >&2
}

# The Minecraft version a NeoForge build is for: 26.1.0.19-beta -> 26.1, 26.1.2.124 -> 26.1.2. NeoForge's
# version IS <minor>.<patch-of-minecraft>.<build>, so a `.0` patch is the bare release. Empty on anything else.
neoforge_minecraft() {  # build
    [[ "$1" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)\.[0-9]+(-beta)?$ ]] || return 0
    if [[ "${BASH_REMATCH[3]}" == 0 ]]; then
        echo "${BASH_REMATCH[1]}.${BASH_REMATCH[2]}"
    else
        echo "${BASH_REMATCH[1]}.${BASH_REMATCH[2]}.${BASH_REMATCH[3]}"
    fi
}

# loader_artifact <loader> <build>: "<maven version> <maven path without extension>" of its INSTALLER jar.
# Quilt's and Fabric's installers are versioned apart from the loader, so their rows take QUILT_INSTALLER_VERSION /
# FABRIC_INSTALLER_VERSION (the caller reads quilt_installer_version / fabric_installer_version) and refuse without
# one; the <maven version> is still the loader build. Forge's maven version names its Minecraft too (26.3-66.1.0): a
# Forge build alone implies no Minecraft version, so the caller passes both, joined.
loader_artifact() {
    case "$1" in
        neoforge) echo "$2 $NEOFORGE_MAVEN/$2/neoforge-$2" ;;
        forge)
            [[ "$2" =~ ^[0-9]+\.[0-9]+(\.[0-9]+)?-[0-9]+\.[0-9]+\.[0-9]+$ ]] \
                || { echo "server-jars: a Forge version is <mc>-<build> (e.g. 26.3-66.1.0), got '$2'" >&2; return 1; }
            echo "$2 $FORGE_MAVEN/$2/forge-$2" ;;
        quilt)
            [[ -n "${QUILT_INSTALLER_VERSION:-}" ]] \
                || { echo "server-jars: QUILT_INSTALLER_VERSION is unset (gradle.properties quilt_installer_version)" >&2; return 1; }
            echo "$2 $QUILT_INSTALLER_MAVEN/$QUILT_INSTALLER_VERSION/quilt-installer-$QUILT_INSTALLER_VERSION" ;;
        fabric)
            [[ -n "${FABRIC_INSTALLER_VERSION:-}" ]] \
                || { echo "server-jars: FABRIC_INSTALLER_VERSION is unset (gradle.properties fabric_installer_version)" >&2; return 1; }
            echo "$2 $FABRIC_INSTALLER_MAVEN/$FABRIC_INSTALLER_VERSION/fabric-installer-$FABRIC_INSTALLER_VERSION" ;;
        *) echo "server-jars: no installer for loader '$1'" >&2; return 1 ;;
    esac
}

# loader_args <loader> <build>: the argument file the installer writes, relative to the server dir (what its
# run.bat / run.sh hand java after @user_jvm_args.txt). win_args.txt under Git Bash, whose java is Windows'.
loader_args() {
    local artifact os=unix
    artifact="$(loader_artifact "$@")" || return 1
    case "$(uname -s)" in MINGW* | MSYS* | CYGWIN*) os=win ;; esac
    case "$1" in
        neoforge) echo "libraries/net/neoforged/neoforge/${artifact%% *}/${os}_args.txt" ;;
        # The same shape (Forge 66.1.0's installer: data/win_args.txt + run.bat, read 2026-10-31).
        forge) echo "libraries/net/minecraftforge/forge/${artifact%% *}/${os}_args.txt" ;;
        *) echo "server-jars: $1 has no argument file (Quilt launches quilt-server-launch.jar)" >&2; return 1 ;;
    esac
}

# loader_server <loader> <build> <dir> [<mc>]: that loader build installed as a server into <dir> (its installer
# downloads and checks the vanilla server and the libraries). Skipped when <dir> already holds that install.
# The installer jar is kept in INSTALLERS_DIR. Quilt needs <mc> (a Quilt build implies no Minecraft version) and
# leaves quilt-server-launch.jar, launched with `java -jar`; NeoForge and Forge leave the argument file loader_args
# names.
loader_server() {
    local loader="$1" build="$2" dir="$3" mc="${4:-}" artifact maven url jar stamp done_file
    artifact="$(loader_artifact "$loader" "$build")" || return 1
    maven="${artifact%% *}"
    case "$loader" in
        neoforge | forge)
            url="${artifact#* }-installer.jar"
            jar="$INSTALLERS_DIR/$loader-$maven-installer.jar"
            done_file="$(loader_args "$loader" "$build")" || return 1
            stamp="loader=$loader version=$maven" ;;
        quilt)
            [[ -n "$mc" ]] || { echo "server-jars: a Quilt server needs its Minecraft version" >&2; return 1; }
            url="${artifact#* }.jar"
            jar="$INSTALLERS_DIR/quilt-installer-$QUILT_INSTALLER_VERSION.jar"
            done_file=quilt-server-launch.jar
            stamp="loader=$loader version=$maven mc=$mc installer=$QUILT_INSTALLER_VERSION" ;;
        *) echo "server-jars: no server install for loader '$loader' (Fabric's gate 3 launches meta's server jar)" >&2; return 1 ;;
    esac
    if [[ -f "$dir/$done_file" && -f "$dir/.mcmmo-loader-install" && "$(< "$dir/.mcmmo-loader-install")" == "$stamp" ]]; then
        return 0
    fi
    fetch_checked "$url" "$(curl -fsS --max-time 30 "$url.sha1" | tr -d '[:space:]')" "$jar" || return 1
    mkdir -p "$dir"
    echo "server-jars: installing $loader $maven${mc:+ for Minecraft $mc} as a server into $dir" >&2
    local cmd=(java -jar "$jar" --installServer "$dir") wdir="$dir"
    # --install-dir takes the path in the same argument (the spelling `quilt-installer help` prints, 0.15.1), so
    # MSYS's own rewrite of a bare /c/... argument can't be relied on: hand the Windows JVM a Windows path.
    command -v cygpath >/dev/null 2>&1 && wdir="$(cygpath -w "$dir")"
    [[ "$loader" == quilt ]] && cmd=(java -jar "$jar" install server "$mc" "$build" "--install-dir=$wdir" --download-server)
    if ! "${cmd[@]}" > "$dir/../installer.log" 2>&1; then
        echo "server-jars: the $loader installer failed; see $dir/../installer.log" >&2
        return 1
    fi
    [[ -f "$dir/$done_file" ]] || { echo "server-jars: the $loader installer wrote no $done_file" >&2; return 1; }
    echo "$stamp" > "$dir/.mcmmo-loader-install"
}

# loader_client_version <loader> <build> [<mc>]: the version id the installer writes under <dir>/versions/, which
# scripts/mclaunch.py launches. Fabric's and Quilt's name the Minecraft version too, so they need <mc>. Forge's is
# <mc>-forge-<build>, from its maven version (the id ../CTCL 10765e8 launches).
loader_client_version() {
    local loader="$1" build="$2" mc="${3:-}" artifact
    artifact="$(loader_artifact "$loader" "$build")" || return 1
    case "$loader" in
        neoforge) echo "neoforge-${artifact%% *}" ;;
        forge) artifact="${artifact%% *}"; echo "${artifact%%-*}-forge-${artifact#*-}" ;;
        fabric | quilt)
            [[ -n "$mc" ]] || { echo "server-jars: a $loader client id needs its Minecraft version" >&2; return 1; }
            echo "$loader-loader-${artifact%% *}-$mc" ;;
        *) echo "server-jars: no client install for loader '$loader'" >&2; return 1 ;;
    esac
}

# loader_client <loader> <build> <dir> [<mc>]: that loader build installed as a CLIENT into <dir>, a launcher dir (TODO.md
# 85.G M14; Fabric and Quilt, 85.F F.3b, which need <mc>). The installers refuse a dir with no launcher_profiles.json,
# so an empty one is written if absent (../CTCL does the same). It writes versions/ and libraries/ but runs nothing:
# scripts/mclaunch.py does the launcher's part (and checks every library's SHA-1, the installers' downloads included).
# Skipped when <dir> already holds that install.
loader_client() {
    local loader="$1" build="$2" dir="$3" mc="${4:-}" artifact maven url jar stamp version wdir cmd
    artifact="$(loader_artifact "$loader" "$build")" || return 1
    maven="${artifact%% *}"
    version="$(loader_client_version "$loader" "$build" "$mc")" || return 1
    wdir="$dir"
    # Fabric's and Quilt's installers get a Windows path (Quilt's takes it in the same argument, which MSYS leaves
    # alone); NeoForge's keeps the spelling it was proven with in M14.
    command -v cygpath >/dev/null 2>&1 && wdir="$(cygpath -w "$dir")"
    case "$loader" in
        neoforge)
            url="${artifact#* }-installer.jar"
            jar="$INSTALLERS_DIR/$loader-$maven-installer.jar"
            stamp="loader=$loader version=$maven side=client"
            # --install-client: the spelling ../CTCL ran on every NeoForge build in the band (2026-10-01).
            cmd=(--install-client "$dir") ;;
        forge)
            url="${artifact#* }-installer.jar"
            jar="$INSTALLERS_DIR/$loader-$maven-installer.jar"
            stamp="loader=$loader version=$maven side=client"
            # --installClient: the server row's spelling, and the one ../CTCL ran on every Forge build (2026-09-30).
            cmd=(--installClient "$dir") ;;
        fabric)
            url="${artifact#* }.jar"
            jar="$INSTALLERS_DIR/fabric-installer-$FABRIC_INSTALLER_VERSION.jar"
            stamp="loader=$loader version=$maven mc=$mc installer=$FABRIC_INSTALLER_VERSION side=client"
            # The spelling `fabric-installer help` prints (1.1.2), plus -noprofile: no launcher profile is wanted.
            cmd=(client -dir "$wdir" -mcversion "$mc" -loader "$build" -noprofile) ;;
        quilt)
            url="${artifact#* }.jar"
            jar="$INSTALLERS_DIR/quilt-installer-$QUILT_INSTALLER_VERSION.jar"
            stamp="loader=$loader version=$maven mc=$mc installer=$QUILT_INSTALLER_VERSION side=client"
            # The spelling `quilt-installer help` prints (0.15.1), as the server row's.
            cmd=(install client "$mc" "$build" "--install-dir=$wdir" --no-profile) ;;
    esac
    if [[ -f "$dir/versions/$version/$version.json" && -f "$dir/.mcmmo-loader-install" \
          && "$(< "$dir/.mcmmo-loader-install")" == "$stamp" ]]; then
        return 0
    fi
    fetch_checked "$url" "$(curl -fsS --max-time 30 "$url.sha1" | tr -d '[:space:]')" "$jar" || return 1
    mkdir -p "$dir"
    [[ -f "$dir/launcher_profiles.json" ]] || echo '{"profiles":{}}' > "$dir/launcher_profiles.json"
    echo "server-jars: installing $loader $maven${mc:+ for Minecraft $mc} as a client into $dir" >&2
    if ! java -jar "$jar" "${cmd[@]}" > "$dir/../client-installer.log" 2>&1; then
        echo "server-jars: the $loader client installer failed; see $dir/../client-installer.log" >&2
        return 1
    fi
    [[ -f "$dir/versions/$version/$version.json" ]] \
        || { echo "server-jars: the $loader installer wrote no versions/$version/$version.json" >&2; return 1; }
    echo "$stamp" > "$dir/.mcmmo-loader-install"
}
