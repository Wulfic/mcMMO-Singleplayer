# shellcheck shell=bash
# Installing a real loader server outside Gradle, each download checked against the SHA-1 its maven
# lists before it's used. SOURCE this. Ported from ../Commitment d7581d7 scripts/server-jars.sh (TODO.md
# 85.G M13): NeoForge only. Forge adds its row in 85.H, so no untested branch ships here first.
#
#   loader_server neoforge 26.1.0.19-beta "$REPO/run/real/neoforge/26.1/26.1.0.19-beta/server"
#   loader_args neoforge 26.1.0.19-beta   # the argument file to hand java, relative to that dir
#
# Every function prints what it did to stderr and returns non-zero on failure, leaving no half-written
# file behind. Paths are absolute (the caller passes them), never relative to the shell's cwd.

NEOFORGE_MAVEN=https://maven.neoforged.net/releases/net/neoforged/neoforge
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

# loader_artifact <loader> <build>: "<maven version> <maven path without extension>".
loader_artifact() {
    case "$1" in
        neoforge) echo "$2 $NEOFORGE_MAVEN/$2/neoforge-$2" ;;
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
    esac
}

# loader_server <loader> <build> <dir>: that loader build installed as a server into <dir> (its installer
# downloads and checks the vanilla server and the libraries). Skipped when <dir> already holds that install.
# The installer jar is kept in INSTALLERS_DIR.
loader_server() {
    local loader="$1" build="$2" dir="$3" artifact maven url jar stamp args
    artifact="$(loader_artifact "$loader" "$build")" || return 1
    maven="${artifact%% *}"
    url="${artifact#* }-installer.jar"
    args="$(loader_args "$loader" "$build")" || return 1
    stamp="loader=$loader version=$maven"
    if [[ -f "$dir/$args" && -f "$dir/.mcmmo-loader-install" && "$(< "$dir/.mcmmo-loader-install")" == "$stamp" ]]; then
        return 0
    fi
    jar="$INSTALLERS_DIR/$loader-$maven-installer.jar"
    fetch_checked "$url" "$(curl -fsS --max-time 30 "$url.sha1" | tr -d '[:space:]')" "$jar" || return 1
    mkdir -p "$dir"
    echo "server-jars: installing $loader $maven as a server into $dir" >&2
    if ! java -jar "$jar" --installServer "$dir" > "$dir/../installer.log" 2>&1; then
        echo "server-jars: the $loader installer failed; see $dir/../installer.log" >&2
        return 1
    fi
    [[ -f "$dir/$args" ]] || { echo "server-jars: the $loader installer wrote no $args" >&2; return 1; }
    echo "$stamp" > "$dir/.mcmmo-loader-install"
}
