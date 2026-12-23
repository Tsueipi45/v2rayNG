#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
cd "$root"
rev=2588aa7d8eb8879a05ba98f263d13faf4facdaf1
test "$(git -C AndroidLibXrayLite rev-parse HEAD)" = "$rev" || {
    echo "Expected AndroidLibXrayLite at $rev. Check out v2rayNG 2.4.7 and initialize its submodules." >&2
    exit 1
}
build=$(mktemp -d)
trap 'rm -rf -- "$build"' EXIT
git -C AndroidLibXrayLite archive "$rev" | tar -x -C "$build"
cd "$build"
git apply --unidiff-zero --check "$root/anytls/androidlib.patch"
git apply --unidiff-zero "$root/anytls/androidlib.patch"
go mod download
go mod verify
go test -count=1 -timeout=90s ./...
export GOBIN="$build/tools"
export PATH="$GOBIN:$PATH"
mobile=$(go list -m -f '{{.Version}}' golang.org/x/mobile)
go install "golang.org/x/mobile/cmd/gomobile@$mobile"
go install "golang.org/x/mobile/cmd/gobind@$mobile"
mkdir -p assets data
bash gen_assets.sh download
for dat in data/geoip.dat data/geoip-only-cn-private.dat data/geosite.dat; do
    test "$(wc -c < "$dat")" -gt 1024
    cp "$dat" assets/
done
gomobile bind -target=android -bootclasspath "$ANDROID_HOME/platforms/android-37.1/android.jar" -androidapi 24 -trimpath -ldflags='-s -w -buildid= -checklinkname=0' -o libv2ray.aar ./
mkdir -p "$root/V2rayNG/app/libs"
cp libv2ray.aar "$root/V2rayNG/app/libs/libv2ray.aar"
