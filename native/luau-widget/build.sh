#!/usr/bin/env bash
# Builds the unmodified Luau 0.751 VM/Compiler plus the vesta JNI bridge
# into libvesta_luau.so for Linux x64 and Android ABIs.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
LUAU="$ROOT/miscDONTincludeinbuild/luau-0.751"
BRIDGE="$ROOT/native/luau-widget/luau_widget_jni.cpp"
OUT="$ROOT/native/luau-widget/build"
NDK="${ANDROID_NDK_HOME:-/tmp/opencode/ndk/android-ndk-r27c}"
JOBS="${JOBS:-$(nproc)}"

mkdir -p "$OUT"

luau_sources() {
    find "$LUAU/Common/src" "$LUAU/Ast/src" "$LUAU/Bytecode/src" \
         "$LUAU/Compiler/src" "$LUAU/VM/src" -name '*.cpp' -print | sort
}

LUAU_INCLUDES=(
    -I"$LUAU/Common/include"
    -I"$LUAU/Ast/include"
    -I"$LUAU/Bytecode/include"
    -I"$LUAU/Compiler/include"
    -I"$LUAU/VM/include"
    -I"$LUAU/VM/src"
)

build_linux() {
    local obj="$OUT/linux-x64/obj"
    local dest="$ROOT/composeApp/src/desktopMain/resources/native/linux-x64/libvesta_luau.so"
    if [ -f "$dest" ] && [ "${FORCE:-0}" = "0" ] && [ -z "${REBUILD_LINUX:-}" ]; then
        echo "linux-x64 already built: $dest"
        return
    fi
    rm -rf "$obj"
    mkdir -p "$obj" "$(dirname "$dest")"
    local jdk_home
    jdk_home="$(dirname "$(dirname "$(readlink -f "$(which javac)")")")"
    local flags=(-O2 -DNDEBUG -std=c++17 -fPIC -fno-math-errno -I"$jdk_home/include" -I"$jdk_home/include/linux" "${LUAU_INCLUDES[@]}")
    echo "Compiling Luau for linux-x64 with g++..."
    { luau_sources; echo "$BRIDGE"; } | xargs -P"$JOBS" -I{} bash -c '
        src="$1"; obj="$2"; flags="$3"; luau="$4"; shift 4
        name="$(echo "$src" | tr "/" "_" | sed "s/^_//").o"
        g++ $flags -c "$src" -o "$obj/$name"
    ' _ {} "$obj" "${flags[*]}" "$LUAU"
    g++ -shared -o "$dest" "$obj"/*.o
    echo "Built $dest"
}

build_android() {
    local abi="$1" target="$2"
    local cxx="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/${target}-clang++"
    local obj="$OUT/android-$abi/obj"
    local dest="$ROOT/composeApp/src/androidMain/jniLibs/$abi/libvesta_luau.so"
    if [ ! -x "$cxx" ]; then
        echo "Missing NDK compiler: $cxx" >&2
        exit 1
    fi
    if [ -f "$dest" ] && [ "${FORCE:-0}" = "0" ] && [ -z "${REBUILD_ANDROID:-}" ]; then
        echo "android-$abi already built: $dest"
        return
    fi
    rm -rf "$obj"
    mkdir -p "$obj" "$(dirname "$dest")"
    local sysroot="$NDK/toolchains/llvm/prebuilt/linux-x86_64/sysroot"
    local flags=(-O2 -DNDEBUG -std=c++17 -fPIC -fno-math-errno -I"$sysroot/usr/include" "${LUAU_INCLUDES[@]}")
    echo "Compiling Luau for android-$abi..."
    { luau_sources; echo "$BRIDGE"; } | xargs -P"$JOBS" -I{} bash -c '
        src="$1"; obj="$2"; cxx="$3"; shift 3
        name="$(echo "$src" | tr "/" "_" | sed "s/^_//").o"
        "$cxx" "$@" -c "$src" -o "$obj/$name"
    ' _ {} "$obj" "$cxx" "${flags[@]}"
    "$cxx" -shared -static-libstdc++ -o "$dest" "$obj"/*.o
    echo "Built $dest"
}

case "${1:-all}" in
    linux) build_linux ;;
    android) build_android arm64-v8a aarch64-linux-android31; build_android x86_64 x86_64-linux-android31 ;;
    all) build_linux; build_android arm64-v8a aarch64-linux-android31; build_android x86_64 x86_64-linux-android31 ;;
    *) echo "usage: $0 [linux|android|all]" >&2; exit 2 ;;
esac
