#!/system/bin/sh
# Runs ON THE PHONE, as the QVoice debug app (adb shell run-as <package> sh <this>).
# Copies a voice pack pushed to /data/local/tmp/qvoice-pack into the app's
# voices folder the way the app's own installer does (D-004, D-022): files
# into a hidden staging folder first, the manifest last, then one rename.
# Usage: sh device-install-pack.sh <package> <voice id>
set -e
pkg="$1"
id="$2"
src=/data/local/tmp/qvoice-pack
voices="/data/data/$pkg/files/voices"
stage="$voices/.sideload-$id"
mkdir -p "$voices"
rm -rf "$stage"
mkdir "$stage"
for f in "$src"/*; do
  name="${f##*/}"
  [ "$name" = "qvoice-voice.json" ] && continue
  cp "$f" "$stage/$name"
done
cp "$src/qvoice-voice.json" "$stage/qvoice-voice.json"
rm -rf "$voices/$id"
mv "$stage" "$voices/$id"
# Owner-only, like files the app writes itself: adb push leaves them rw-rw-rw-.
chmod 700 "$voices/$id"
chmod 600 "$voices/$id"/*
echo "Installed $id:"
ls -l "$voices/$id"
