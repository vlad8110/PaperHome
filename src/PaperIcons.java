package dev.vlad.paperhome;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;

/** Shared monochrome artwork for Home and All Apps. */
final class PaperIcons {
    static final String PREF = "paperIcons";
    static final int INK = 0, OUTLINE = 1, ORIGINAL = 2, OBSIDIAN = 3, RINGS = 4;
    private static final String PACK="dev.vlad.obsidianicons";
    private final int style,background,foreground;
    private Bitmap scratch;
    private int[] pixels;

    static int selected(Context context) {
        var prefs=NavPrefs.get(context);
        if(prefs.contains(PREF))return prefs.getInt(PREF,INK);
        try {
            context.getPackageManager().getApplicationInfo(PACK,PackageManager.ApplicationInfoFlags.of(0));
            return OBSIDIAN;
        } catch(PackageManager.NameNotFoundException missing) {
            return INK;
        }
    }

    PaperIcons(Context context) {
        style=selected(context);
        int bg=Color.BLACK,fg=Color.WHITE;
        if(style==OBSIDIAN) {
            try {
                Resources pack=context.getPackageManager().getResourcesForApplication(PACK);
                int back=pack.getColor(pack.getIdentifier("org.icontheme.icon_background_color","color",PACK),null);
                int front=pack.getColor(pack.getIdentifier("org.icontheme.icon_color","color",PACK),null);
                bg=back;
                fg=front;
            } catch(PackageManager.NameNotFoundException | Resources.NotFoundException missing) {
                // Keep the last known palette if the standalone pack is removed.
                bg=0xff202020;
                fg=0xffc4c4c4;
            }
        }
        if(style==RINGS) { bg=Color.WHITE; fg=Color.BLACK; }
        background=bg;
        foreground=fg;
    }

    static int viwoods(String pkg) {
        return switch(pkg) {
            case "com.viwoods.notewriter" -> R.drawable.vi_paper;
            case "com.viwoods.schedule" -> R.drawable.vi_calendar;
            case "com.viwoods.meeting" -> R.drawable.vi_meeting;
            case "com.viwoods.read" -> R.drawable.vi_library;
            case "com.viwoods.captureLog" -> R.drawable.vi_clippings;
            case "com.viwoods.memo" -> R.drawable.vi_memo;
            case "com.viwoods.ai" -> R.drawable.vi_ai;
            case "com.viwoods.email" -> R.drawable.vi_mail;
            case "com.viwoods.files" -> R.drawable.vi_files;
            case "com.viwoods.lantransfer" -> R.drawable.vi_lan;
            case "com.viwoods.screencast" -> R.drawable.vi_cast;
            case "com.viwoods.settings" -> R.drawable.vi_settings;
            case "com.viwoods.tags" -> R.drawable.vi_tags;
            case "com.viwoods.transfer" -> R.drawable.vi_transfer;
            case "com.viwoods.vistore" -> R.drawable.vi_store;
            default -> 0;
        };
    }

    static int symbol(String pkg) {
        return switch (pkg) {
            case "com.viwoods.notewriter" -> R.drawable.ink_paper;
            case "com.viwoods.schedule" -> R.drawable.ink_calendar;
            case "com.viwoods.meeting" -> R.drawable.ink_meeting;
            case "com.viwoods.read" -> R.drawable.ink_library;
            case "com.viwoods.captureLog" -> R.drawable.ink_clippings;
            case "com.viwoods.memo" -> R.drawable.ink_memo;
            case "com.amazon.kindle" -> R.drawable.ink_kindle;
            case "com.google.android.apps.books" -> R.drawable.ink_play_books;
            case "com.overdrive.mobile.android.libby" -> R.drawable.ink_libby;
            case "com.kobobooks.android" -> R.drawable.ink_kobo;
            case "com.devhd.feedly" -> R.drawable.ink_feedly;
            case "org.wikipedia" -> R.drawable.ink_wikipedia;
            case "eu.faircode.email" -> R.drawable.ink_mail;
            case "org.zotero.android" -> R.drawable.ink_zotero;
            case "com.google.android.apps.labs.language.tailwind" -> R.drawable.ink_notebook;
            case "com.google.android.apps.tasks" -> R.drawable.ink_tasks;
            case "com.android.deskclock" -> R.drawable.ink_clock;
            case "com.android.vending" -> R.drawable.ink_store;
            case "com.google.android.apps.nbu.files" -> R.drawable.ink_files;
            case "com.android.settings" -> R.drawable.ink_settings;
            case "com.accuweather.android" -> R.drawable.ink_weather;
            case "com.android.chrome" -> R.drawable.ink_chrome;
            case "com.android.documentsui" -> R.drawable.ink_documents;
            case "com.dashlane" -> R.drawable.ink_passwords;
            case "com.github.android" -> R.drawable.ink_git;
            case "com.google.android.apps.bard" -> R.drawable.ink_gemini;
            case "com.google.android.apps.docs" -> R.drawable.ink_drive;
            case "com.google.android.calendar" -> R.drawable.ink_gcal;
            case "com.google.android.googlequicksearchbox" -> R.drawable.ink_google;
            case "com.instagram.barcelona" -> R.drawable.ink_threads;
            case "com.openai.chatgpt" -> R.drawable.ink_chat;
            case "com.tailscale.ipn" -> R.drawable.ink_tailscale;
            case "com.viwoods.ai" -> R.drawable.ink_ai;
            case "com.viwoods.email" -> R.drawable.ink_email;
            case "com.viwoods.files" -> R.drawable.ink_vi_files;
            case "com.viwoods.lantransfer" -> R.drawable.ink_lan;
            case "com.viwoods.screencast" -> R.drawable.ink_cast;
            case "com.viwoods.settings" -> R.drawable.ink_vi_settings;
            case "com.viwoods.tags" -> R.drawable.ink_tags;
            case "com.viwoods.transfer" -> R.drawable.ink_transfer;
            case "com.viwoods.vistore" -> R.drawable.ink_vi_store;
            case "dev.vlad.homebackground" -> R.drawable.ink_landscape;
            case "dev.vlad.noteslink" -> R.drawable.ink_link;
            case "dev.vlad.socialmenu" -> R.drawable.ink_sidetab;
            case "dev.vlad.wirelessstartup" -> R.drawable.ink_wireless;
            case "dk.tacit.android.foldersync.lite" -> R.drawable.ink_sync;
            case "md.obsidian" -> R.drawable.ink_obsidian;
            case "moe.shizuku.privileged.api" -> R.drawable.ink_shizuku;
            default -> 0;
        };
    }

    // Immutable glyphs can be prepared on the catalog thread. Keep large
    // original drawables out of the index, even for apps with multiple entries.
    record Artwork(int resource,Bitmap mask,float padding) {}

    Artwork prepare(PackageManager pm,android.content.pm.ApplicationInfo app,int side) {
        if(style==ORIGINAL)return null;
        String pkg=app.packageName;
        int id=symbol(pkg);
        if(style==RINGS && id!=0)return new Artwork(id,null,.105f);
        if(style==OBSIDIAN || style==RINGS) {
            int local=viwoods(pkg);
            if(local!=0)return new Artwork(local,null,.15f);
            Drawable original=pm.getApplicationIcon(app);
            if(original instanceof AdaptiveIconDrawable adaptive) {
                Bitmap mask=themed(adaptive.getMonochrome(),side);
                if(mask!=null)return new Artwork(0,mask,0);
            }
        }
        if(style==RINGS) {
            // A small letter keeps unthemed apps legible without a solid icon background.
            String label=app.loadLabel(pm).toString().strip();
            if(label.isEmpty())label=pkg;
            Bitmap mask=Bitmap.createBitmap(side,side,Bitmap.Config.ALPHA_8);
            Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            pen.setTextSize(side*.55f);
            pen.setTextAlign(Paint.Align.CENTER);
            new Canvas(mask).drawText(label,0,label.offsetByCodePoints(0,1),side/2f,
                    (side-pen.ascent()-pen.descent())/2,pen);
            return new Artwork(0,mask,0);
        }
        return id==0?null:new Artwork(id,null,.119f);
    }

    void apply(ImageView icon,String pkg,int side) throws PackageManager.NameNotFoundException {
        PackageManager pm=icon.getContext().getPackageManager();
        var app=pm.getApplicationInfo(pkg,PackageManager.ApplicationInfoFlags.of(0));
        bind(icon,pkg,side,prepare(pm,app,side));
    }

    void bind(ImageView icon,String pkg,int side,Artwork art) throws PackageManager.NameNotFoundException {
        icon.setBackground(null);
        icon.setPadding(0,0,0,0);
        icon.clearColorFilter();
        if(art==null){
            original(icon,icon.getContext().getPackageManager().getApplicationIcon(pkg));
            return;
        }
        if(art.mask()!=null)icon.setImageBitmap(art.mask());
        else icon.setImageResource(art.resource());
        if(style==INK || style==OBSIDIAN || style==RINGS)circle(icon,side,art.padding());
    }

    // Themed layers have different safe zones. Render the visible glyph at a
    // consistent size, sharing one temporary buffer across the entire grid.
    private Bitmap themed(Drawable layer,int side) {
        if(layer==null)return null;
        int size=side*2;
        if(scratch==null || scratch.getWidth()!=size) {
            scratch=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
            pixels=new int[size*size];
        }
        scratch.eraseColor(Color.TRANSPARENT);
        layer=layer.mutate();
        layer.setBounds(0,0,size,size);
        layer.draw(new Canvas(scratch));
        scratch.getPixels(pixels,0,size,0,0,size,size);
        IconBounds bounds=IconBounds.find(pixels,size);
        if(bounds==null)return null;
        Rect source=new Rect(bounds.left(),bounds.top(),bounds.right(),bounds.bottom());
        float factor=side*.57f/Math.max(source.width(),source.height());
        float x=(side-source.width()*factor)/2f,y=(side-source.height()*factor)/2f;
        Bitmap result=Bitmap.createBitmap(side,side,Bitmap.Config.ALPHA_8);
        new Canvas(result).drawBitmap(scratch,source,new RectF(x,y,side-x,side-y),
                new Paint(Paint.FILTER_BITMAP_FLAG));
        return result;
    }

    private void circle(ImageView icon,int side,float padding) {
        GradientDrawable tile=new GradientDrawable();
        tile.setColor(background);
        if(style==RINGS)tile.setStroke(Math.max(1,Math.round(side*.025f)),Color.BLACK);
        tile.setShape(GradientDrawable.OVAL);
        icon.setBackground(tile);
        int pad=Math.round(side*padding);
        icon.setPadding(pad,pad,pad,pad);
        icon.setColorFilter(foreground);
    }

    private static void original(ImageView icon,Drawable drawable) {
        icon.setImageDrawable(drawable);
        ColorMatrix mono=new ColorMatrix();
        mono.setSaturation(0);
        icon.setColorFilter(new ColorMatrixColorFilter(mono));
    }
}
