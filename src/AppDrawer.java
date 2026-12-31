package dev.vlad.paperhome;

import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;

/** A separate page in the existing Home window. Keep no icon cache after it closes. */
final class AppDrawer extends LinearLayout {
    private final HomeActivity home;
    private final PaperIcons icons;
    private java.util.Map<String,PaperIcons.Artwork> artwork=java.util.Map.of();
    private final int pageSize;
    private final EditText query;
    private final TextView count, empty, clear;
    private final GridView grid;
    private final Rows adapter=new Rows();
    private List<AppIndex.Entry> matches=List.of();
    private AppIndex catalog;
    private Thread worker;
    private boolean closed;
    private int cellHeight;

    private int dp(int n) {return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size) {
        TextView v=new TextView(home);
        v.setText(value);
        v.setTextSize(size);
        v.setGravity(Gravity.CENTER);
        v.setTextColor(Color.BLACK);
        v.setIncludeFontPadding(false);
        return v;
    }
    private static StateListDrawable feedback() {
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},new ColorDrawable(0xffcccccc));
        states.addState(new int[]{android.R.attr.state_focused},new ColorDrawable(0xffeeeeee));
        return states;
    }
    private TextView button(String symbol,String name,Runnable action) {
        TextView v=text(symbol,30);
        v.setBackground(feedback());
        v.setContentDescription(name);
        v.setFocusable(true);
        v.setOnClickListener(ignored->action.run());
        return v;
    }
    AppDrawer(HomeActivity home,Runnable back) {
        super(home);
        this.home=home;
        icons=new PaperIcons(home);
        setBackgroundColor(Color.WHITE);
        setOrientation(VERTICAL);
        setFocusableInTouchMode(true);
        setAccessibilityPaneTitle("All Apps");
        setPadding(dp(46),dp(40),dp(46),dp(38));
        setOnApplyWindowInsetsListener((v,insets)->{
            int bottom=insets.getInsets(WindowInsets.Type.ime()).bottom;
            setPadding(dp(46),dp(40),dp(46),Math.max(dp(38),bottom));
            return insets;
        });
        LinearLayout header=new LinearLayout(home);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(button("←","Back to Home",back),dp(56),dp(56));
        TextView title=text("All Apps",34);
        title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        title.setAccessibilityHeading(true);
        title.setPadding(dp(12),0,dp(16),0);
        header.addView(title,-2,-2);
        count=text("",18);
        count.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        count.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        header.addView(count,new LayoutParams(0,-1,1));
        LinearLayout search=new LinearLayout(home);
        search.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable outline=new GradientDrawable();
        outline.setStroke(dp(1),Color.BLACK);
        outline.setCornerRadius(dp(28));
        search.setBackground(outline);
        View lens=new View(home) {
            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2));
                paint.setStrokeCap(Paint.Cap.ROUND);
                c.drawCircle(dp(26),getHeight()/2f-dp(2),dp(8),paint);
                c.drawLine(dp(32),getHeight()/2f+dp(4),dp(38),getHeight()/2f+dp(10),paint);
            }
        };
        search.addView(lens,dp(48),-1);
        query=new EditText(home);
        query.setHint("Search apps");
        query.setHintTextColor(0xff404040);
        query.setTextColor(Color.BLACK);
        query.setTextSize(19);
        query.setBackground(null);
        query.setSingleLine(true);
        query.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        query.setOnEditorActionListener((v,id,e)->{
            if(id!=EditorInfo.IME_ACTION_SEARCH)return false;
            if(matches.size()==1) launch(matches.get(0));
            else hideKeyboard();
            return true;
        });
        search.addView(query,new LayoutParams(0,-1,1));
        clear=button("×","Clear search",()->query.setText(""));
        clear.setVisibility(INVISIBLE);
        search.addView(clear,dp(52),dp(52));
        query.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){filter();}
            public void afterTextChanged(Editable s){}
        });
        header.addView(search,new LayoutParams(0,dp(56),1.1f));
        addView(header,-1,dp(76));
        View rule=new View(home);
        rule.setBackgroundColor(Color.BLACK);
        LayoutParams margin=new LayoutParams(-1,dp(1));
        margin.setMargins(dp(10),dp(14),dp(10),dp(14));
        addView(rule,margin);
        addView(text("Hold an app to place it on Home",16),-1,dp(30));

        Rect bounds=home.getWindowManager().getCurrentWindowMetrics().getBounds();
        int cols=Math.max(2,Math.min(8,(bounds.width()-dp(92))/dp(120)));
        int rows=cols>=8?6:7;
        pageSize=cols*rows;
        cellHeight=Math.max(dp(114),(bounds.height()-dp(220))/rows);
        grid=new GridView(home);
        grid.setNumColumns(cols);
        grid.setVerticalSpacing(0);
        grid.setSelector(feedback());
        grid.setOverScrollMode(OVER_SCROLL_NEVER);
        grid.setClipToPadding(false);
        grid.setOnItemClickListener((parent,v,pos,id)->launch(matches.get(pos)));
        grid.setOnItemLongClickListener((parent,v,pos,id)->{
            AppIndex.Entry app=matches.get(pos);
            hideKeyboard();
            // Finish GridView's long-press dispatch before detaching its adapter.
            post(()->{ if(!closed)home.chooseSlot(app); });
            return true;
        });
        grid.setOnScrollListener(new AbsListView.OnScrollListener(){
            public void onScrollStateChanged(AbsListView v,int state){
                if(state==SCROLL_STATE_TOUCH_SCROLL && query.hasFocus())hideKeyboard();
            }
            public void onScroll(AbsListView v,int first,int visible,int total){}
        });
        empty=text("Loading apps…",22);
        addView(empty,new LayoutParams(-1,0,1));
        addView(grid,new LayoutParams(-1,0,1));
        grid.setEmptyView(empty);
        grid.setAdapter(adapter);
        requestFocus();
    }
    void load(boolean focusSearch) {
        requestApplyInsets();
        if(focusSearch) query.post(()->{
            if(!closed && query.requestFocus()){
                var c=getWindowInsetsController();
                if(c!=null)c.show(WindowInsets.Type.ime());
            }
        });
        if(worker!=null) worker.interrupt();
        int iconSize=dp(54);
        worker=new Thread(()->{
            PackageManager pm=home.getPackageManager();
            List<AppIndex.Entry> items=new ArrayList<>();
            var applications=new java.util.HashMap<String,android.content.pm.ApplicationInfo>();
            Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for(var r:pm.queryIntentActivities(intent,PackageManager.ResolveInfoFlags.of(0))) {
                if(Thread.currentThread().isInterrupted())return;
                var a=r.activityInfo;
                if(!a.exported || !a.enabled)continue;
                applications.put(a.packageName,a.applicationInfo);
                String label=r.loadLabel(pm).toString().strip();
                items.add(new AppIndex.Entry(a.packageName,a.name,label.isEmpty()?a.packageName:label));
            }
            AppIndex result=new AppIndex(items);
            Thread source=Thread.currentThread();
            // Only prepare one page. Search and scrolling still work with larger catalogs.
            var prepared=new java.util.HashMap<String,PaperIcons.Artwork>();
            PaperIcons loader=new PaperIcons(home);
            for(var entry:result.search("")) {
                if(source.isInterrupted())return;
                if(prepared.size()>=pageSize)break;
                if(!prepared.containsKey(entry.pkg()))
                    prepared.put(entry.pkg(),loader.prepare(pm,applications.get(entry.pkg()),iconSize));
            }
            home.runOnUiThread(()->{
                if(closed || worker!=source)return;
                artwork=prepared;
                catalog=result;
                filter();
            });
        },"App catalog");
        worker.start();
    }
    private void filter() {
        String q=query.getText().toString();
        clear.setVisibility(q.isEmpty()?INVISIBLE:VISIBLE);
        if(catalog==null)return;
        matches=catalog.search(q);
        int n=matches.size();
        count.setText(n+(n==1?" app":" apps"));
        empty.setText(q.isBlank()?"No apps available":"No matching apps");
        adapter.notifyDataSetChanged();
        grid.setSelection(0);
    }
    private void launch(AppIndex.Entry item) {
        hideKeyboard();
        try {
            home.startActivity(Intent.makeMainActivity(new ComponentName(item.pkg(),item.activity()))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        } catch(ActivityNotFoundException|SecurityException e) {
            Toast.makeText(home,"App unavailable",Toast.LENGTH_SHORT).show();
            load(false);
        }
    }
    private void hideKeyboard() {
        if(!query.hasFocus())return;
        var c=getWindowInsetsController();
        if(c!=null)c.hide(WindowInsets.Type.ime());
        requestFocus();
    }
    // A drag within a longer list scrolls back to the top first.
    boolean atTop() { return !grid.canScrollVertically(-1); }

    void dismiss() {
        closed=true;
        if(worker!=null) worker.interrupt();
        hideKeyboard();
        grid.setAdapter(null);
        artwork=java.util.Map.of();
    }
    private final class Rows extends BaseAdapter {
        public int getCount(){return matches.size();}
        public AppIndex.Entry getItem(int position){return matches.get(position);}
        public long getItemId(int position){return position;}
        public View getView(int position,View recycled,ViewGroup parent) {
            Cell cell=recycled instanceof Cell old?old:new Cell();
            cell.bind(getItem(position));
            return cell;
        }
    }
    private final class Cell extends LinearLayout {
        private final ImageView image;
        private final TextView label;
        Cell(){
            super(home);
            setLayoutParams(new AbsListView.LayoutParams(-1,cellHeight));
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            image=new ImageView(home);
            image.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(image,dp(54),dp(54));
            label=text("",18);
            label.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL);
            label.setPadding(dp(3),dp(9),dp(3),0);
            label.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            label.setAutoSizeTextTypeUniformWithConfiguration(12,18,1,TypedValue.COMPLEX_UNIT_SP);
            label.setMaxLines(2);
            label.setEllipsize(TextUtils.TruncateAt.END);
            addView(label,-1,dp(53));
        }
        void bind(AppIndex.Entry item) {
            label.setText(item.label());
            try {
                if(artwork.containsKey(item.pkg()))icons.bind(image,item.pkg(),dp(54),artwork.get(item.pkg()));
                else icons.apply(image,item.pkg(),dp(54));
            }
            catch(PackageManager.NameNotFoundException e){image.setImageResource(android.R.drawable.sym_def_app_icon);}
        }
    }
}
