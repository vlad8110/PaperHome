package dev.vlad.paperhome;
import java.util.*;
public final class PaperGridTest {
    public static void main(String[] args) {
        var tiles = PaperLayout.TILES;
        assert tiles.size()==21;
        assert PaperLayout.headerCenter(1280,0)==108;
        assert PaperLayout.headerCenter(1280,1)==144;
        assert PaperLayout.headerCenter(1280,2)==180;
        assert PaperLayout.headerCenter(960,2)==90;
        var grid=tiles.toArray(PaperLayout.Tile[]::new);
        var app=new PaperLayout.Tile("Planner","test.planner","test.planner.Start");
        assert PaperLayout.placeApp(grid,app,20)==-1;
        assert grid[20]==app && tiles.get(20).name().equals("Drive");
        assert PaperLayout.placeApp(grid,app,0)==20;
        assert grid[0]==app && grid[20]==tiles.get(0);
        assert PaperLayout.placeApp(grid,app,0)==0;
        var other=new PaperLayout.Tile("Planner","test.planner","test.planner.Other");
        assert PaperLayout.placeApp(grid,other,1)==-1 && grid[0]==app;
        var chrome=new PaperLayout.Tile("Chrome","com.android.chrome","ChromeMain");
        assert PaperLayout.placeApp(grid,chrome,20)==18;
        assert grid[18]==tiles.get(0) && grid[20]==chrome;
        assert tiles.subList(0,7).stream().map(PaperLayout.Tile::name).toList().equals(
            List.of("Paper","Calendar","Meeting","Library","Clippings","Quick Memo","Tasks"));
        assert tiles.get(1)==PaperLayout.CALENDAR;
        assert tiles.get(1).pkg().equals("com.viwoods.schedule");
        assert tiles.get(3).pkg().equals("com.viwoods.read");
        assert tiles.get(4).pkg().equals("com.viwoods.captureLog");
        assert tiles.subList(7,14).stream().map(PaperLayout.Tile::name).toList().equals(
            List.of("Kindle","Play Books","Libby","Kobo","Feedly","Wikipedia","Clock"));
        assert tiles.subList(14,21).stream().map(PaperLayout.Tile::name).toList().equals(
            List.of("Mail","Zotero","NotebookLM","Play Store","Chrome","Files","Drive"));
        assert tiles.get(14).pkg().equals("com.viwoods.email");
        assert PaperLayout.savedTile("Mail","eu.faircode.email","")==PaperLayout.MAIL;
        assert PaperLayout.savedTile("Mail","eu.faircode.email","explicit").pkg().equals("eu.faircode.email");
        assert PaperLayout.savedTile("Other","custom.app","").pkg().equals("custom.app");
        assert tiles.get(18).pkg().equals("com.android.chrome");
        assert tiles.get(19).pkg().equals("com.google.android.apps.nbu.files");
        assert PaperLayout.swipeUp(0,-42);
        assert PaperLayout.swipeUp(-28,-98);
        assert !PaperLayout.swipeUp(0,-41);
        assert !PaperLayout.swipeUp(0,135);
        assert !PaperLayout.swipeUp(90,-89);
        assert !PaperLayout.swipeUp(-180,-20);
        assert tiles.get(20).pkg().equals("com.google.android.apps.docs");
        assert tiles.stream().noneMatch(t->t.pkg().equals("com.android.settings") || t.name().equals("All Apps"));
        assert tiles.stream().map(PaperLayout.Tile::pkg).distinct().count()==21;
        assert PaperLayout.clock("9:45") && PaperLayout.clock("12:00 PM");
        assert !PaperLayout.clock("Help") && !PaperLayout.clock("9:99");
        for (int w : new int[]{960,1280}) {
            int h = w==960 ? 1280 : 960;
            int row=PaperLayout.rowHeight(w,h);
            int top = PaperLayout.top(h,row);
            assert top >= h/2 && row>=86 && row<=100 && top+row*3<=h-48;
            assert top+3*row==h-48;
            assert (w-112)/7>=118;
        }
        System.out.println("PASS AiPaper destinations, clock and portrait/landscape spacing");
    }
}
