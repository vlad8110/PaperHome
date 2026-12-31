package dev.vlad.paperhome;

import java.text.Collator;
import java.text.Normalizer;
import java.util.*;

final class AppIndex {
    private static final java.util.regex.Pattern MARKS=java.util.regex.Pattern.compile("\\p{M}+");
    private static final Map<String,String> ALIASES=new HashMap<>();
    static {
        for(var tile:PaperLayout.TILES)ALIASES.putIfAbsent(tile.pkg(),tile.name());
    }

    record Entry(String pkg, String activity, String original) {
        String label() {
            return switch(pkg) {
                case "com.google.android.calendar" -> "Google Calendar";
                case "com.android.documentsui" -> "Documents";
                case "com.viwoods.files" -> "Viwoods Files";
                case "com.viwoods.settings" -> "Viwoods Settings";
                case "com.viwoods.email" -> "Viwoods Mail";
                default -> ALIASES.getOrDefault(pkg,original);
            };
        }
    }
    private record Match(Entry entry,String key) {}
    private final List<Match> apps;

    AppIndex(List<Entry> input) {
        Set<String> components=new HashSet<>();
        Collator collator=Collator.getInstance();
        collator.setStrength(Collator.PRIMARY);
        apps=input.stream()
                .filter(e -> !e.pkg().equals("dev.vlad.paperhome") && !e.pkg().equals("com.viwoods.launcher"))
                .filter(e -> components.add(e.pkg()+"/"+e.activity()))
                .sorted(Comparator.comparing(Entry::label,collator).thenComparing(Entry::pkg)
                        .thenComparing(Entry::activity))
                .map(e -> new Match(e,fold(e.label()+" "+e.original())))
                .toList();
    }
    private static String fold(String s) {
        return MARKS.matcher(Normalizer.normalize(s,Normalizer.Form.NFD)).replaceAll("")
                .strip().toLowerCase(Locale.ROOT);
    }
    List<Entry> search(String query) {
        String key=fold(query);
        return apps.stream().filter(m -> m.key().contains(key)).map(Match::entry).toList();
    }
}
