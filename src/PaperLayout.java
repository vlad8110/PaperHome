package dev.vlad.paperhome;

import java.util.List;

final class PaperLayout {
    record Tile(String name, String pkg, String activity) {
        Tile(String name,String pkg) { this(name,pkg,""); }
        boolean matches(Tile other) {
            return pkg.equals(other.pkg) && (activity.isEmpty() || other.activity.isEmpty()
                    || activity.equals(other.activity));
        }
    }

    // Existing shortcuts trade places. A new app replaces just the chosen slot.
    static int placeApp(Tile[] grid,Tile app,int slot) {
        int from=-1;
        for(int i=0;i<grid.length;i++) {
            if(app.matches(grid[i])) { from=i; break; }
        }
        if(from>=0)grid[from]=grid[slot];
        grid[slot]=app;
        return from;
    }
    static final Tile MAIL = new Tile("Mail","com.viwoods.email");

    // Only upgrade the original Mail shortcut, including after it was moved.
    // Explicitly pinned activities and other custom slots belong to the user.
    static Tile savedTile(String name,String pkg,String activity) {
        if(pkg.equals("eu.faircode.email") && name.equals("Mail") && activity.isEmpty()) return MAIL;
        return new Tile(name,pkg,activity);
    }
    static final Tile CALENDAR = new Tile("Calendar", "com.viwoods.schedule");
    static final Tile SETTINGS = new Tile("Settings", "com.android.settings");
    static final List<Tile> TILES = List.of(
        new Tile("Paper", "com.viwoods.notewriter"),
        CALENDAR,
        new Tile("Meeting", "com.viwoods.meeting"),
        new Tile("Library", "com.viwoods.read"),
        new Tile("Clippings", "com.viwoods.captureLog"),
        new Tile("Quick Memo", "com.viwoods.memo"),
        new Tile("Tasks","com.google.android.apps.tasks"),
        new Tile("Kindle", "com.amazon.kindle"),
        new Tile("Play Books", "com.google.android.apps.books"),
        new Tile("Libby", "com.overdrive.mobile.android.libby"),
        new Tile("Kobo", "com.kobobooks.android"),
        new Tile("Feedly", "com.devhd.feedly"),
        new Tile("Wikipedia", "org.wikipedia"),
        new Tile("Clock","com.android.deskclock"),
        MAIL,
        new Tile("Zotero", "org.zotero.android"),
        new Tile("NotebookLM", "com.google.android.apps.labs.language.tailwind"),
        new Tile("Play Store","com.android.vending"),
        new Tile("Chrome", "com.android.chrome"),
        new Tile("Files", "com.google.android.apps.nbu.files"),
        new Tile("Drive", "com.google.android.apps.docs")
    );
    static boolean swipeUp(float dx, float dy) {
        return -dy >= 42 && -dy > Math.abs(dx)*1.25f;
    }
    static boolean clock(CharSequence text) {
        return text != null && text.toString().matches("(?i)[0-2]?[0-9]:[0-5][0-9][\\s\\p{Z}]*(am|pm)?");
    }
    static int headerCenter(int height,int position) {
        if(height<1100)return 90;
        return switch(position) {
            case 0 -> 108;
            case 2 -> 180;
            default -> 144;
        };
    }
    static int top(int height,int row) {
        return height-48-3*row;
    }
    static final int WIDGET_GAP=40, WIDGET_ROW=72;
    static int widgetWidth(int available) {
        return Math.min(available,Math.max(640,available-48));
    }
    static int widgetRow(int gridTop) {
        return Math.min(WIDGET_ROW,(gridTop-180-40)/6);
    }
    static int widgetTop(int gridTop,int widgetHeight) {
        // On shorter displays preserve the header before the preferred gap.
        return Math.max(180,gridTop-widgetHeight-24);
    }
    static boolean refresh(float dx,float dy) {
        return dy>=64 && dy>Math.abs(dx)*1.5f;
    }
    static int rowHeight(int width, int height) {
        return Math.min(96, Math.min((width-112)/7, (height/2-96)/3));
    }

    private static final java.time.format.DateTimeFormatter DAY =
            java.time.format.DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", java.util.Locale.ENGLISH);
    static String date(java.time.LocalDate day) {
        return DAY.format(day);
    }
    static int batteryPercent(int level,int scale) {
        return level<0 || scale<=0 ? -1 : Math.min(100,Math.round(level*100f/scale));
    }
    static boolean back(float inward,float drift,long elapsed) {
        return inward>=44 && inward>Math.abs(drift)*1.5f && elapsed<=650;
    }
    static boolean horizontal(float dx,float dy,long elapsed) {
        return Math.abs(dx)>=56 && Math.abs(dx)>1.75f*Math.abs(dy) && elapsed<=850;
    }
}
