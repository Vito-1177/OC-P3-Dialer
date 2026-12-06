package org.ocp3.callpilot;



import android.app.*;

import android.content.*;

import android.content.res.Configuration;

import android.database.Cursor;

import android.graphics.*;

import android.graphics.drawable.*;

import android.net.Uri;

import android.os.*;

import android.text.*;

import android.util.Log;

import android.view.*;

import android.view.inputmethod.InputMethodManager;

import android.widget.*;

import java.text.Normalizer;

import java.util.*;

import org.json.JSONArray;

import org.json.JSONException;



/** P3 phone UI. Only explicit user actions may issue telephone commands. */

public final class MainActivity extends Activity {
    private static final long FAVORITE_HOLD_MS=2000;

    private static final int BG=0xff0c121c, PANEL=0xff121c29, TEXT=0xfff0f4fa,

        MUTED=0xffa4b2c5, MINT=0xff94e4ce;

    private static final int[] ACCENTS={0xff9ec8ff,0xffd5b4f1,0xff96d9c0,0xfff0bb98,0xffe6aec6};

    private static final int[] CARDS={0xff192a40,0xff2a2339,0xff19342e,0xff342a25,0xff34232f};

    private final Handler handler=new Handler(Looper.getMainLooper());

    private final List<Contact> contacts=new ArrayList<>(), shown=new ArrayList<>();

    private Set<String> favorites=new HashSet<>();

    private CancellationSignal cancellation;

    private Context uiContext;

    private boolean destroyed,loading,onlyFavorites,rail,compact,shortMode;
    private static final boolean demo=false;

    private String query="",failure,contactsPhone="";

    private boolean dialMode,callsMode,settingsMode,historyLoading,syncing,settingBusy;
    private boolean demoAutoAnswer;
    private int demoAutoAnswerDelay=5;
    private P3Backend backend;
    private boolean callMode,callBusy; private String dialContactName="",phoneSignature="",demoDuration="00:03:12";
    private UpdateChecker updates;
    private boolean resumed,previousAccessibilityReady;
    private AlertDialog recommendedSetup;
    private PhoneCall demoCall; private TextView callDuration,dialContactLabel,callHintLabel;
    private View dialCallButton; private P3Backend.Snapshot previousPhoneMeta; private boolean previousCallsKnown;
    private final Runnable phoneObserver=()->onPhoneChanged();
    private final List<Call> calls=new ArrayList<>();
    private int callFilter;
    private String historyError,historyPhone="",historyStatus="";
    private LinearLayout historyRows; private TextView historyCount;
    private TextView callsTab,settingsTab;
    private long historyRequest;
    private static final class Call {
        final String name,number,time; final int type; final long stamp,id;
        Call(long id,String n,String p,int type,String date,String time){this.id=id;this.name=n==null||n.trim().isEmpty()?L10n.t("ui_dd2b6f5d1f"):n;
            this.number=TextUtils.join(" · ",phoneNumbers(p));this.type=type;
            String raw=time==null?"":time.trim();String d=date==null?"":date.trim();
            String value=raw.matches("[0-9]{8}T[0-9]{6}Z?")?raw:d.isEmpty()?raw:d+" "+raw;
            long parsed=0;String display=value;
            for(String pattern:new String[]{"yyyyMMdd'T'HHmmssX","yyyyMMdd'T'HHmmss","yyyy-MM-dd HH:mm:ss","yyyyMMdd HHmmss","yyyy-MM-dd HH:mm","dd.MM.yyyy HH:mm:ss"}){
                try{java.text.SimpleDateFormat f=new java.text.SimpleDateFormat(pattern,Locale.ROOT);f.setLenient(false);
                    java.text.ParsePosition pos=new java.text.ParsePosition(0);Date v=f.parse(value,pos);
                    if(v!=null&&pos.getIndex()==value.length()){parsed=v.getTime();display=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT,L10n.locale()).format(v);break;}
                }catch(RuntimeException ignored){}
            }
            stamp=parsed;this.time=display.isEmpty()?L10n.t("ui_e5aece045f"):display;
        }
    }

    private String dialNumber="";

    private TextView dialTab,numberDisplay;

    private int lastWidth,lastHeight,columns=2;

    private LinearLayout shell,content;

    private GridView grid;

    private TextView heading,subtitle,empty,allTab,favTab;

    private EditText search;

    private FrameLayout body;

    private View headerRow,tabsRow,railBrand,railMode,holdHint;
    private TextView holdFeedbackLabel;
    private ProgressBar holdFeedbackBar;
    private HoldStar activeHold;
    private int holdSeconds=-1;
    private boolean fromCarPhoneKey;
    private final Runnable resetHoldFeedback=()->{
        if(holdFeedbackLabel!=null)holdFeedbackLabel.setText(L10n.t("ui_634ca5d6cb"));
        if(holdFeedbackBar!=null){holdFeedbackBar.setProgress(0);holdFeedbackBar.setVisibility(View.INVISIBLE);}
    };

    private ContactAdapter adapter;



    private static final class Contact {

        final String name,number,key,legacyKey,search;
        final List<String> numbers;

        Contact(String n,String p) {

            name=n==null || n.trim().isEmpty()?L10n.t("ui_123a8e9b20"):n;

            // Persist identity independently of the translated display name.
            String identityLabel=n==null||n.trim().isEmpty()?"Ohne Namen":n;
            legacyKey=Uri.encode(identityLabel)+"/"+Uri.encode(p==null?"":p);

            numbers=phoneNumbers(p);

            number=TextUtils.join(" · ",numbers);

            TreeSet<String> identityNumbers=new TreeSet<>();

            for(String value:numbers)identityNumbers.add(value.replaceAll("[\\s().-]",""));

            // Same name AND same complete set of numbers only; never merge names alone.

            String identityName=Normalizer.normalize(identityLabel.trim(),Normalizer.Form.NFC)

                .toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");

            key=Uri.encode(identityName)+"/"+Uri.encode(TextUtils.join("|",identityNumbers));

            search=normalize(name+" "+number);

        }

    }

    private static List<String> phoneNumbers(String raw){

        String value=raw==null?"":raw.trim();

        LinkedHashSet<String> result=new LinkedHashSet<>();

        if(value.startsWith("[")){

            try{

                JSONArray array=new JSONArray(value);

                for(int i=0;i<array.length();i++){

                    Object item=array.opt(i);

                    if(!(item instanceof String))throw new JSONException("Not a phone string");

                    String number=((String)item).trim();if(!number.isEmpty())result.add(number);

                }

                return new ArrayList<>(result);

            }catch(JSONException ignored){ /* Preserve unrecognized data rather than guessing. */ }

        }

        if(!value.isEmpty())result.add(value);

        return new ArrayList<>(result);

    }

    private static void verifyContactHandling(){

        Contact array=new Contact(L10n.t("ui_5402945073"), "[\"+49 30 123\"]");

        Contact plain=new Contact(L10n.t("ui_5402945073"), "+4930123");

        Contact otherNumber=new Contact(L10n.t("ui_5402945073"), "+4930456");

        Contact otherName=new Contact("Anderer Name", "+4930123");

        Contact multiple=new Contact(L10n.t("ui_5402945073"), "[\"123\",\"456\"]");

        Contact reversed=new Contact(L10n.t("ui_5402945073"), "[\"456\",\"123\"]");

        if(!array.number.equals("+49 30 123") || !array.key.equals(plain.key)

            || array.key.equals(otherNumber.key) || array.key.equals(otherName.key)

            || !multiple.key.equals(reversed.key)

            || !new Contact(L10n.t("ui_eaf7d94356"),"[]").number.isEmpty()

            || !new Contact(L10n.t("ui_d0b00a9fad"),"[nicht erkannt]").number.equals("[nicht erkannt]"))

            throw new IllegalStateException("Contact normalization verification failed");

        Log.i("OttocastDesign","CONTACT_CHECK passed: arrays, formatting, distinct_numbers, distinct_names, multiple_numbers, empty, unrecognized");

    }

    private static String normalize(String s) {

        return Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}","")

            .toLowerCase(Locale.ROOT).replaceAll("[\\s()+.\\-/]","");

    }

    private int dp(float n){return Math.round(uiContext.getResources().getDisplayMetrics().density*n);}

    private TextView text(String value,float size,int color){

        TextView t=new TextView(uiContext);t.setText(value);t.setTextSize(size);t.setTextColor(color);

        t.setFontFeatureSettings("kern");return t;

    }

    private GradientDrawable shape(int color,float radius){

        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;

    }

    private android.graphics.drawable.Drawable surface(int color,int accent,float radius){

        GradientDrawable d=shape(color,radius);d.setStroke(dp(1),Color.argb(45,Color.red(accent),Color.green(accent),Color.blue(accent)));

        return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x2294e4ce),d,null);

    }

    private TextView action(String label,int icon,Runnable click){

        TextView t=text(label,15,MUTED);t.setGravity(Gravity.CENTER_VERTICAL);

        t.setPadding(dp(12),0,dp(12),0);t.setMinHeight(dp(48));

        if(icon!=0){Icon d=new Icon(icon,MUTED);d.setBounds(0,0,dp(22),dp(22));t.setCompoundDrawables(d,null,null,null);t.setCompoundDrawablePadding(dp(8));}

        t.setBackground(surface(PANEL,MUTED,12));t.setOnClickListener(v->click.run());return t;

    }

    @Override public void onCreate(Bundle state){

        // Public build: external intents cannot enable demo or protocol checks.

        super.onCreate(state);
        initializeRecommendedOptions();
        fromCarPhoneKey=state==null?getIntent().getBooleanExtra("fromCarPhoneKey",false):state.getBoolean("fromCarPhoneKey",false);

        L10n.preview(demo?getIntent().getStringExtra("previewLanguage"):null);

        uiContext=this;

        // App-local demo resources, for layout verification; never changes device settings.

        int density=getIntent().getIntExtra("previewDensity",0);

        if(demo && (density==160||density==240||density==360||density==480)){

            Configuration c=new Configuration(getResources().getConfiguration());c.densityDpi=density;c.fontScale=1f;

            uiContext=new android.view.ContextThemeWrapper(createConfigurationContext(c),android.R.style.Theme_Material_NoActionBar);

        }

        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);

        getWindow().getDecorView().setSystemUiVisibility(0);

        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        favorites=new HashSet<>(getSharedPreferences("design",MODE_PRIVATE).getStringSet("favorites",Collections.emptySet()));

        if(state!=null){query=state.getString("query","");onlyFavorites=state.getBoolean("favorites",false);dialMode=state.getBoolean("dial",false);dialNumber=state.getString("number","");}

        else dialMode=getIntent().getBooleanExtra("showDialpad",false);
        if(state!=null){callsMode=state.getBoolean("calls",false);settingsMode=state.getBoolean("settings",false);callFilter=state.getInt("callFilter",0);}
        else {String section=getIntent().getStringExtra("section");callsMode="calls".equals(section);settingsMode="settings".equals(section);}
        if(callsMode||settingsMode)dialMode=false;

        if(state!=null){dialContactName=state.getString("dialName","");callMode=state.getBoolean("callMode",false);}
        readDialIntent(getIntent());
        shell=new LinearLayout(uiContext);shell.setBackgroundColor(BG);

        shell.setFocusableInTouchMode(true);

        shell.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{

            int w=r-l,h=b-t;

            if(w==lastWidth && h==lastHeight)return;

            lastWidth=w;lastHeight=h;

            boolean nextRail=w>=dp(440) && w>h*1.35f;

            boolean nextCompact=h<dp(400);

            if(content==null || nextRail!=rail || nextCompact!=compact){

                rail=nextRail;compact=nextCompact;handler.post(this::buildLayout);

            }else {updateColumns();fitHeight();}

        });

        int previewWidth=demo?getIntent().getIntExtra("previewWidthDp",0):0;

        if(previewWidth>=260 && previewWidth<=400){

            FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(BG);

            FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(previewWidth),-1,Gravity.CENTER);

            frame.addView(shell,p);setContentView(frame);

        }else setContentView(shell);

        if(demo){loadDemo();loadDemoCalls();PhoneCall.verifyWireReader();
            String preview=getIntent().getStringExtra("previewCall");
            if(preview!=null){int stateValue="incoming".equals(preview)?4:"active".equals(preview)?0:"held".equals(preview)?1:2;demoCall=new PhoneCall("demo",1,stateValue,"0300000010",false);callMode=true;}
        }else {
            getSharedPreferences("phone",MODE_PRIVATE).edit().putBoolean("enabled",true).apply();
            PhoneService.ensure(this);backend=PhoneService.connect(this);readContacts();
        }

    }

    private void buildLayout(){

        if(destroyed)return;
        if(activeHold!=null)activeHold.cancelHold();handler.removeCallbacks(resetHoldFeedback);

        boolean focused=search!=null && search.hasFocus();

        int selection=search==null?query.length():search.getSelectionStart();

        shell.removeAllViews();shell.setOrientation(rail?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);

        adapter=null;grid=null;search=null;numberDisplay=null;historyRows=null;historyCount=null;dialCallButton=null;dialContactLabel=null;callHintLabel=null;callDuration=null;

        headerRow=null;tabsRow=null;railBrand=null;railMode=null;holdHint=null;holdFeedbackLabel=null;holdFeedbackBar=null;

        if(rail)buildRail();

        content=new LinearLayout(uiContext);content.setOrientation(LinearLayout.VERTICAL);

        int pad=dp(compact?12:24);content.setPadding(pad,dp(compact?8:20),pad,dp(8));

        shell.addView(content,new LinearLayout.LayoutParams(rail?0:-1,rail?-1:0,1));

        if(callMode){buildConversation();return;}
        if(dialMode){buildDialpad();return;}
        if(callsMode){buildCalls();return;}
        if(settingsMode){buildSettings();return;}

        LinearLayout header=new LinearLayout(uiContext);header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titles=new LinearLayout(uiContext);titles.setOrientation(LinearLayout.VERTICAL);

        heading=text(L10n.t("ui_4a7fd0ffba"),compact?24:32,TEXT);heading.setTypeface(null,Typeface.BOLD);titles.addView(heading);

        subtitle=text("",compact?12:14,MUTED);titles.addView(subtitle);

        header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));

        header.addView(iconButton(3,L10n.t("ui_ced2d643a9"),()->{if(!demo)readContacts();}));

        header.addView(iconButton(4,L10n.t("ui_5b12915290"),this::showInfo));

        headerRow=header;content.addView(header,new LinearLayout.LayoutParams(-1,dp(compact?48:68)));

        if(!rail){

            LinearLayout tabs=horizontalTabs();

            tabsRow=tabs;LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.setMargins(0,dp(4),0,dp(10));content.addView(tabs,tp);

        }

        LinearLayout searchBox=new LinearLayout(uiContext);searchBox.setGravity(Gravity.CENTER_VERTICAL);

        searchBox.setPadding(dp(12),0,0,0);searchBox.setBackground(surface(PANEL,MUTED,14));

        ImageView searchIcon=new ImageView(uiContext);searchIcon.setImageDrawable(new Icon(5,MUTED));

        searchBox.addView(searchIcon,new LinearLayout.LayoutParams(dp(20),dp(20)));

        search=new EditText(uiContext);search.setId(100);search.setSingleLine(true);search.setTextSize(17);search.setTextColor(TEXT);

        search.setHintTextColor(MUTED);search.setHint(L10n.t("ui_7509cb8e19"));search.setBackgroundColor(Color.TRANSPARENT);

        search.setPadding(dp(10),0,dp(4),0);search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);

        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);

        search.setText(query);search.setSelectAllOnFocus(false);

        search.setOnEditorActionListener((v,id,event)->{((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);search.clearFocus();return true;});

        searchBox.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));

        searchBox.addView(iconButton(6,L10n.t("ui_9c273b021e"),()->search.setText("")));

        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int st,int before,int count){query=s.toString();filter();}public void afterTextChanged(Editable e){}});

        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(48));sp.setMargins(0,dp(4),0,dp(compact?10:18));content.addView(searchBox,sp);

        LinearLayout feedback=new LinearLayout(uiContext);feedback.setOrientation(LinearLayout.VERTICAL);feedback.setPadding(dp(2),0,dp(2),dp(4));
        holdFeedbackLabel=text(L10n.t("ui_634ca5d6cb"),12,MUTED);holdFeedbackLabel.setSingleLine();holdFeedbackLabel.setEllipsize(TextUtils.TruncateAt.END);feedback.addView(holdFeedbackLabel,new LinearLayout.LayoutParams(-1,dp(20)));
        holdFeedbackBar=new ProgressBar(uiContext,null,android.R.attr.progressBarStyleHorizontal);holdFeedbackBar.setMax(1000);
        LayerDrawable holdTrack=new LayerDrawable(new Drawable[]{shape(0xff203650,4),new ClipDrawable(shape(0xff4b9dff,4),Gravity.LEFT,ClipDrawable.HORIZONTAL)});holdTrack.setId(0,android.R.id.background);holdTrack.setId(1,android.R.id.progress);holdFeedbackBar.setProgressDrawable(holdTrack);holdFeedbackBar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff4b9dff));holdFeedbackBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff203650));holdFeedbackBar.setPadding(0,0,0,0);
        holdFeedbackBar.setVisibility(View.INVISIBLE);feedback.addView(holdFeedbackBar,new LinearLayout.LayoutParams(-1,dp(12)));
        holdHint=feedback;content.addView(feedback,new LinearLayout.LayoutParams(-1,dp(36)));

        body=new FrameLayout(uiContext);content.addView(body,new LinearLayout.LayoutParams(-1,0,1));

        grid=new GridView(uiContext);grid.setHorizontalSpacing(dp(10));grid.setVerticalSpacing(dp(10));

        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);grid.setClipToPadding(false);grid.setPadding(0,0,0,dp(8));

        grid.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));

        grid.setVerticalScrollBarEnabled(false);

        adapter=new ContactAdapter();grid.setAdapter(adapter);body.addView(grid,new FrameLayout.LayoutParams(-1,-1));

        empty=text("",18,MUTED);empty.setGravity(Gravity.CENTER);empty.setPadding(dp(16),dp(16),dp(16),dp(16));body.addView(empty,new FrameLayout.LayoutParams(-1,-1));

        body.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->updateColumns());

        if(focused){search.requestFocus();search.setSelection(Math.min(Math.max(0,selection),query.length()));}

        filter();fitHeight();handler.post(this::updateColumns);

    }

    private void fitHeight(){

        if(dialMode||callsMode||settingsMode||callMode)return;

        // Keep search and results visible when an on-screen keyboard reduces the window.

        boolean next=lastHeight<dp(230);

        boolean changed=shortMode!=next;shortMode=next;

        int visibility=shortMode?View.GONE:View.VISIBLE;

        for(View v:new View[]{headerRow,tabsRow,railBrand,railMode,holdHint})if(v!=null)v.setVisibility(visibility);

        if(changed && adapter!=null)adapter.notifyDataSetChanged();

    }

    private TextView navigationItem(String label,int kind,Runnable click){
        TextView item=action(label,0,click);item.setTag(kind);item.setGravity(Gravity.CENTER);
        item.setPadding(dp(2),dp(2),dp(2),dp(2));item.setTextSize(13);item.setSingleLine();item.setAutoSizeTextTypeUniformWithConfiguration(11,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);item.setCompoundDrawablePadding(dp(1));spaceButtonSymbol(item);return item;
    }
    private void spaceButtonSymbol(TextView button){
        button.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            android.graphics.drawable.Drawable icon=button.getCompoundDrawables()[1];if(icon==null)return;
            android.graphics.Paint.FontMetricsInt font=button.getPaint().getFontMetricsInt();
            int room=button.getHeight()-icon.getBounds().height()-button.getCompoundDrawablePadding()-(font.bottom-font.top)-dp(2);
            int inset=Math.max(dp(2),Math.min(Math.max(dp(6),Math.min(dp(12),Math.round(button.getHeight()*.18f))),room));
            if(button.getPaddingTop()!=inset)button.setPadding(dp(2),inset,dp(2),dp(2));
        });
    }
    private TextView[] navigation(){
        allTab=navigationItem(L10n.t("ui_4a7fd0ffba"),1,()->selectTab(false));favTab=navigationItem(L10n.t("ui_9f50b3eb22"),10,()->selectTab(true));
        dialTab=navigationItem(L10n.t("ui_584ddfa1c3"),11,this::selectDialpad);callsTab=navigationItem(L10n.t("ui_d233a94d85"),7,()->selectSection(false));settingsTab=navigationItem(L10n.t("ui_3789b70204"),12,()->selectSection(true));
        tabStyle(allTab,!callMode&&!dialMode&&!callsMode&&!settingsMode&&!onlyFavorites);tabStyle(favTab,!callMode&&!dialMode&&!callsMode&&!settingsMode&&onlyFavorites);
        tabStyle(dialTab,!callMode&&dialMode);tabStyle(callsTab,!callMode&&callsMode);tabStyle(settingsTab,!callMode&&settingsMode);
        if(!rail&&!phoneCalls().isEmpty()){TextView conversation=navigationItem(L10n.t("ui_3cd76eb7ac"),7,()->{callMode=true;buildLayout();});tabStyle(conversation,callMode);return new TextView[]{allTab,favTab,dialTab,callsTab,settingsTab,conversation};}
        return new TextView[]{allTab,favTab,dialTab,callsTab,settingsTab};
    }
    private void buildRail(){
        ScrollView scroll=new ScrollView(uiContext);scroll.setFillViewport(true);scroll.setBackgroundColor(0xff142231);
        shell.addView(scroll,new LinearLayout.LayoutParams(dp(lastWidth>=dp(800)?160:112),-1));
        LinearLayout nav=new LinearLayout(uiContext);nav.setOrientation(LinearLayout.VERTICAL);nav.setPadding(dp(10),dp(8),dp(10),dp(8));
        // Fill taller windows evenly, retaining a scrollable touch target minimum on short displays.
        nav.setMinimumHeight(dp(40+5*(48+4)+16));scroll.addView(nav,new ScrollView.LayoutParams(-1,-2));
        String brand=L10n.t("brand_short");
        if(lastWidth<dp(800))brand=brand.replace(" ","\n");
        TextView title=text(brand,20,MINT);title.setSingleLine(false);title.setMaxLines(2);title.setIncludeFontPadding(false);title.setAutoSizeTextTypeUniformWithConfiguration(14,20,1,android.util.TypedValue.COMPLEX_UNIT_SP);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);
        if(!phoneCalls().isEmpty()){title.setText(L10n.t("ui_3cd76eb7ac"));title.setContentDescription(L10n.t("ui_9c6e34e60c"));title.setOnClickListener(v->{callMode=true;buildLayout();});}
        nav.addView(title,new LinearLayout.LayoutParams(-1,dp(40)));railBrand=title;
        for(TextView tab:navigation()){tab.setMinHeight(dp(48));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,0,1);p.topMargin=dp(4);nav.addView(tab,p);}
    }
    private View iconButton(int kind,String description,Runnable click){

        ImageView v=new ImageView(uiContext);v.setImageDrawable(new Icon(kind,MUTED));v.setPadding(dp(13),dp(13),dp(13),dp(13));

        v.setContentDescription(description);v.setBackground(surface(Color.TRANSPARENT,MUTED,12));

        v.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));v.setOnClickListener(w->click.run());return v;

    }

    private void updateColumns(){

        if(grid==null || grid.getWidth()==0)return;

        int w=grid.getWidth();int minimum=dp(compact?150:200);

        int n=Math.max(1,Math.min(5,(w+dp(10))/(minimum+dp(10))));

        if(n!=columns || grid.getNumColumns()!=n){columns=n;grid.setNumColumns(n);if(adapter!=null)adapter.notifyDataSetChanged();

            Log.i("OttocastDesign","LAYOUT width_dp="+Math.round(lastWidth/uiContext.getResources().getDisplayMetrics().density)+" height_dp="+Math.round(lastHeight/uiContext.getResources().getDisplayMetrics().density)+" rail="+rail+" columns="+n+" demo="+demo);}

    }

    private LinearLayout horizontalTabs(){
        LinearLayout host=new LinearLayout(uiContext);HorizontalScrollView scroll=new HorizontalScrollView(uiContext);scroll.setHorizontalScrollBarEnabled(false);
        host.addView(scroll,new LinearLayout.LayoutParams(-1,dp(48)));LinearLayout tabs=new LinearLayout(uiContext);scroll.addView(tabs);
        TextView selected=null;for(TextView tab:navigation()){
            tab.setTextSize(13);tab.setGravity(Gravity.CENTER);tab.setPadding(dp(4),0,dp(4),0);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(88),dp(48));p.rightMargin=dp(6);tabs.addView(tab,p);if(tab.isSelected())selected=tab;
        }
        final TextView active=selected;if(active!=null)scroll.post(()->scroll.smoothScrollTo(Math.max(0,active.getLeft()-dp(20)),0));return host;
    }
    private void hideKeyboard(){

        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(shell.getWindowToken(),0);

    }

    private void clearSearchForNavigation(){query="";if(search!=null)search.clearFocus();}
    private void selectDialpad(){clearSearchForNavigation();callMode=false;hideKeyboard();dialMode=true;callsMode=false;settingsMode=false;buildLayout();}
    private void selectSection(boolean settings){clearSearchForNavigation();callMode=false;hideKeyboard();dialMode=false;callsMode=!settings;settingsMode=settings;buildLayout();
        if(backend!=null)backend.refresh();if(callsMode)readHistory();}

    private void selectTab(boolean favorite){
        clearSearchForNavigation();callMode=false;hideKeyboard();onlyFavorites=favorite;dialMode=false;callsMode=false;settingsMode=false;buildLayout();if(grid!=null)grid.setSelection(0);
    }
    private void buildDialpad(){

        if(!rail){LinearLayout tabs=horizontalTabs();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));p.topMargin=dp(6);p.bottomMargin=dp(6);content.addView(tabs,p);}

        ScrollView scroll=new ScrollView(uiContext);scroll.setFillViewport(true);scroll.setClipToPadding(false);

        LinearLayout.LayoutParams scrollP=new LinearLayout.LayoutParams(-1,0,1);content.addView(scroll,scrollP);

        LinearLayout area=new LinearLayout(uiContext);area.setOrientation(LinearLayout.VERTICAL);area.setMinimumHeight(dp(302));

        scroll.addView(area,new ScrollView.LayoutParams(-1,-1));

        LinearLayout display=new LinearLayout(uiContext);display.setGravity(Gravity.CENTER_VERTICAL);display.setBackground(surface(PANEL,MUTED,12));

        numberDisplay=text("",26,TEXT);numberDisplay.setMaxLines(2);numberDisplay.setGravity(Gravity.CENTER_VERTICAL);

        numberDisplay.setPadding(dp(12),dp(2),dp(8),dp(2));numberDisplay.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);

        numberDisplay.setAutoSizeTextTypeUniformWithConfiguration(16,26,1,android.util.TypedValue.COMPLEX_UNIT_SP);

        LinearLayout identity=new LinearLayout(uiContext);identity.setOrientation(LinearLayout.VERTICAL);
        dialContactLabel=text("",12,MINT);dialContactLabel.setSingleLine();dialContactLabel.setEllipsize(TextUtils.TruncateAt.END);dialContactLabel.setPadding(dp(12),0,dp(8),0);identity.addView(dialContactLabel);
        identity.addView(numberDisplay,new LinearLayout.LayoutParams(-1,0,1));display.addView(identity,new LinearLayout.LayoutParams(0,dp(48),1));

        display.addView(iconButton(9,L10n.t("ui_2c7ecfa18f"),()->{if(!dialNumber.isEmpty()){dialContactName="";dialNumber=dialNumber.substring(0,dialNumber.length()-1);updateNumber();}}));

        TextView clear=action(L10n.t("ui_7bb209425a"),0,()->{dialContactName="";dialNumber="";updateNumber();});clear.setGravity(Gravity.CENTER);clear.setPadding(dp(6),0,dp(6),0);clear.setTextSize(13);

        clear.setContentDescription(L10n.t("ui_46be9f09e5"));display.addView(clear,new LinearLayout.LayoutParams(dp(60),dp(48)));

        area.addView(display,new LinearLayout.LayoutParams(-1,dp(48)));

        LinearLayout keys=new LinearLayout(uiContext);keys.setOrientation(LinearLayout.VERTICAL);keys.setMinimumHeight(dp(198));

        LinearLayout.LayoutParams keysP=new LinearLayout.LayoutParams(-1,0,1);keysP.topMargin=dp(4);area.addView(keys,keysP);

        String[] digits={"1","2","3","4","5","6","7","8","9","*","0","#"};

        for(int row=0;row<4;row++){

            LinearLayout line=new LinearLayout(uiContext);line.setMinimumHeight(dp(48));

            for(int col=0;col<3;col++){

                String digit=digits[row*3+col];

                LinearLayout key=new LinearLayout(uiContext);key.setOrientation(LinearLayout.VERTICAL);key.setGravity(Gravity.CENTER);

                key.setMinimumHeight(dp(48));key.setBackground(surface(PANEL,MUTED,14));

                TextView main=text(digit,compact?28:36,TEXT);main.setGravity(Gravity.CENTER);key.addView(main);

                if(digit.equals("0")){TextView plus=text("+",10,MUTED);plus.setGravity(Gravity.CENTER);key.addView(plus);}

                key.setContentDescription(digit.equals("0")?L10n.t("ui_f8d7274d5a"):digit.equals("*")?L10n.t("ui_451470509e"):digit.equals("#")?L10n.t("ui_c5f6f6af5c"):digit);

                key.setOnClickListener(v->{if(dialNumber.length()<32){dialContactName="";dialNumber+=digit;updateNumber();v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);}});

                if(digit.equals("0")){

                    key.setOnLongClickListener(v->{if(dialNumber.isEmpty()){dialContactName="";dialNumber="+";updateNumber();}return true;});

                    configureZeroHold(key);

                }

                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);if(col<2)p.rightMargin=dp(8);line.addView(key,p);

            }

            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,0,1);if(row<3)p.bottomMargin=dp(2);keys.addView(line,p);

        }

        LinearLayout call=new LinearLayout(uiContext);call.setOrientation(LinearLayout.HORIZONTAL);call.setGravity(Gravity.CENTER);

        call.setBackground(shape(0xff55d69a,14));dialCallButton=call;call.setOnClickListener(v->requestDial());

        call.setContentDescription(L10n.t("ui_45a93dfb0e"));

        ImageView phone=new ImageView(uiContext);phone.setImageDrawable(new Icon(7,0xff103a29));phone.setEnabled(false);

        call.addView(phone,new LinearLayout.LayoutParams(dp(24),dp(24)));

        LinearLayout caption=new LinearLayout(uiContext);caption.setOrientation(LinearLayout.VERTICAL);caption.setGravity(Gravity.CENTER);caption.setPadding(dp(12),0,0,0);

        TextView callTitle=text(L10n.t("ui_45a93dfb0e"),18,0xff103a29);callTitle.setTypeface(null,Typeface.BOLD);callTitle.setGravity(Gravity.CENTER);caption.addView(callTitle);

        TextView callHint=text("",11,0xff174b34);callHintLabel=callHint;callHint.setSingleLine();callHint.setMaxWidth(dp(230));callHint.setEllipsize(TextUtils.TruncateAt.END);callHint.setGravity(Gravity.CENTER);caption.addView(callHint);

        call.addView(caption);LinearLayout.LayoutParams callP=new LinearLayout.LayoutParams(-1,dp(48));callP.topMargin=dp(4);area.addView(call,callP);

        updateNumber();

    }

    private List<PhoneCall> phoneCalls(){return demo?(demoCall==null?Collections.emptyList():Collections.singletonList(demoCall)):PhoneService.calls();}
    private void readDialIntent(Intent intent){
        if(intent==null)return;String action=intent.getAction();Uri data=intent.getData();
        if((Intent.ACTION_DIAL.equals(action)||Intent.ACTION_VIEW.equals(action))&&data!=null&&"tel".equalsIgnoreCase(data.getScheme())){
            dialNumber=PhoneCall.cleanNumber(data.getSchemeSpecificPart());dialContactName="";dialMode=true;callsMode=false;settingsMode=false;callMode=false;
        }else if(Intent.ACTION_DIAL.equals(action)){dialMode=true;callsMode=false;settingsMode=false;}
        // An external request only pre-fills the UI, never calls a number.
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);
        if(intent.hasExtra("fromCarPhoneKey"))fromCarPhoneKey=intent.getBooleanExtra("fromCarPhoneKey",false);
        else if(Intent.ACTION_DIAL.equals(intent.getAction())||Intent.ACTION_VIEW.equals(intent.getAction())||Intent.ACTION_MAIN.equals(intent.getAction())&&intent.hasCategory(Intent.CATEGORY_LAUNCHER))fromCarPhoneKey=false;
        
        readDialIntent(intent);if(fromCarPhoneKey){clearSearchForNavigation();hideKeyboard();callMode=false;dialMode=true;callsMode=false;settingsMode=false;}if(intent.getBooleanExtra("showCall",false))callMode=!phoneCalls().isEmpty();buildLayout();
    }
    @Override public void onBackPressed(){
        if(fromCarPhoneKey){try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));finish();return;}catch(RuntimeException ignored){}}
        super.onBackPressed();
    }
    @Override protected void onStart(){super.onStart();if(!demo){backend=PhoneService.connect(this);PhoneService.observers.add(phoneObserver);handler.post(this::onPhoneChanged);}}
    @Override protected void onStop(){PhoneService.observers.remove(phoneObserver);super.onStop();}
    @Override protected void onResume(){super.onResume();resumed=true;if(updates==null)updates=new UpdateChecker(this,()->{if(settingsMode&&content!=null&&!destroyed)buildLayout();});updates.resume();if(settingsMode&&content!=null)buildLayout();handler.post(this::maybeOfferRecommendedSetup);}
    @Override protected void onPause(){resumed=false;if(recommendedSetup!=null){recommendedSetup.dismiss();recommendedSetup=null;}if(updates!=null)updates.pause();super.onPause();}
    private boolean samePhoneMeta(P3Backend.Snapshot a,P3Backend.Snapshot b){return a!=null&&a.ready==b.ready&&Objects.equals(a.active,b.active)&&Objects.equals(a.name,b.name)&&Objects.equals(a.autoConnect,b.autoConnect)&&Objects.equals(a.autoAnswer,b.autoAnswer)&&a.connected.equals(b.connected);}
    private void onPhoneChanged(){
        if(destroyed||demo)return;backend=PhoneService.backend;if(backend==null){updateDialAvailability();return;}
        if(!Objects.equals(contactsPhone,backend.state.active))readContacts();
        if(callsMode&&!Objects.equals(historyPhone,backend.state.active))readHistory();
        List<PhoneCall> calls=phoneCalls();StringBuilder signature=new StringBuilder();for(PhoneCall c:calls)signature.append(c.signature()).append('|');
        boolean pending=!backend.pendingDialNumber.isEmpty();if(calls.isEmpty()&&pending)signature.append("pending/").append(backend.pendingDialUntil);
        String next=signature.toString();boolean changed=!next.equals(phoneSignature);
        if(changed){String old=phoneSignature;phoneSignature=next;callBusy=false;
            if(!next.isEmpty()){callMode=true;hideKeyboard();buildLayout();}
            else if(callMode){callMode=false;buildLayout();if(!old.isEmpty()){Toast.makeText(this,old.startsWith("pending/")?L10n.t("ui_2aab605971"):L10n.t("ui_30f7ec39db"),Toast.LENGTH_LONG).show();readHistory();}}
        }else if(settingsMode&&!samePhoneMeta(previousPhoneMeta,backend.state)&&!callMode)buildLayout();
        else if(callMode&&(previousCallsKnown!=backend.callsKnown||!samePhoneMeta(previousPhoneMeta,backend.state)))buildLayout();
        previousPhoneMeta=backend.state;previousCallsKnown=backend.callsKnown;updateDialAvailability();updateCallDuration();if(updates!=null)updates.tick();
        boolean accessibilityReady=CallOverlayService.available();if(settingsMode&&previousAccessibilityReady!=accessibilityReady)buildLayout();previousAccessibilityReady=accessibilityReady;
        if(!phoneCalls().isEmpty()&&recommendedSetup!=null){recommendedSetup.dismiss();recommendedSetup=null;}else maybeOfferRecommendedSetup();
    }
    private void prepareDial(String name,String raw){
        String n=PhoneCall.cleanNumber(raw);if(n.isEmpty()){Toast.makeText(this,L10n.t("ui_fa7549534d"),Toast.LENGTH_LONG).show();return;}
        dialNumber=n;dialContactName=name;selectDialpad();
    }
    private void updateDialAvailability(){
        if(dialCallButton==null)return;
        boolean valid=!PhoneCall.cleanNumber(dialNumber).isEmpty(),idle=phoneCalls().isEmpty();
        boolean available=demo||backend!=null&&backend.state.ready&&backend.callsKnown&&backend.reportedCallState==7&&backend.state.connected.contains(backend.state.active)&&SystemClock.elapsedRealtime()>=backend.pendingDialUntil;
        boolean enabled=valid&&idle&&available&&!callBusy;dialCallButton.setEnabled(enabled);dialCallButton.setAlpha(enabled?1f:.5f);
        if(callHintLabel!=null)callHintLabel.setText(demo?L10n.t("ui_204bfd041c"):!valid?L10n.t("ui_b48461ea6f"):!idle?L10n.t("ui_d41967bdff"):!available?L10n.t("ui_a7f20790ec"):L10n.t("ui_1aa36ab38b")+(backend.state.name.isEmpty()?L10n.t("ui_85b94c41f3"):backend.state.name));
    }
    private void requestDial(){
        if(callBusy)return;String number=PhoneCall.cleanNumber(dialNumber);if(number.isEmpty())return;
        if(demo){demoCall=new PhoneCall("demo",1,2,number,false);callMode=true;buildLayout();Log.i("OttocastPhoneTest","DEMO dial simulated; phone_commands=0");return;}
        if(backend==null||!phoneCalls().isEmpty())return;callBusy=true;updateDialAvailability();
        backend.dial(number,backend.state.active,(ok,message)->{callBusy=false;onPhoneChanged();if(!ok)Toast.makeText(this,message,Toast.LENGTH_LONG).show();updateDialAvailability();});
    }
    private String callerName(PhoneCall call){
        if(call.system!=null){android.telecom.Call.Details d=call.system.getDetails();if(d!=null&&d.getCallerDisplayName()!=null&&!d.getCallerDisplayName().toString().isEmpty())return d.getCallerDisplayName().toString();}
        String n=normalize(call.number);if(!n.isEmpty())for(Contact c:contacts)for(String p:c.numbers)if(normalize(p).equals(n))return c.name;
        if(!dialContactName.isEmpty()&&PhoneCall.cleanNumber(dialNumber).equals(PhoneCall.cleanNumber(call.number)))return dialContactName;
        return call.number.isEmpty()?L10n.t("ui_168860b649"):L10n.t("ui_7203ff76ec");
    }
    private String callStateText(PhoneCall call){return call.state==4?L10n.t("ui_43df471cf5"):call.state==5?L10n.t("ui_edb39590fb"):call.state==0?L10n.t("ui_8e38fb5c0b"):call.state==1||call.state==6?L10n.t("ui_132a54b852"):call.state==2?L10n.t("ui_0c4bb2306f"):call.state==3?L10n.t("ui_557c31dd22"):L10n.t("ui_4e1b6e7f05");}
    private TextView phoneButton(String title,int color,Runnable click){TextView button=action(title,0,click);button.setTextSize(18);button.setTypeface(null,Typeface.BOLD);button.setTextColor(color==0xff55d69a?0xff103a29:TEXT);button.setGravity(Gravity.CENTER);button.setBackground(shape(color,12));return button;}
    private void buildConversation(){
        ScrollView scroll=new ScrollView(uiContext);scroll.setFillViewport(true);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout area=new LinearLayout(uiContext);area.setOrientation(LinearLayout.VERTICAL);area.setGravity(Gravity.CENTER_HORIZONTAL);area.setMinimumHeight(dp(280));scroll.addView(area,new ScrollView.LayoutParams(-1,-1));
        List<PhoneCall> all=phoneCalls();PhoneCall current=all.isEmpty()?null:all.get(0);
        TextView header=text(demo?L10n.t("ui_1a0e5f0dad"):L10n.t("ui_3cd76eb7ac"),15,MUTED);header.setGravity(Gravity.CENTER);area.addView(header,new LinearLayout.LayoutParams(-1,dp(28)));
        TextView name=text(current==null?dialContactName.isEmpty()?L10n.t("ui_7203ff76ec"):dialContactName:callerName(current),26,TEXT);name.setTypeface(null,Typeface.BOLD);name.setGravity(Gravity.CENTER);name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);area.addView(name,new LinearLayout.LayoutParams(-1,-2));
        TextView number=text(current==null?backend==null?dialNumber:backend.pendingDialNumber:current.number.isEmpty()?L10n.t("ui_2cb4848b46"):current.number,19,MINT);number.setGravity(Gravity.CENTER);number.setMaxLines(2);area.addView(number,new LinearLayout.LayoutParams(-1,-2));
        TextView status=text(current==null?L10n.t("ui_afabaf01b2"):callStateText(current),17,current!=null&&current.ringing()?0xff78b8ff:MUTED);status.setGravity(Gravity.CENTER);status.setPadding(0,dp(10),0,dp(4));area.addView(status,new LinearLayout.LayoutParams(-1,-2));
        callDuration=text("",20,TEXT);callDuration.setGravity(Gravity.CENTER);area.addView(callDuration,new LinearLayout.LayoutParams(-1,dp(28)));updateCallDuration();
        area.addView(new View(uiContext),new LinearLayout.LayoutParams(1,0,1));
        if(current!=null){
            boolean safe=demo||current.system!=null||backend!=null&&backend.callsKnown&&all.size()==1&&!current.multiParty&&current.state!=5&&current.address.equals(backend.state.active);
            TextView detail=text(all.size()>1?L10n.t("ui_8f47968cd7"):!safe?L10n.t("ui_06b0209b23"):current.system!=null?L10n.t("ui_e311193b27"):L10n.t("ui_a4c29dd0ee"),12,MUTED);detail.setGravity(Gravity.CENTER);area.addView(detail);
            LinearLayout controls=new LinearLayout(uiContext);
            if(current.ringing()){
                TextView accept=phoneButton(L10n.t("ui_c1c1e0405a"),0xff55d69a,()->actOnCall(current,113));accept.setContentDescription(L10n.t("ui_7a0aa22a0f"));accept.setEnabled(safe&&!callBusy);accept.setAlpha(safe&&!callBusy?1f:.4f);LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,dp(56),1);a.rightMargin=dp(8);controls.addView(accept,a);
            }
            TextView end=phoneButton(current.ringing()?L10n.t("ui_6a0ac7965b"):L10n.t("ui_3808f81c00"),0xffba454e,()->actOnCall(current,current.ringing()?114:117));end.setContentDescription(current.ringing()?L10n.t("ui_e7159df933"):L10n.t("ui_0f4cd29e58"));end.setEnabled(safe&&!callBusy);end.setAlpha(safe&&!callBusy?1f:.4f);controls.addView(end,new LinearLayout.LayoutParams(0,dp(56),1));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(56));cp.topMargin=dp(8);area.addView(controls,cp);
        }else{
            TextView back=phoneButton(L10n.t("ui_1499277e89"),0xff203a3a,this::selectDialpad);area.addView(back,new LinearLayout.LayoutParams(-1,dp(48)));
        }
        TextView back=action(L10n.t("ui_498843055d"),0,()->selectTab(false));back.setGravity(Gravity.CENTER);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(48));bp.topMargin=dp(6);area.addView(back,bp);
    }
    private void updateCallDuration(){
        if(callDuration==null)return;List<PhoneCall> calls=phoneCalls();if(calls.isEmpty()||calls.get(0).state!=0){callDuration.setText("");return;}
        PhoneCall c=calls.get(0);String duration=demo?demoDuration:backend==null?"":backend.liveDuration;
        if(c.system!=null){long connected=c.system.getDetails().getConnectTimeMillis();if(connected>0){long seconds=Math.max(0,(System.currentTimeMillis()-connected)/1000);duration=String.format(Locale.ROOT,"%02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60);}}
        callDuration.setText(duration.isEmpty()?L10n.t("ui_49f6c56020"):L10n.t("ui_9f9b2b84b1")+duration);
    }
    private void actOnCall(PhoneCall current,int action){
        if(callBusy)return;
        if(demo){if(action==113)demoCall=new PhoneCall("demo",1,0,current.number,false);else{demoCall=null;callMode=false;dialMode=true;}buildLayout();Log.i("OttocastPhoneTest","DEMO call action simulated; phone_commands=0");return;}
        callBusy=true;buildLayout();
        if(current.system!=null){
            try{if(!SystemCallService.snapshot().stream().anyMatch(c->c.system==current.system&&c.state==current.state))throw new IllegalStateException();
                if(action==113)current.system.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY);else if(action==114)current.system.reject(false,null);else current.system.disconnect();
            }catch(RuntimeException e){Toast.makeText(this,L10n.t("ui_e7e0d24e32"),Toast.LENGTH_LONG).show();}
        }else if(backend!=null)backend.callAction(current,action,(ok,message)->{if(!ok){callBusy=false;buildLayout();Toast.makeText(this,message,Toast.LENGTH_LONG).show();}});
        handler.postDelayed(()->{if(!destroyed){callBusy=false;if(callMode)buildLayout();}},4000);
    }
    private String defaultPhoneStatus(){
        if(demo)return L10n.t("ui_f39dffbf22");
        android.app.role.RoleManager roles=getSystemService(android.app.role.RoleManager.class);
        if(roles==null||!roles.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER))return L10n.t("ui_20855a2cda");
        return roles.isRoleHeld(android.app.role.RoleManager.ROLE_DIALER)?L10n.t("ui_6a024f4517"):L10n.t("ui_f39dffbf22");
    }
    private void requestDefaultPhone(){
        if(demo){Toast.makeText(this,L10n.t("ui_1bed8ba483"),Toast.LENGTH_SHORT).show();return;}
        android.app.role.RoleManager roles=getSystemService(android.app.role.RoleManager.class);
        if(roles==null||!roles.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER)){Toast.makeText(this,L10n.t("ui_b8cd2b18a9"),Toast.LENGTH_LONG).show();return;}
        if(roles.isRoleHeld(android.app.role.RoleManager.ROLE_DIALER)){Toast.makeText(this,L10n.t("ui_10a6a6bb8d"),Toast.LENGTH_LONG).show();return;}
        try{startActivityForResult(roles.createRequestRoleIntent(android.app.role.RoleManager.ROLE_DIALER),81);}catch(RuntimeException e){Toast.makeText(this,L10n.t("ui_77a652257f"),Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==81){if(settingsMode)buildLayout();Toast.makeText(this,defaultPhoneStatus(),Toast.LENGTH_LONG).show();}}

    private void sectionHeader(String title,Runnable refresh,String refreshLabel){
        LinearLayout row=new LinearLayout(uiContext);row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label=text(title,compact?24:30,TEXT);label.setTypeface(null,Typeface.BOLD);row.addView(label,new LinearLayout.LayoutParams(0,dp(48),1));
        row.addView(iconButton(3,refreshLabel,refresh));content.addView(row,new LinearLayout.LayoutParams(-1,dp(48)));
        if(!rail)content.addView(horizontalTabs());
    }
    private String callType(int type){return type==5?L10n.t("ui_d7a4517cb6"):type==6?L10n.t("ui_3e28138c2e"):type==7?L10n.t("ui_4ce7ccfe90"):L10n.t("ui_df92a229d0");}
    private int callColor(int type){return type==7?0xff62dfa3:type==6?0xff78b8ff:type==5?0xffff8585:TEXT;}
    private int callIcon(int type){return type==7?15:type==6?16:type==5?17:14;}
    private void buildCalls(){
        sectionHeader(L10n.t("ui_54a04f91fc"),()->confirmSync(8),L10n.t("ui_9708daecf0"));
        LinearLayout filters=new LinearLayout(uiContext);filters.setOrientation(LinearLayout.VERTICAL);
        String[] labels={L10n.t("ui_4c7a986ffe"),L10n.t("ui_4ce7ccfe90"),L10n.t("ui_3e28138c2e"),L10n.t("ui_d7a4517cb6")};int[] types={0,7,6,5};
        int perRow=(!rail&&lastWidth<dp(360))?2:4;
        for(int start=0;start<4;start+=perRow){LinearLayout row=new LinearLayout(uiContext);
            for(int i=start;i<Math.min(4,start+perRow);i++){final int type=types[i];TextView chip=action(labels[i],0,()->{callFilter=type;buildLayout();});chip.setGravity(Gravity.CENTER);chip.setPadding(dp(4),0,dp(4),0);chip.setTextSize(13);chip.setSingleLine();chip.setAutoSizeTextTypeUniformWithConfiguration(11,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);tabStyle(chip,callFilter==type);Icon symbol=new Icon(callIcon(type),callColor(type));symbol.setBounds(0,0,dp(23),dp(23));chip.setCompoundDrawables(null,symbol,null,null);chip.setCompoundDrawablePadding(dp(1));
                spaceButtonSymbol(chip);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);if(i<Math.min(4,start+perRow)-1)p.rightMargin=dp(4);row.addView(chip,p);}
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(48));rp.topMargin=dp(4);filters.addView(row,rp);
        }
        content.addView(filters,new LinearLayout.LayoutParams(-1,-2));
        historyCount=text("",12,MUTED);historyCount.setPadding(0,dp(4),0,dp(6));content.addView(historyCount);
        ScrollView scroll=new ScrollView(uiContext);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        historyRows=new LinearLayout(uiContext);historyRows.setOrientation(LinearLayout.VERTICAL);scroll.addView(historyRows);renderHistory();
        if(!demo&&historyPhone.isEmpty()&&!historyLoading)readHistory();
    }
    private void renderHistory(){
        if(historyRows==null)return;historyRows.removeAllViews();int count=0;
        for(Call c:calls)if(callFilter==0||c.type==callFilter){count++;
            LinearLayout card=new LinearLayout(uiContext);card.setOrientation(LinearLayout.HORIZONTAL);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(12),dp(8),dp(12),dp(8));card.setBackground(surface(PANEL,callColor(c.type),12));
            LinearLayout labels=new LinearLayout(uiContext);labels.setOrientation(LinearLayout.VERTICAL);card.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            ImageView symbol=new ImageView(uiContext);symbol.setImageDrawable(new Icon(callIcon(c.type),callColor(c.type)));symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(36),dp(36));ip.leftMargin=dp(12);card.addView(symbol,ip);
            TextView name=text(c.name,18,c.type==5?0xfff0a3a3:TEXT);name.setTypeface(null,Typeface.BOLD);name.setSingleLine();name.setEllipsize(TextUtils.TruncateAt.END);labels.addView(name);
            TextView number=text(c.number.isEmpty()?L10n.t("ui_50586cb100"):c.number,14,TEXT);number.setSingleLine();number.setEllipsize(TextUtils.TruncateAt.END);labels.addView(number);
            TextView detail=text(callType(c.type)+" · "+c.time,12,MUTED);detail.setMaxLines(2);labels.addView(detail);
            card.setContentDescription(callType(c.type)+": "+c.name+", "+c.number+", "+c.time);
            card.setOnClickListener(v->{if(!PhoneCall.cleanNumber(c.number).isEmpty())prepareDial(c.name,c.number);
                else new AlertDialog.Builder(this).setTitle(c.name).setMessage(L10n.t("ui_f0914a3d19")).setPositiveButton(L10n.t("ui_44424b1870"),null).show();});
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(8);historyRows.addView(card,cp);
        }
        historyCount.setText(demo?L10n.count("example_call_count",count):historyLoading?L10n.t("ui_b2ed664785"):historyError!=null?historyError:syncing?L10n.t("ui_075ecb7f9d"):!historyStatus.isEmpty()?historyStatus:L10n.count("call_count",count));
        if(count==0){TextView empty=text(historyLoading?L10n.t("ui_ec300ad4c0"):historyError!=null?historyError:L10n.t("ui_431dcb1b10"),16,MUTED);empty.setPadding(dp(10),dp(12),dp(10),dp(12));historyRows.addView(empty);}
    }
    private void loadDemoCalls(){
        calls.clear();calls.add(new Call(4,"Anna Berger","030 000 00 10",7,"","20261203T110000"));calls.add(new Call(3,"Ben Fischer","030 000 00 11",5,"","20261203T103000"));calls.add(new Call(2,"Clara Wagner","030 000 00 12",6,"","20261202T173000"));calls.add(new Call(1,"Anna Berger","030 000 00 10",7,"","20261201T130000"));
    }
    private void readHistory(){
        if(demo){loadDemoCalls();renderHistory();return;}if(destroyed)return;
        final long request=++historyRequest;final String phone=backend==null?"":backend.state.active;
        historyPhone=phone;historyLoading=true;historyError=null;renderHistory();
        new Thread(()->{
            List<Call> result=new ArrayList<>();String error=null;int unknownDates=0;
            if(phone.isEmpty())error=L10n.t("ui_6650214d69");
            else try(Cursor cursor=getContentResolver().query(Uri.parse("content://com.goodocom.bttek.mycontentprovider/call_log"),new String[]{"_id","name","number","type","time","HistoryDate"},"addr=?",new String[]{phone},null)){
                if(cursor==null)error=L10n.t("ui_715c62a846");
                else while(cursor.moveToNext()){
                    Call c=new Call(cursor.getLong(0),cursor.getString(1),cursor.getString(2),cursor.getInt(3),cursor.getString(5),cursor.getString(4));result.add(c);if(c.stamp==0)unknownDates++;
                }
                Collections.sort(result,(a,b)->{int date=Long.compare(b.stamp,a.stamp);return date!=0?date:Long.compare(b.id,a.id);});
            }catch(RuntimeException e){error=L10n.t("ui_d5295dd20b");}
            final String err=error;final int unknown=unknownDates;
            handler.post(()->{if(destroyed||request!=historyRequest)return;historyLoading=false;historyError=err;calls.clear();calls.addAll(result);renderHistory();
                Log.i("OttocastHistory","READ rows="+result.size()+" unknown_dates="+unknown+" read_ok="+(err==null)+" provider_writes=0");});
        },"ReadCachedCalls").start();
    }
    private void confirmSync(int storage){
        if(demo){Toast.makeText(this,L10n.t("ui_135cebc0b1"),Toast.LENGTH_SHORT).show();return;}
        if(syncing){Toast.makeText(this,L10n.t("ui_c62acaf1c9"),Toast.LENGTH_SHORT).show();return;}
        new AlertDialog.Builder(this).setTitle(L10n.t("ui_8e9898f7bb")).setMessage(L10n.t("ui_3f631b3e3d"))
            .setNegativeButton(L10n.t("ui_07af7cb30f"),null).setPositiveButton(L10n.t("ui_87c65f265a"),(d,w)->{
                if(backend==null)return;syncing=true;historyStatus="";renderHistory();backend.sync(storage,(ok,message)->{
                    Toast.makeText(this,message,Toast.LENGTH_LONG).show();if(!ok){syncing=false;renderHistory();return;}pollSync(0);
                });
            }).show();
    }
    private void pollSync(int attempt){
        handler.postDelayed(()->{if(destroyed||backend==null)return;backend.downloading((active,message)->{
            if(!message.isEmpty()||attempt>=59){syncing=false;historyStatus=L10n.t("ui_72c7495e4e");readHistory();}
            else if(active){pollSync(attempt+1);}else{syncing=false;historyStatus="";readHistory();}
        });},1000);
    }
    private void buildSettings(){
        sectionHeader(L10n.t("ui_3789b70204"),()->{if(backend!=null)backend.refresh();},L10n.t("ui_ad5a2fca9e"));
        ScrollView scroll=new ScrollView(uiContext);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout list=new LinearLayout(uiContext);list.setOrientation(LinearLayout.VERTICAL);scroll.addView(list);
        if(Feedback.available()){
            TextView contact=action(L10n.t("feedback_title"),0,()->Feedback.show(this));
            contact.setMinHeight(dp(48));list.addView(contact,new LinearLayout.LayoutParams(-1,-2));
        }
        if(updates!=null){
            TextView check=action(L10n.format("update_check_version",updates.version()),0,()->updates.manual());
            LinearLayout.LayoutParams updateP=new LinearLayout.LayoutParams(-1,-2);updateP.topMargin=dp(8);updateP.bottomMargin=dp(4);list.addView(check,updateP);
            Switch automatic=new Switch(uiContext);automatic.setText(L10n.t("update_automatic"));automatic.setTextColor(TEXT);automatic.setMinHeight(dp(48));automatic.setChecked(updates.automatic());automatic.setOnCheckedChangeListener((v,on)->updates.automatic(on));list.addView(automatic,new LinearLayout.LayoutParams(-1,-2));
            TextView updateHint=text(L10n.t("update_privacy"),12,MUTED);updateHint.setPadding(dp(4),dp(4),dp(4),dp(10));list.addView(updateHint);
            if(!updates.status().isEmpty()){TextView status=text(updates.status(),13,MINT);status.setPadding(dp(4),0,dp(4),dp(10));list.addView(status);}
        }
        P3Backend.Snapshot state=backend==null?new P3Backend.Snapshot():backend.state;
        Boolean answerState=demo?Boolean.valueOf(demoAutoAnswer):state.autoAnswer;
        String phone=demo?L10n.t("ui_592ca5ab0c"):!state.ready?state.error:state.active.isEmpty()?L10n.t("ui_8d5d1e1583"):state.name.isEmpty()?L10n.t("ui_db32c2b5c8"):state.name;
        TextView selected=text(L10n.t("ui_c3ae195191")+phone,17,TEXT);selected.setPadding(dp(12),dp(10),dp(12),dp(10));selected.setBackground(surface(PANEL,MINT,12));list.addView(selected,new LinearLayout.LayoutParams(-1,-2));
        TextView choose=action(L10n.t("ui_f0152d77d2"),0,this::choosePhone);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(48));cp.topMargin=dp(6);list.addView(choose,cp);
        TextView standard=action(defaultPhoneStatus(),0,this::requestDefaultPhone);standard.setTextSize(14);standard.setMinHeight(dp(48));LinearLayout.LayoutParams defaultP=new LinearLayout.LayoutParams(-1,-2);defaultP.topMargin=dp(8);list.addView(standard,defaultP);
        TextView defaultNote=text(L10n.t("ui_93577ee927"),12,MUTED);defaultNote.setPadding(dp(4),dp(6),dp(4),dp(4));list.addView(defaultNote);
        if(!demo&&!CallOverlayService.available()&&(CallOverlayService.enabled(this)||CallOverlayService.redirectEnabled(this))){
            TextView setup=action(L10n.t("recommended_setup_finish"),0,this::showRecommendedSetup);
            list.addView(setup,new LinearLayout.LayoutParams(-1,-2));
            TextView missing=text(L10n.t("recommended_setup_missing"),12,MUTED);missing.setPadding(dp(4),dp(6),dp(4),dp(10));list.addView(missing);
        }
        Switch ownCalls=new Switch(uiContext);ownCalls.setText(L10n.t("ui_0afc8ec534"));ownCalls.setTextColor(TEXT);ownCalls.setMinHeight(dp(56));ownCalls.setChecked(!demo&&CallOverlayService.enabled(this));ownCalls.setTextSize(15);ownCalls.setSwitchPadding(dp(12));ownCalls.setOnClickListener(v->{boolean requested=ownCalls.isChecked();ownCalls.setChecked(!demo&&CallOverlayService.enabled(this));if(demo)return;if(requested)explainCallOverlay();else{CallOverlayService.enable(this,false);buildLayout();}});list.addView(ownCalls,new LinearLayout.LayoutParams(-1,-2));
        Switch phoneKey=new Switch(uiContext);phoneKey.setText(L10n.t("ui_86c4e3e81d"));phoneKey.setTextColor(TEXT);phoneKey.setTextSize(15);phoneKey.setSwitchPadding(dp(12));phoneKey.setMinHeight(dp(56));phoneKey.setChecked(!demo&&CallOverlayService.redirectEnabled(this));phoneKey.setOnClickListener(v->{boolean requested=phoneKey.isChecked();phoneKey.setChecked(!demo&&CallOverlayService.redirectEnabled(this));if(demo)return;if(requested)explainPhoneKey();else{CallOverlayService.redirect(this,false);buildLayout();}});list.addView(phoneKey,new LinearLayout.LayoutParams(-1,-2));
        addSetting(list,L10n.t("ui_4bd5a1c847"),L10n.t("ui_8163040b9d"),demo?Boolean.TRUE:state.autoConnect,true);
        addSetting(list,L10n.t("ui_8b65ec4f40"),Boolean.TRUE.equals(answerState)&&getSharedPreferences("phone",MODE_PRIVATE).contains("auto_answer_delay_seconds")?L10n.format("auto_answer_hint_delay",autoAnswerDelaySeconds()):L10n.t("auto_answer_hint_choice"),answerState,false);
    }
    private void addSetting(LinearLayout list,String title,String description,Boolean value,boolean connect){
        LinearLayout row=new LinearLayout(uiContext);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(8),dp(8),dp(8));row.setBackground(surface(PANEL,MUTED,12));
        LinearLayout labels=new LinearLayout(uiContext);labels.setOrientation(LinearLayout.VERTICAL);TextView name=text(title,16,TEXT);name.setTypeface(null,Typeface.BOLD);labels.addView(name);
        TextView detail=text(value==null?L10n.t("ui_ec1cffb021"):description,12,MUTED);labels.addView(detail);row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        Switch control=new Switch(uiContext);control.setContentDescription(title);control.setTooltipText(description);control.setChecked(Boolean.TRUE.equals(value));control.setEnabled(value!=null&&!settingBusy);control.setPadding(dp(8),0,dp(4),0);control.setMinHeight(dp(48));row.addView(control);
        control.setOnCheckedChangeListener((button,enabled)->{control.setOnCheckedChangeListener(null);control.setChecked(Boolean.TRUE.equals(value));
            if(enabled==Boolean.TRUE.equals(value)||settingBusy)return;
            if(!connect){if(enabled)chooseAutoAnswerDelay();else changeAutoAnswer(false,autoAnswerDelaySeconds());return;}
            if(demo){Toast.makeText(this,L10n.t("ui_6b692e3ac3"),Toast.LENGTH_SHORT).show();buildLayout();return;}
            if(backend==null)return;settingBusy=true;buildLayout();backend.autoConnect(enabled,(ok,msg)->{settingBusy=false;buildLayout();Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});
        });
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);list.addView(row,p);
    }
    private int autoAnswerDelaySeconds(){int delay=demo?demoAutoAnswerDelay:getSharedPreferences("phone",MODE_PRIVATE).getInt("auto_answer_delay_seconds",5);return delay==3?3:5;}
    private void chooseAutoAnswerDelay(){
        final int[] seconds={autoAnswerDelaySeconds()};
        String[] choices={L10n.format("delay_seconds",3),L10n.format("delay_seconds",5)};
        new AlertDialog.Builder(this).setTitle(L10n.t("ui_8b65ec4f40"))
            .setSingleChoiceItems(choices,seconds[0]==3?0:1,(d,which)->seconds[0]=which==0?3:5)
            .setNegativeButton(L10n.t("ui_07af7cb30f"),(d,w)->buildLayout()).setOnCancelListener(d->buildLayout())
            .setPositiveButton(L10n.t("ui_c3fafa0bd0"),(d,w)->changeAutoAnswer(true,seconds[0])).show();
    }
    private void changeAutoAnswer(boolean enabled,int seconds){
        if(demo){demoAutoAnswer=enabled;demoAutoAnswerDelay=seconds;buildLayout();Toast.makeText(this,L10n.t("ui_6b692e3ac3"),Toast.LENGTH_SHORT).show();return;}
        if(settingBusy||backend==null)return;settingBusy=true;buildLayout();
        backend.autoAnswer(enabled,seconds,(ok,msg)->{if(ok&&enabled)getSharedPreferences("phone",MODE_PRIVATE).edit().putInt("auto_answer_delay_seconds",seconds).apply();settingBusy=false;buildLayout();Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});
    }
    private void initializeRecommendedOptions(){
        android.content.SharedPreferences prefs=getSharedPreferences("call_overlay",MODE_PRIVATE);
        if(prefs.getBoolean("recommended_defaults_v1",false))return;
        Boolean overlay=prefs.contains("enabled")?prefs.getBoolean("enabled",false):null;
        Boolean phoneKey=prefs.contains("redirect_phone_key")?prefs.getBoolean("redirect_phone_key",false):null;
        android.content.SharedPreferences.Editor edit=prefs.edit();
        if(overlay==null)edit.putBoolean("enabled",SetupDefaults.recommended(overlay));
        if(phoneKey==null)edit.putBoolean("redirect_phone_key",SetupDefaults.recommended(phoneKey));
        edit.putBoolean("recommended_setup_offer",SetupDefaults.needsIntroduction(overlay,phoneKey));
        edit.putBoolean("recommended_defaults_v1",true).apply();
    }
    private void maybeOfferRecommendedSetup(){
        if(demo||destroyed||!resumed||recommendedSetup!=null)return;
        android.content.SharedPreferences prefs=getSharedPreferences("call_overlay",MODE_PRIVATE);
        if(!prefs.getBoolean("recommended_setup_offer",false))return;
        if(CallOverlayService.available()){prefs.edit().putBoolean("recommended_setup_offer",false).apply();return;}
        if(!phoneCalls().isEmpty()||backend!=null&&android.os.SystemClock.elapsedRealtime()<backend.pendingDialUntil)return;
        showRecommendedSetup();
    }
    private void showRecommendedSetup(){
        if(destroyed||!resumed||recommendedSetup!=null||!phoneCalls().isEmpty())return;
        getSharedPreferences("call_overlay",MODE_PRIVATE).edit().putBoolean("recommended_setup_offer",false).apply();
        recommendedSetup=new AlertDialog.Builder(this).setTitle(L10n.t("recommended_setup_title"))
            .setMessage(L10n.t("overlay_explanation")+"\n\n"+L10n.t("phone_key_hint")+"\n\n"+L10n.format("accessibility_setup_hint",L10n.t("ui_dd7ef93831")))
            .setNegativeButton(L10n.t("recommended_setup_later"),null)
            .setPositiveButton(L10n.t("ui_11014b3eea"),(d,w)->openCallAccessibility()).create();
        recommendedSetup.setOnDismissListener(d->recommendedSetup=null);recommendedSetup.show();
    }
    private void openCallAccessibility(){
        try{startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));}
        catch(RuntimeException e){Toast.makeText(this,L10n.t("ui_638f22cb90"),Toast.LENGTH_LONG).show();}
    }
    private void explainPhoneKey(){
        new AlertDialog.Builder(this).setTitle(L10n.t("ui_86c4e3e81d"))
            .setMessage(L10n.t("phone_key_hint"))
            .setNegativeButton(L10n.t("ui_07af7cb30f"),(d,w)->buildLayout())
            .setOnCancelListener(d->buildLayout())
            .setPositiveButton(L10n.t("ui_c3fafa0bd0"),(d,w)->{
                if(!CallOverlayService.available()){requestCallAccessibility();return;}
                CallOverlayService.redirect(this,true);buildLayout();
            }).show();
    }
    private void explainCallOverlay(){
        new AlertDialog.Builder(this).setTitle(L10n.t("overlay_explanation_title"))
            .setMessage(L10n.t("overlay_explanation"))
            .setNegativeButton(L10n.t("ui_07af7cb30f"),(d,w)->buildLayout())
            .setOnCancelListener(d->buildLayout())
            .setPositiveButton(L10n.t("ui_c3fafa0bd0"),(d,w)->{
                if(!CallOverlayService.available()){requestCallAccessibility();return;}
                CallOverlayService.enable(this,true);buildLayout();
            }).show();
    }
    private void requestCallAccessibility(){
        new AlertDialog.Builder(this).setTitle(L10n.t("accessibility_setup_title"))
            .setMessage(L10n.format("accessibility_setup_hint",L10n.t("ui_dd7ef93831")))
            .setNegativeButton(L10n.t("ui_07af7cb30f"),null)
            .setPositiveButton(L10n.t("ui_11014b3eea"),(d,w)->openCallAccessibility()).show();
    }
    private void choosePhone(){
        if(demo){new AlertDialog.Builder(this).setTitle(L10n.t("ui_f0152d77d2")).setMessage(L10n.t("ui_2b1a55d2f1")).setPositiveButton(L10n.t("ui_44424b1870"),null).show();return;}
        P3Backend.Snapshot s=backend==null?new P3Backend.Snapshot():backend.state;
        if(s.connected.isEmpty()){new AlertDialog.Builder(this).setTitle(L10n.t("ui_26915946ab")).setMessage(L10n.t("ui_590b6f1f88")).setPositiveButton(L10n.t("ui_5e8d360bae"),null).show();return;}
        final List<String> addresses=new ArrayList<>(s.connected);String[] names=new String[addresses.size()];int active=-1;
        for(int i=0;i<names.length;i++){names[i]=Objects.toString(s.names.get(addresses.get(i)),L10n.t("ui_e89980fffa")+(i+1));if(addresses.get(i).equals(s.active))active=i;}
        new AlertDialog.Builder(this).setTitle(L10n.t("ui_41d8f2d961")).setSingleChoiceItems(names,active,(dialog,which)->{
            String address=addresses.get(which);if(address.equals(s.active)){dialog.dismiss();return;}
            dialog.dismiss();new AlertDialog.Builder(this).setTitle(L10n.t("ui_7bee12f1f9")).setMessage(L10n.format("phone_switch_confirm",names[which])).setNegativeButton(L10n.t("ui_07af7cb30f"),null).setPositiveButton(L10n.t("ui_2ac692f438"),(d,w)->{settingBusy=true;buildLayout();backend.selectPhone(address,(ok,msg)->{settingBusy=false;buildLayout();readHistory();Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});}).show();
        }).setNegativeButton(L10n.t("ui_44424b1870"),null).show();
    }

    private void configureZeroHold(View key){

        final boolean[] active={false},done={false};final float[] start={0,0};

        final int slop=ViewConfiguration.get(this).getScaledTouchSlop();

        final Runnable hold=()->{

            if(active[0] && key.isAttachedToWindow() && key.hasWindowFocus() && !destroyed){

                done[0]=true;key.performLongClick();key.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);

            }

        };

        key.setOnTouchListener((v,e)->{

            switch(e.getActionMasked()){

                case MotionEvent.ACTION_DOWN:

                    active[0]=true;done[0]=false;start[0]=e.getRawX();start[1]=e.getRawY();v.setPressed(true);

                    v.getParent().requestDisallowInterceptTouchEvent(true);handler.postDelayed(hold,600);return true;

                case MotionEvent.ACTION_MOVE:

                    if(Math.hypot(e.getRawX()-start[0],e.getRawY()-start[1])<=slop)return true;

                    active[0]=false;handler.removeCallbacks(hold);v.setPressed(false);v.getParent().requestDisallowInterceptTouchEvent(false);return true;

                case MotionEvent.ACTION_UP:

                    boolean tap=active[0]&&!done[0];active[0]=false;handler.removeCallbacks(hold);v.setPressed(false);

                    v.getParent().requestDisallowInterceptTouchEvent(false);if(tap)v.performClick();return true;

                case MotionEvent.ACTION_CANCEL:case MotionEvent.ACTION_POINTER_DOWN:

                    active[0]=false;handler.removeCallbacks(hold);v.setPressed(false);v.getParent().requestDisallowInterceptTouchEvent(false);return true;

                default:return true;

            }

        });

    }



    private void updateNumber(){

        updateDialAvailability();
        if(numberDisplay==null)return;
        if(dialContactLabel!=null){dialContactLabel.setText(dialContactName);dialContactLabel.setVisibility(dialContactName.isEmpty()?View.GONE:View.VISIBLE);}

        numberDisplay.setText(dialNumber.isEmpty()?L10n.t("ui_b48461ea6f"):dialNumber);

        numberDisplay.setTextColor(dialNumber.isEmpty()?MUTED:TEXT);

        numberDisplay.setContentDescription(dialNumber.isEmpty()?L10n.t("ui_b492a1b0cc"):L10n.t("ui_4a789d53d5")+dialNumber);

    }

    private void filter(){

        shown.clear();String needle=normalize(query);

        for(Contact c:contacts)if((!onlyFavorites || favorites.contains(c.key)) && c.search.contains(needle))shown.add(c);

        if(adapter==null)return;

        heading.setText(onlyFavorites?L10n.t("ui_ac6bb8a6ab"):L10n.t("ui_4a7fd0ffba"));

        subtitle.setText(loading?L10n.t("ui_a616ad21f3"):failure!=null?L10n.t("ui_8f3fb6b016"):query.isEmpty()?

            (onlyFavorites?L10n.count("selected_contacts",shown.size()):L10n.count("saved_contacts",contacts.size())):L10n.count("matches",shown.size()));

        tabStyle(allTab,!onlyFavorites);tabStyle(favTab,onlyFavorites);

        String message=failure!=null?failure:loading?L10n.t("ui_e5a6c5ee11"):onlyFavorites && favorites.isEmpty()?

            L10n.t("ui_a2bfb344a7"):

            contacts.isEmpty()?L10n.t("ui_164d70feae"):L10n.t("ui_c3d731a0dc");

        empty.setText(message);empty.setVisibility(shown.isEmpty()?View.VISIBLE:View.GONE);

        grid.setVisibility(shown.isEmpty()?View.INVISIBLE:View.VISIBLE);adapter.notifyDataSetChanged();

    }

    private void tabStyle(TextView tab,boolean selected){

        if(tab==null)return;tab.setTextColor(selected?MINT:MUTED);tab.setTypeface(null,selected?Typeface.BOLD:Typeface.NORMAL);

        if(tab.getTag() instanceof Integer){Icon icon=new Icon((Integer)tab.getTag(),selected?MINT:MUTED);icon.setBounds(0,0,dp(22),dp(22));tab.setCompoundDrawables(null,icon,null,null);}
        tab.setBackground(surface(selected?0xff203a3a:0xff162231,selected?MINT:MUTED,12));tab.setSelected(selected);

    }

    private void toggleFavorite(Contact c){

        if(!favorites.add(c.key))favorites.remove(c.key);

        if(!demo)getSharedPreferences("design",MODE_PRIVATE).edit().putStringSet("favorites",new HashSet<>(favorites)).apply();

        filter();

    }

    private void showInfo(){

        AlertDialog.Builder info=new AlertDialog.Builder(this).setTitle(L10n.t("app_version_title"))

            .setMessage(L10n.t("ui_0ecf645352"))

            .setPositiveButton(L10n.t("ui_5e8d360bae"),null);

        info.show();

    }

    private void readContacts(){

        if(loading || destroyed)return;loading=true;failure=null;filter();

        final String selectedPhone=backend==null?"":backend.state.active;contactsPhone=selectedPhone;
        CancellationSignal signal=new CancellationSignal();cancellation=signal;

        new Thread(()->{

            Map<String,Contact> unique=new LinkedHashMap<>();

            Map<String,String> aliases=new HashMap<>();int rows=0;String error=null;

            try(Cursor c=getContentResolver().query(Uri.parse("content://com.goodocom.bttek.mycontentprovider/contacts"),new String[]{"name","number"},"addr=?",new String[]{selectedPhone},"name COLLATE NOCASE ASC",signal)){

                if(selectedPhone.isEmpty())error=L10n.t("ui_6650214d69");
                else if(c==null)error=L10n.t("ui_20222596b7");

                else{int ni=c.getColumnIndexOrThrow("name"),pi=c.getColumnIndexOrThrow("number");

                    while(c.moveToNext()){

                        signal.throwIfCanceled();rows++;

                        Contact contact=new Contact(c.getString(ni),c.getString(pi));

                        if(!unique.containsKey(contact.key))unique.put(contact.key,contact);

                        aliases.put(contact.legacyKey,contact.key);

                    }}

            }catch(SecurityException e){error=L10n.t("ui_c64807c564");}

            catch(OperationCanceledException e){return;}

            catch(RuntimeException e){error=L10n.t("ui_09b241c0b1");}

            final String err=error;

            final int rawCount=rows;

            handler.post(()->{if(destroyed || signal.isCanceled())return;loading=false;cancellation=null;failure=err;
                if(backend!=null&&!Objects.equals(selectedPhone,backend.state.active)){readContacts();return;}

                if(err==null){

                    contacts.clear();contacts.addAll(unique.values());

                    Set<String> migrated=new HashSet<>(favorites);

                    for(Map.Entry<String,String> alias:aliases.entrySet())if(favorites.contains(alias.getKey())){

                        migrated.remove(alias.getKey());migrated.add(alias.getValue());

                    }

                    if(!migrated.equals(favorites)){

                        favorites=migrated;

                        getSharedPreferences("design",MODE_PRIVATE).edit().putStringSet("favorites",new HashSet<>(favorites)).apply();

                    }

                }filter();

                Log.i("OttocastDesign","CONTACTS raw="+rawCount+" displayed="+(err==null?unique.size():0)+" duplicates_hidden="+(err==null?rawCount-unique.size():0)+" read_ok="+(err==null)+" phone_commands=0 provider_writes=0");});

        },"ReadCachedContacts").start();

    }

    private void loadDemo(){

        verifyContactHandling();

        contacts.clear();

        String[] names={"Anna Berger","Ben Fischer","Clara Wagner","David Sommer","Emilia Braun","Felix Weber","Hannah Wolf","Jonas Hoffmann"};

        for(int i=0;i<names.length;i++)contacts.add(new Contact(names[i],"030 000 00 "+(10+i)));

        favorites=new HashSet<>();favorites.add(contacts.get(0).key);favorites.add(contacts.get(2).key);

    }

    private String initials(String name){

        String[] words=name.trim().split("\\s+");String a=words[0].isEmpty()?"?":new String(Character.toChars(words[0].codePointAt(0)));

        if(words.length>1)a+=new String(Character.toChars(words[words.length-1].codePointAt(0)));return a.toUpperCase(Locale.ROOT);

    }

    private final class ContactAdapter extends BaseAdapter {

        public int getCount(){return shown.size();}public Object getItem(int i){return shown.get(i);}public long getItemId(int i){return i;}

        public View getView(int i,View recycled,ViewGroup parent){

            Contact c=shown.get(i);int k=Math.floorMod(c.name.hashCode(),ACCENTS.length),accent=ACCENTS[k];

            LinearLayout card=new LinearLayout(uiContext);card.setOrientation(LinearLayout.VERTICAL);

            card.setPadding(dp(12),dp(5),dp(8),dp(8));card.setBackground(surface(CARDS[k],accent,16));

            float scale=uiContext.getResources().getConfiguration().fontScale;

            card.setLayoutParams(new android.widget.AbsListView.LayoutParams(-1,dp((shortMode?72:compact?106:148)*Math.max(1f,scale))));

            LinearLayout top=new LinearLayout(uiContext);top.setGravity(Gravity.CENTER_VERTICAL);

            TextView avatar=text(initials(c.name),compact?14:20,accent);avatar.setTypeface(null,Typeface.BOLD);avatar.setGravity(Gravity.CENTER);

            avatar.setBackground(shape(Color.argb(28,Color.red(accent),Color.green(accent),Color.blue(accent)),12));

            top.addView(avatar,new LinearLayout.LayoutParams(dp(compact?32:44),dp(compact?32:44)));

            top.addView(new View(uiContext),new LinearLayout.LayoutParams(0,1,1));

            ImageView star=new HoldStar(c,accent);

            star.setPadding(dp(11),dp(11),dp(11),dp(11));star.setContentDescription((favorites.contains(c.key)?L10n.t("ui_6a7da1388c"):L10n.t("ui_9809aa214d"))+c.name+L10n.t("ui_51e57a5a12"));

            star.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x3394e4ce),null,shape(Color.WHITE,24)));

            top.addView(star,new LinearLayout.LayoutParams(dp(48),dp(48)));card.addView(top);if(shortMode)top.setVisibility(View.GONE);

            TextView name=text(c.name,compact?18:22,TEXT);name.setTypeface(null,Typeface.BOLD);name.setMaxLines(compact?1:2);name.setEllipsize(TextUtils.TruncateAt.END);

            card.addView(name,new LinearLayout.LayoutParams(-1,0,1));

            TextView number=text(c.number.isEmpty()?L10n.t("ui_172132b034"):c.number,compact?13:16,0xffbbc7d7);

            number.setSingleLine();number.setEllipsize(TextUtils.TruncateAt.END);card.addView(number);

            card.setOnClickListener(v->{
                if(c.numbers.isEmpty()){Toast.makeText(MainActivity.this,L10n.t("ui_172132b034"),Toast.LENGTH_SHORT).show();return;}
                if(c.numbers.size()==1){prepareDial(c.name,c.numbers.get(0));return;}
                new AlertDialog.Builder(MainActivity.this).setTitle(c.name+L10n.t("ui_1175fd5b3f")).setItems(c.numbers.toArray(new String[0]),(dialog,which)->prepareDial(c.name,c.numbers.get(which))).setNegativeButton(L10n.t("ui_07af7cb30f"),null).show();
            });
            return card;

        }

    }

    private final class HoldStar extends ImageView {

        private final Contact contact;

        private final Icon icon;

        private boolean holding,completed;

        private long started;

        private float startX,startY;

        private final int slop=ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();

        private final Runnable tick=new Runnable(){public void run(){

            if(!holding || destroyed || !isAttachedToWindow() || !hasWindowFocus()){if(demo && holding)Log.i("OttocastHold","tick_cancel attached="+isAttachedToWindow()+" focus="+hasWindowFocus());cancelHold();return;}

            long elapsed=SystemClock.uptimeMillis()-started;

            if(activeHold==HoldStar.this){
                if(holdFeedbackBar!=null){holdFeedbackBar.setVisibility(View.VISIBLE);holdFeedbackBar.setProgress((int)Math.min(1000,elapsed*1000/FAVORITE_HOLD_MS));}
                int seconds=Math.max(1,(int)Math.ceil((FAVORITE_HOLD_MS-elapsed)/1000d));
                if(seconds!=holdSeconds&&holdFeedbackLabel!=null){holdSeconds=seconds;holdFeedbackLabel.setText(L10n.format(favorites.contains(contact.key)?"hold_remove":"hold_add",seconds,contact.name));}
            }

            if(elapsed>=FAVORITE_HOLD_MS){

                if(demo)Log.i("OttocastHold","completed elapsed_ms="+elapsed);

                holding=false;completed=true;setPressed(false);activeHold=null;
                if(holdFeedbackBar!=null)holdFeedbackBar.setProgress(1000);
                if(holdFeedbackLabel!=null)holdFeedbackLabel.setText(L10n.format(favorites.contains(contact.key)?"favorite_removed":"favorite_added",contact.name));
                handler.postDelayed(resetHoldFeedback,1500);

                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);

                toggleFavorite(contact);

            }else handler.postDelayed(this,16);

        }};

        HoldStar(Contact c,int accent){

            super(uiContext);contact=c;

            icon=new Icon(favorites.contains(c.key)?8:2,favorites.contains(c.key)?MINT:accent);

            setImageDrawable(icon);setClickable(true);setFocusable(true);

            setOnClickListener(v->Toast.makeText(MainActivity.this,L10n.t("ui_cb60c99910"),Toast.LENGTH_SHORT).show());

        }

        private void beginHold(){

            if(holding)return;if(activeHold!=null)activeHold.cancelHold();handler.removeCallbacks(resetHoldFeedback);activeHold=this;holdSeconds=-1;completed=false;holding=true;started=SystemClock.uptimeMillis();setPressed(true);

            getParent().requestDisallowInterceptTouchEvent(true);

            handler.post(tick);if(demo)Log.i("OttocastHold","started");

        }

        private void cancelHold(){

            if(demo && holding)Log.i("OttocastHold","cancelled elapsed_ms="+(SystemClock.uptimeMillis()-started));

            holding=false;handler.removeCallbacks(tick);setPressed(false);
            if(activeHold==this){activeHold=null;resetHoldFeedback.run();}

            if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);

        }

        @Override public boolean onTouchEvent(android.view.MotionEvent e){

            switch(e.getActionMasked()){

                case MotionEvent.ACTION_DOWN:startX=e.getRawX();startY=e.getRawY();beginHold();return true;

                case MotionEvent.ACTION_MOVE:

                    if(Math.hypot(e.getRawX()-startX,e.getRawY()-startY)>slop

                        || e.getX()<0 || e.getY()<0 || e.getX()>getWidth() || e.getY()>getHeight()){

                        if(demo)Log.i("OttocastHold","move_cancel dx="+(e.getRawX()-startX)+" dy="+(e.getRawY()-startY)+" x="+e.getX()+" y="+e.getY()+" w="+getWidth()+" h="+getHeight());cancelHold();}

                    return true;

                case MotionEvent.ACTION_POINTER_DOWN:case MotionEvent.ACTION_CANCEL:if(demo)Log.i("OttocastHold","event_cancel action="+e.getActionMasked());cancelHold();return true;

                case MotionEvent.ACTION_UP:

                    boolean tapped=holding && !completed;cancelHold();if(tapped)performClick();return true;

                default:return true;

            }

        }

        @Override public boolean onKeyDown(int code,KeyEvent e){

            if(code==KeyEvent.KEYCODE_ENTER || code==KeyEvent.KEYCODE_DPAD_CENTER || code==KeyEvent.KEYCODE_SPACE){if(e.getRepeatCount()==0)beginHold();return true;}

            return super.onKeyDown(code,e);

        }

        @Override public boolean onKeyUp(int code,KeyEvent e){

            if(code==KeyEvent.KEYCODE_ENTER || code==KeyEvent.KEYCODE_DPAD_CENTER || code==KeyEvent.KEYCODE_SPACE){cancelHold();return true;}

            return super.onKeyUp(code,e);

        }

        @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(!focus){if(demo && holding)Log.i("OttocastHold","focus_cancel");cancelHold();}}

        @Override protected void onDetachedFromWindow(){if(demo && holding)Log.i("OttocastHold","detached");cancelHold();super.onDetachedFromWindow();}

    }

    private final class Icon extends android.graphics.drawable.Drawable {


        final int kind,color;final Paint p=new Paint(3);

        Icon(int kind,int color){this.kind=kind;this.color=color;}

        public void draw(Canvas canvas){

            canvas.save();Rect r=getBounds();canvas.translate(r.left,r.top);canvas.scale(r.width()/24f,r.height()/24f);

            p.setColor(color);p.setStrokeWidth(1.7f);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);

            if(kind==2||kind==8){Path path=new Path();for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;float radius=i%2==0?9:4.2f;float x=12+(float)Math.cos(a)*radius,y=12+(float)Math.sin(a)*radius;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}path.close();if(kind==8)p.setStyle(Paint.Style.FILL);canvas.drawPath(path,p);}

            else if(kind==5){canvas.drawCircle(10,10,6,p);canvas.drawLine(14.5f,14.5f,20,20,p);}

            else if(kind==6){canvas.drawLine(7,7,17,17,p);canvas.drawLine(17,7,7,17,p);}

            else if(kind==3){canvas.drawArc(4,4,20,20,45,280,false,p);canvas.drawLine(19,3,19,8,p);canvas.drawLine(14,8,19,8,p);}

            else if(kind==4){canvas.drawCircle(12,12,9,p);canvas.drawLine(12,11,12,17,p);canvas.drawPoint(12,7,p);}

            else if(kind==1){canvas.drawCircle(12,8,3.5f,p);canvas.drawArc(5,13,19,25,180,180,false,p);}

            else if(kind==7){Path path=new Path();path.moveTo(6,3);path.lineTo(3,5);path.cubicTo(2,13,11,22,19,21);path.lineTo(21,18);path.lineTo(16,14);path.lineTo(13,17);path.cubicTo(10,16,8,14,7,11);path.lineTo(10,8);path.close();canvas.drawPath(path,p);}

            else if(kind==9){Path path=new Path();path.moveTo(9,5);path.lineTo(22,5);path.lineTo(22,19);path.lineTo(9,19);path.lineTo(2,12);path.close();canvas.drawPath(path,p);canvas.drawLine(12,9,18,15,p);canvas.drawLine(18,9,12,15,p);}

            else if(kind==10){
                canvas.drawCircle(12,12,3,p);Path person=new Path();person.moveTo(5,22);person.cubicTo(5,16,19,16,19,22);canvas.drawPath(person,p);
                Path star=new Path();for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;float radius=i%2==0?3.5f:1.55f;float x=12+(float)Math.cos(a)*radius,y=4+(float)Math.sin(a)*radius;if(i==0)star.moveTo(x,y);else star.lineTo(x,y);}star.close();p.setStrokeWidth(1.3f);canvas.drawPath(star,p);
            }
            else if(kind==11){p.setStyle(Paint.Style.FILL);for(int row=0;row<4;row++)for(int col=0;col<3;col++)canvas.drawCircle(6+col*6,3+row*6,1.5f,p);}
            else if(kind==12){Path gear=new Path();for(int i=0;i<32;i++){double a=-Math.PI/2+i*Math.PI/16;float radius=(i%4==1||i%4==2)?10:8;float x=12+(float)Math.cos(a)*radius,y=12+(float)Math.sin(a)*radius;if(i==0)gear.moveTo(x,y);else gear.lineTo(x,y);}gear.close();canvas.drawPath(gear,p);canvas.drawCircle(12,12,3.5f,p);}
            else if(kind>=14&&kind<=17){
                // Handset below the direction arrow, with enough separation at small sizes.
                Path handset=new Path();handset.moveTo(3,18);handset.cubicTo(7,12,17,12,21,18);handset.lineTo(19,22);handset.lineTo(15,20);handset.lineTo(15,18);handset.cubicTo(13,17,11,17,9,18);handset.lineTo(9,20);handset.lineTo(5,22);handset.close();canvas.drawPath(handset,p);
                if(kind==15){canvas.drawLine(10,11,19,2,p);canvas.drawLine(13,2,19,2,p);canvas.drawLine(19,2,19,8,p);}
                else if(kind==16){canvas.drawLine(19,2,10,11,p);canvas.drawLine(10,5,10,11,p);canvas.drawLine(10,11,16,11,p);}
                else if(kind==17){Path arrow=new Path();arrow.moveTo(20,3);arrow.lineTo(12,11);arrow.lineTo(4,3);canvas.drawPath(arrow,p);canvas.drawLine(4,3,4,8,p);canvas.drawLine(4,3,9,3,p);}
            }

            canvas.restore();

        }

        public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return PixelFormat.TRANSLUCENT;}

    }

    @Override public void onSaveInstanceState(Bundle state){state.putBoolean("fromCarPhoneKey",fromCarPhoneKey);state.putString("dialName",dialContactName);state.putBoolean("callMode",callMode);state.putBoolean("calls",callsMode);state.putBoolean("settings",settingsMode);state.putInt("callFilter",callFilter);state.putString("query",query);state.putBoolean("favorites",onlyFavorites);state.putBoolean("dial",dialMode);state.putString("number",dialNumber);super.onSaveInstanceState(state);}

    @Override public void onDestroy(){destroyed=true;if(recommendedSetup!=null){recommendedSetup.dismiss();recommendedSetup=null;}if(updates!=null)updates.close();PhoneService.observers.remove(phoneObserver);if(cancellation!=null)cancellation.cancel();handler.removeCallbacksAndMessages(null);super.onDestroy();}

}





