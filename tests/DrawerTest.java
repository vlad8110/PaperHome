package dev.vlad.paperhome;

import java.util.*;
public class DrawerTest {
    public static void main(String[] args) {
        var rows=List.of(
            new AppIndex.Entry("com.viwoods.launcher","stock","Home"),
            new AppIndex.Entry("x","one","Zürich"),
            new AppIndex.Entry("y","two","Books"),
            new AppIndex.Entry("y","two","Books"),
            new AppIndex.Entry("y","more","Books Plus"),
            new AppIndex.Entry("com.viwoods.schedule","day","Daily"),
            new AppIndex.Entry("com.google.android.calendar","event","Calendar"),
            new AppIndex.Entry("com.android.documentsui","picker","Files"),
            new AppIndex.Entry("com.google.android.apps.nbu.files","google","Files"),
            new AppIndex.Entry("dev.vlad.paperhome","home","Paper Home"));
        var index=new AppIndex(rows);
        var all=index.search("");
        assert all.size()==7;
        assert all.get(0).activity().equals("two");
        assert index.search(" BOOKS ").size()==2;
        assert index.search("ook").size()==2;
        assert index.search("ZURICH").size()==1;
        assert index.search("calendar").size()==2;
        assert index.search("daily").get(0).label().equals("Calendar");
        assert index.search("files").stream().map(AppIndex.Entry::label).distinct().count()==2;
        assert index.search("nonsense").isEmpty();
        assert index.search("  ").size()==7;
        var settings=new AppIndex(List.of(new AppIndex.Entry("com.android.settings","system","Settings"),
            new AppIndex.Entry("com.viwoods.settings","viwoods","Settings")));
        assert settings.search("settings").size()==2;
        assert settings.search("viwoods settings").get(0).activity().equals("viwoods");
        System.out.println("PASS local drawer, distinct launch targets, sort, aliases and search");
    }
}
