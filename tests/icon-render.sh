#!/bin/bash
# Render an isolated preview with the tablet's installed apps, without leaving Home or changing preferences.
set -eu
cd "$(dirname "$0")/.."
export ANDROID_SERIAL=${1:?AiPaper serial required}
output=${2:?Preview PNG output path required}
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export PATH="$sdk/build-tools/36.0.0:$sdk/platform-tools:$PATH"
[[ "$(adb shell getprop ro.product.model)" == "AiPaper Pro" ]]
adb shell pm path dev.vlad.obsidianicons | grep -q '^package:'
tmpdir=$(mktemp -d)
pkg=dev.vlad.papericoncheck
[[ -z "$(adb shell pm list packages "$pkg")" ]]
trap 'rm -r "$tmpdir"' EXIT
cat > "$tmpdir/IconCheck.java" <<'JAVA'
package dev.vlad.paperhome;
import android.content.Context;
import android.graphics.*;
public class IconCheck extends android.app.Instrumentation {
    public void onCreate(android.os.Bundle data) {
        Context context=getTargetContext();
        if(PaperIcons.selected(context)!=PaperIcons.OBSIDIAN)throw new AssertionError("Installed pack not selected");
        for(int style=0;style<=PaperIcons.RINGS;style++){
            NavPrefs.get(context).edit().putInt(PaperIcons.PREF,style).apply();
            if(PaperIcons.selected(context)!=style)throw new AssertionError("Explicit setting ignored");
        }
        NavPrefs.get(context).edit().remove(PaperIcons.PREF).apply();
        PaperIcons icons=new PaperIcons(context);
        var image=new android.widget.ImageView(context);
        var pm=context.getPackageManager();
        var entries=new java.util.ArrayList<String>();
        for(var t:PaperLayout.TILES)entries.add(t.pkg());
        var main=new android.content.Intent("android.intent.action.MAIN").addCategory("android.intent.category.LAUNCHER");
        for(var a:pm.queryIntentActivities(main,0)) {
            var p=a.activityInfo.packageName;
            if(!entries.contains(p)&&!p.equals("dev.vlad.paperhome"))entries.add(p);
        }
        int i=0;
        Bitmap sheet=Bitmap.createBitmap(7*138,((entries.size()+6)/7)*136,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(sheet);
        c.drawColor(Color.WHITE);
        for(String pkg:entries) {
            try {
                icons.apply(image,pkg,100);
                if(image.getDrawable()==null)throw new AssertionError("Empty "+pkg);
                if(pkg.startsWith("com.viwoods.") && PaperIcons.viwoods(pkg)==0)
                    throw new AssertionError("Missing Viwoods mapping for "+pkg);
                int exact=android.view.View.MeasureSpec.EXACTLY;
                image.measure(exact|100,exact|100);
                image.layout(0,0,100,100);
                c.save(); c.translate(19+i%7*138,18+i/7*136);
                image.draw(c); c.restore(); i++;
            } catch(Exception e){throw new AssertionError(e);}
        }
        try(var out=context.openFileOutput("render.png",0)) {
            sheet.compress(Bitmap.CompressFormat.PNG,100,out);
        } catch(java.io.IOException e) {throw new AssertionError(e);}
        finish(-1,new android.os.Bundle());
    }
}
JAVA
cat > "$tmpdir/AndroidManifest.xml" <<'XML'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="dev.vlad.papericoncheck">
<uses-sdk android:minSdkVersion="36" android:targetSdkVersion="36"/>
<queries><intent><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent><package android:name="dev.vlad.obsidianicons"/></queries>
<application android:debuggable="true" android:allowBackup="false"/>
<instrumentation android:name="dev.vlad.paperhome.IconCheck" android:targetPackage="dev.vlad.papericoncheck"/>
</manifest>
XML
platform="$sdk/platforms/android-36/android.jar"
mkdir "$tmpdir/classes"
aapt2 compile --dir res -o "$tmpdir/res.zip"
aapt2 link --java "$tmpdir" --manifest "$tmpdir/AndroidManifest.xml" --custom-package dev.vlad.paperhome -I "$platform" -o "$tmpdir/base.apk" "$tmpdir/res.zip"
javac --release 17 -cp "$platform" -d "$tmpdir/classes" "$tmpdir/IconCheck.java" src/NavPrefs.java src/IconBounds.java src/PaperIcons.java src/PaperLayout.java "$tmpdir/dev/vlad/paperhome/R.java"

d8 --min-api 36 --lib "$platform" --output "$tmpdir" "$tmpdir"/classes/dev/vlad/paperhome/*.class
(cd "$tmpdir" && zip -q base.apk classes.dex)
zipalign -f 4 "$tmpdir/base.apk" "$tmpdir/aligned.apk"
apksigner sign --ks "$HOME/.android/debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out "$tmpdir/check.apk" "$tmpdir/aligned.apk"
adb install --no-incremental "$tmpdir/check.apk"
trap 'adb uninstall "$pkg"; rm -r "$tmpdir"' EXIT
adb shell am instrument -w "$pkg/dev.vlad.paperhome.IconCheck" |grep "INSTRUMENTATION_CODE: -1"
adb exec-out run-as "$pkg" cat files/render.png > "$tmpdir/render.png"
ffmpeg -v error -y -i "$tmpdir/render.png" -vf scale=966:-2 -frames:v 1 "$output"
