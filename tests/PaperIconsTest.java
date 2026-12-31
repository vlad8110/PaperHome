package dev.vlad.paperhome;

import java.util.HashSet;

public final class PaperIconsTest {
    public static void main(String[] args) {
        var seen = new HashSet<Integer>();
        for (var tile : PaperLayout.TILES) {
            int id = PaperIcons.symbol(tile.pkg());
            assert id != 0 : "Missing symbol for " + tile.name();
            assert seen.add(id) : "Duplicate symbol for " + tile.name();
        }
        assert seen.size() == 21;
        assert PaperIcons.symbol("unmapped.app") == 0;
        assert PaperIcons.symbol("com.android.chrome") == R.drawable.ink_chrome;
        assert PaperIcons.symbol("com.google.android.apps.docs") == R.drawable.ink_drive;
        assert PaperIcons.symbol(PaperLayout.CALENDAR.pkg()) == R.drawable.ink_calendar;
        assert PaperIcons.symbol("com.google.android.apps.nbu.files") == R.drawable.ink_files;
        assert PaperIcons.symbol("com.android.settings") == R.drawable.ink_settings;
        assert PaperIcons.INK==0 && PaperIcons.OUTLINE==1 && PaperIcons.ORIGINAL==2;
        assert PaperIcons.OBSIDIAN==3;
        var nativeApps=new HashSet<Integer>();
        for(String name:new String[]{"notewriter","schedule","meeting","read","captureLog","memo",
                "ai","email","files","lantransfer","screencast","settings","tags","transfer","vistore"}) {
            int id=PaperIcons.viwoods("com.viwoods."+name);
            assert id!=0 && nativeApps.add(id) : "Missing or duplicate Viwoods symbol: "+name;
        }
        assert PaperIcons.viwoods("com.google.android.calendar")==0;
        assert PaperIcons.viwoods("com.viwoods.unknown")==0;
        int[] pixels=new int[12*12];
        assert IconBounds.find(pixels,12)==null;
        pixels[0]=0x03000000;
        for(int y=4;y<10;y++)for(int x=1;x<5;x++)pixels[12*y+x]=0xff000000;
        assert IconBounds.find(pixels,12).equals(new IconBounds(1,4,5,10));
        pixels[143]=0xffffffff;
        assert IconBounds.find(pixels,12).equals(new IconBounds(1,4,12,12));
        System.out.println("PASS 21 Home symbols, 15 dedicated Viwoods icons and fallback");
    }
}
