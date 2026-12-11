package app.alfatiha.tafsir;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.animation.ValueAnimator;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    // Palette based on the final 19.05 UI: warm paper, sage, muted blue, low-contrast borders.
    private static final int C_BG = Color.rgb(243,238,228);
    private static final int C_BG_2 = Color.rgb(235,227,216);
    private static final int C_PANEL = Color.rgb(251,247,240);
    private static final int C_INK = Color.rgb(29,36,33);
    private static final int C_MUTED = Color.rgb(110,106,99);
    private static final int C_LINE = Color.rgb(230,221,208);
    private static final int C_SAGE = Color.rgb(53,109,87);
    private static final int C_SAGE_2 = Color.rgb(38,79,64);
    private static final int C_SAGE_SOFT = Color.rgb(228,238,233);
    private static final int C_BLUE = Color.rgb(103,135,162);
    private static final int C_BLUE_SOFT = Color.rgb(234,241,246);
    private static final int C_SAND_SOFT = Color.rgb(247,241,224);
    private static final int C_LAV_SOFT = Color.rgb(241,237,246);
    private static final int C_GOOD = Color.rgb(47,117,87);
    private static final int C_GOOD_BG = Color.rgb(228,242,235);
    private static final int C_BAD = Color.rgb(157,78,72);
    private static final int C_BAD_BG = Color.rgb(247,232,230);

    private LinearLayout page, bottom, topHost;
    private MorphNavBackground morphNavBackground;
    private ValueAnimator morphNavAnimator;
    // One pending scroll animation for any expanded native disclosure panel.
    private ValueAnimator inlineCollapseScrollAnimator;
    private int morphNavIndex=0;
    private ScrollView scroll;
    private SharedPreferences prefs;
    private final ArrayDeque<Screen> history = new ArrayDeque<>();
    private Screen current = new Screen("home", "");
    private float fontScale = 1f;
    private boolean dark = false;
    private String themeMode = "system";
    private String fontMode = "modern";
    private String motionMode = "full";
    private float readingLineSpacing = 1.09f;
    private boolean readingFocus = false;
    private final HashMap<String, JSONArray> cache = new HashMap<>();
    // Restore the amount of paged questions after opening one and pressing Back.
    private final HashMap<String,Integer> taskNavigatorVisibleCounts = new HashMap<>();
    private String currentSection = "home";
    private int homeTileHeightDp=150;
    private int homeTileIconDp=60;
    private float homeTileTitleSp=14.2f;
    private float homeTileSubSp=10.5f;
    private static final String[] HERO_PHRASES = new String[]{
            "Не смотри лишь на причину — смотри, к Кому обращено сердце.",
            "Когда сердце знает своего Господа, причины занимают своё место.",
            "Причины видит глаз, а сердце должно видеть Того, Кто ими распоряжается.",
            "Сердце не бывает пустым: если оно не занято Аллахом, его займёт созданное.",
            "Рабство сердца начинается там, где оно ждёт от творения того, что принадлежит лишь Аллаху.",
            "Исправность сердца — в том, чтобы причины оставались в руках, а не занимали сердце.",
            "Кто знает Господа, тот пользуется причинами, но не вручает им своё сердце.",
            "Чем сильнее сердце знает Аллаха, тем меньше оно боится того, что находится в руках людей.",
            "Между языком и сердцем может лежать целый путь.",
            "Сердце узнаётся не в покое, а в том, к кому оно обращается при нужде.",
            "То, к чему сердце возвращается в тревоге, и есть его настоящая опора.",
            "Иногда причина остаётся в руке, а иногда незаметно входит в сердце.",
            "Не всякий, кто произносит слова упования, освободил сердце от причин.",
            "Испытание сердца — не в наличии причин, а в зависимости от них.",
            "Сердце может поклоняться тому, чего язык никогда не назовёт господином.",
            "Сердце идёт за тем, кому оно доверило исход.",
            "Вера сердца проверяется не словами, а тем, кому оно поручает исход.",
            "Когда сердце исправляет своё направление, причины возвращаются на своё место.",
            "Чем слабее знание о Господе, тем сильнее сердце цепляется за созданное.",
            "Когда сердце понимает то, что произносит язык, поклонение становится живым.",
            "Осознанность начинается там, где сердце перестаёт проходить мимо смысла.",
            "Слова ведут к смыслу, смысл — к размышлению, а размышление — к Аллаху.",
            "Читай не только языком: дай сердцу услышать то, что произносишь.",
            "Пока язык читает, сердце должно искать Того, к Кому обращены эти слова.",
            "Осознанность — это когда язык произносит, разум понимает, а сердце обращается к Аллаху.",
            "Размышляй до тех пор, пока слова не перестанут быть только словами.",
            "Когда смысл входит в сердце, поклонение перестаёт быть привычкой."
    };
    private String sessionHeroPhrase=HERO_PHRASES[0];
    private boolean heroPhraseAnimationPlayed=false;
    private boolean homeCardNavigationPending=false;
    private KnowledgeAnalytics.Catalog knowledgeCatalog;
    private final ArrayList<KnowledgeAnalytics.QuestionRef> activeFlow=new ArrayList<>();
    private final LinkedHashMap<String,Boolean> activeFlowResults=new LinkedHashMap<>();
    private String activeFlowKind="";
    private int activeFlowIndex=-1;

    static class Screen {
        String type, arg;
        int scrollY;
        Screen(String t, String a) { type=t; arg=a==null?"":a; scrollY=0; }
    }

    static class ChoiceView {
        LinearLayout root;
        TextView marker;
        TextView label;
        int index;
        boolean selected;
    }

    static class SavedMaterialInfo {
        String id,title,section,snippet;
        SavedMaterialInfo(String id,String title,String section,String snippet){this.id=id;this.title=title;this.section=section;this.snippet=snippet;}
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences("alfatiha_native",MODE_PRIVATE);
        sessionHeroPhrase=pickHeroPhraseForLaunch();
        fontScale=prefs.getFloat("fontScale",1f);
        themeMode=readThemeMode();
        dark=resolveThemeDark();
        synchronizeLegacyThemePreference();
        fontMode=prefs.getString("fontMode","modern");
        motionMode=prefs.getString("motion_mode","full");
        readingLineSpacing=prefs.getFloat("reader_line_spacing",1.09f);
        migrateScenarioProgress();
        analytics().ensureLegacyErrorsScheduled();

        if(Build.VERSION.SDK_INT>=33){
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    this::goBack
            );
        }

        buildShell();
        renderHome(false);
        handleHeartNavIntent(getIntent());

        // Start non-essential warmups only after the home screen has been posted.
        // This keeps cold-start work away from the first visible frame.
        getWindow().getDecorView().post(() -> {
            app.xalidmuslim.azkar.AzkarWarmup.preload(getApplicationContext());
            com.xalid.meditsinaproroka.nativeapp.MedicineRuntimeWarmup.preload(getApplicationContext());
        });
    }

    @Override protected void onPause(){
        rememberReaderPosition();
        super.onPause();
    }

    private boolean isReadingRoute(String type){
        return Arrays.asList("mindLesson","mindSlow","mindStages","mindReadingTraining",
                "mindMistakes","mindLife","prayerSecretLesson","prayerGlossaryEntry",
                "prayerError","minorShirkCourse","minorShirkDaily","hadithQudsiDetail",
                "intro").contains(type);
    }

    private void rememberReaderPosition(){
        if(current==null||!isReadingRoute(current.type)||scroll==null)return;
        prefs.edit().putString("last_reader_route",current.type)
                .putString("last_reader_arg",current.arg)
                .putInt("last_reader_scroll",scroll.getScrollY()).apply();
    }

    private void toggleReadingFocus(){
        if(current==null||!isReadingRoute(current.type))return;
        readingFocus=!readingFocus;
        bottom.setVisibility(readingFocus?View.GONE:View.VISIBLE);
        appTop(); // Keep page and ScrollView attached: scroll position is unchanged.
    }

    private void resumeLastReader(){
        String route=prefs.getString("last_reader_route","");
        if(!isReadingRoute(route)){toast("Нет сохранённого места чтения");return;}
        String arg=prefs.getString("last_reader_arg","");
        int y=prefs.getInt("last_reader_scroll",0);
        restore(new Screen(route,arg));
        scroll.post(()->scroll.scrollTo(0,Math.max(0,y)));
    }

    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        setIntent(intent);
        handleHeartNavIntent(intent);
    }

    @Override protected void onResume(){
        super.onResume();
        if(prefs==null)return;
        // Restore host tab state after returning from a nested Activity.
        if(morphNavIndex==3 && current!=null)
            animateMorphNavTo(morphNavDestination(current.type),false);
        String currentMode=readThemeMode();
        String previousMode=themeMode;
        boolean previousDark=dark;
        themeMode=currentMode;
        dark=resolveThemeDark();
        synchronizeLegacyThemePreference();
        if(previousDark!=dark || !previousMode.equals(themeMode)){
            Screen s=current;
            int y=scroll==null?0:scroll.getScrollY();
            buildShell();
            restore(s);
            if(scroll!=null)scroll.post(()->scroll.scrollTo(0,y));
        }
    }

    private void handleHeartNavIntent(Intent intent){
        if(intent==null)return;
        String target=intent.getStringExtra("heart_nav");
        if(target==null||target.isEmpty())return;
        intent.removeExtra("heart_nav");
        if("home".equals(target)){
            renderHome(false);
        }else if("progress".equals(target)){
            renderProfile(false);
        }else if("search".equals(target)){
            renderSearch(false);
        }else if("settings".equals(target)){
            renderSettings(false);
        }else if("menu".equals(target)){
            renderHome(false);
            page.post(this::showSectionsDialog);
        }
    }

    // The string mode is the source of truth. The legacy "dark" bool remains
    // available to embedded modules and old installs without splitting themes.
    private String readThemeMode(){
        String configured=prefs.getString("theme_mode",null);
        if("system".equals(configured)||"light".equals(configured)
                ||"dark".equals(configured))return configured;
        if(prefs.contains("dark"))
            return prefs.getBoolean("dark",false)?"dark":"light";
        return "system";
    }

    private boolean resolveThemeDark(){
        if("dark".equals(themeMode))return true;
        if("light".equals(themeMode))return false;
        int uiMode=getResources().getConfiguration().uiMode;
        return (uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                ==android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    private void synchronizeLegacyThemePreference(){
        if(prefs.contains("theme_mode")
                && prefs.getBoolean("dark",!dark)==dark)return;
        prefs.edit().putString("theme_mode",themeMode)
                .putBoolean("dark",dark).apply();
    }

    // All manual theme changes, whether from Settings or the top toolbar,
    // select an explicit global mode and atomically update its legacy mirror.
    private void chooseThemeMode(String selectedMode){
        if(!"system".equals(selectedMode) && !"light".equals(selectedMode)
                && !"dark".equals(selectedMode))return;
        themeMode=selectedMode;
        dark=resolveThemeDark();
        prefs.edit().putString("theme_mode",themeMode)
                .putBoolean("dark",dark).apply();
    }

    private int bg(){return dark?Color.rgb(23,28,26):C_BG;}
    private int bg2(){return dark?Color.rgb(29,34,31):C_BG_2;}
    private int ink(){return dark?Color.rgb(236,239,236):C_INK;}
    private int muted(){return dark?Color.rgb(170,179,173):C_MUTED;}
    private int panel(){return dark?Color.rgb(37,44,40):C_PANEL;}
    private int line(){return dark?Color.rgb(61,70,65):C_LINE;}
    private int sageSoft(){return dark?Color.rgb(39,54,47):C_SAGE_SOFT;}
    private int blueSoft(){return dark?Color.rgb(39,48,57):C_BLUE_SOFT;}
    private int sandSoft(){return dark?Color.rgb(53,49,39):C_SAND_SOFT;}
    private int lavSoft(){return dark?Color.rgb(49,44,55):C_LAV_SOFT;}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private float sz(float v){return v*fontScale;}

    private Typeface tf(boolean bold){
        String family="sans-serif";
        if("classic".equals(fontMode)) family="serif";
        else if("compact".equals(fontMode)) family="sans-serif-condensed";
        return Typeface.create(family,bold?Typeface.BOLD:Typeface.NORMAL);
    }

    private void applyWindowChrome(){
        getWindow().setStatusBarColor(bg());
        getWindow().setNavigationBarColor(bg());
        int flags=0;
        if(!dark && Build.VERSION.SDK_INT>=23) flags|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if(!dark && Build.VERSION.SDK_INT>=26) flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    // Native moving indicator drawn beneath the four tabs, without a layout pass.
    private static final class MorphNavBackground extends Drawable {
        private final Drawable base;
        private final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint outline=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF capsule=new RectF();
        private final float outerPx,innerPx,verticalPx,radiusPx;
        float position;

        MorphNavBackground(Drawable original,boolean dark,float outer,float inner,
                           float vertical,float radius,float selected){
            base=original;
            outerPx=outer;
            innerPx=inner;
            verticalPx=vertical;
            radiusPx=radius;
            position=selected;
            fill.setColor(dark?Color.argb(65,124,161,137):Color.argb(37,53,109,87));
            outline.setStyle(Paint.Style.STROKE);
            outline.setStrokeWidth(Math.max(1f,inner*.38f));
            outline.setColor(dark?Color.argb(70,170,195,179):Color.argb(53,53,109,87));
        }
        void setPosition(float value){
            position=value;
            invalidateSelf();
        }
        @Override public void draw(Canvas canvas){
            android.graphics.Rect b=getBounds();
            base.setBounds(b);
            base.draw(canvas);
            float cell=(b.width()-outerPx*2)/4f;
            float left=b.left+outerPx+cell*position+innerPx;
            capsule.set(left,b.top+verticalPx,
                    left+cell-innerPx*2,b.bottom-verticalPx);
            canvas.drawRoundRect(capsule,radiusPx,radiusPx,fill);
            canvas.drawRoundRect(capsule,radiusPx,radiusPx,outline);
        }
        @Override public void setAlpha(int alpha){base.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(android.graphics.ColorFilter filter){
            base.setColorFilter(filter);
            invalidateSelf();
        }
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }

    private boolean morphAnimationsEnabled(){
        return !"off".equals(motionMode)
                && (Build.VERSION.SDK_INT<26 || ValueAnimator.areAnimatorsEnabled());
    }

    private boolean motionIsFull(){
        return "full".equals(motionMode) && morphAnimationsEnabled();
    }

    private int morphNavDestination(String sectionType){
        if("home".equals(sectionType))return 0;
        if("profile".equals(sectionType))return 2;
        return 1;
    }

    private void animateMorphNavTo(int destination,boolean animate){
        if(bottom==null||morphNavBackground==null)return;
        final int target=Math.max(0,Math.min(3,destination));
        if(morphNavIndex==target &&
                Math.abs(morphNavBackground.position-target)<.001f)return;
        morphNavIndex=target;
        if(morphNavAnimator!=null){morphNavAnimator.cancel();morphNavAnimator=null;}
        boolean motion=animate&&morphAnimationsEnabled();
        if(motion){
            morphNavAnimator=ValueAnimator.ofFloat(morphNavBackground.position,target);
            morphNavAnimator.setDuration(motionIsFull()?235:120);
            morphNavAnimator.setInterpolator(new android.view.animation.PathInterpolator(
                    .20f,0f,.10f,1f));
            morphNavAnimator.addUpdateListener(value->
                    morphNavBackground.setPosition((float)value.getAnimatedValue()));
            morphNavAnimator.start();
        }else{
            morphNavBackground.setPosition(target);
        }
        for(int i=0;i<bottom.getChildCount();i++){
            View tab=bottom.getChildAt(i);
            if(!(tab instanceof LinearLayout))continue;
            LinearLayout item=(LinearLayout)tab;
            ImageView icon=(ImageView)item.getChildAt(0);
            TextView label=(TextView)item.getChildAt(1);
            boolean selected=i==target;
            int tint=selected?C_SAGE:muted();
            icon.setColorFilter(tint);
            label.setTextColor(tint);
            icon.animate().cancel();
            if(motion){
                icon.animate().scaleX(selected?1.04f:1f)
                        .scaleY(selected?1.04f:1f)
                        .translationY(selected?-dp(2):0)
                        .setDuration(motionIsFull()?215:120)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
            }else{
                icon.setScaleX(selected?1.04f:1f);
                icon.setScaleY(selected?1.04f:1f);
                icon.setTranslationY(selected?-dp(2):0);
            }
        }
    }


    // Home tiles now navigate without snapshots or an expanding fullscreen overlay.
    // Navigation itself is softly faded in clear(); no card geometry is animated.

    // A Dialog uses a separate Android window; avoid reparenting its content
    // or doing expensive Bitmap work across Activity and Dialog windows.
    private void morphOpenDialogCard(View card,Dialog dialog,Runnable open){
        if(!card.isEnabled())return;
        card.setEnabled(false); // Prevent double navigation while expanding.
        if(!morphAnimationsEnabled()){
            dialog.setOnDismissListener(null);
            dialog.dismiss();
            open.run();
            return;
        }
        card.animate().cancel();
        card.animate().scaleX(1.025f).scaleY(1.025f).alpha(.87f)
                .setDuration(125)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .withEndAction(()->{
                    if(dialog.isShowing()){
                        dialog.setOnDismissListener(null);
                        dialog.dismiss();
                    }
                    open.run();
                }).start();
    }

    private void buildShell(){
        cancelInlineCollapseScroll();
        if(morphNavAnimator!=null){morphNavAnimator.cancel();morphNavAnimator=null;}
        applyWindowChrome();
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg());

        if(Build.VERSION.SDK_INT>=20){
            root.setOnApplyWindowInsetsListener((v,insets)->{
                v.setPadding(
                    0,
                    insets.getSystemWindowInsetTop(),
                    0,
                    insets.getSystemWindowInsetBottom()
                );
                return insets;
            });
        }

        topHost=new LinearLayout(this);
        topHost.setOrientation(LinearLayout.VERTICAL);
        topHost.setBackgroundColor(bg());
        topHost.setPadding(dp(8),dp(6),dp(8),dp(1));
        root.addView(topHost,new LinearLayout.LayoutParams(-1,-2));

        scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(bg());
        page=new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(12),dp(4),dp(12),dp(24));
        scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        bottom=new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER);
        bottom.setPadding(dp(8),dp(5),dp(8),dp(5));
        morphNavBackground=new MorphNavBackground(
                surfaceBg(
                        dark?Color.rgb(31,37,34):Color.rgb(251,247,240),
                        dark?Color.rgb(29,34,32):Color.rgb(248,244,236),
                        18,line()),
                dark,dp(8),dp(4),dp(6),dp(14),morphNavIndex);
        bottom.setBackground(morphNavBackground);
        bottom.setElevation(0f);
        LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(-1,dp(64));
        blp.setMargins(dp(8),0,dp(8),dp(8));
        root.addView(bottom,blp);
        setContentView(root);
        if(Build.VERSION.SDK_INT>=20){
            root.post(()->root.requestApplyInsets());
        }
        buildBottom();
    }

    private void buildBottom(){
        bottom.removeAllViews();
        navBtn(R.drawable.ic_nav_home,"Главная",C_SAGE,()->renderHome(true));
        navBtn(R.drawable.ic_nav_contents,"Содержание",muted(),this::openContents);
        navBtn(R.drawable.ic_nav_progress,"Прогресс",muted(),()->renderProfile(true));
        navBtn(R.drawable.ic_nav_menu,"Меню",muted(),this::showSectionsDialog);
        int selected=morphNavIndex;
        morphNavIndex=-1;
        animateMorphNavTo(selected,false);
    }

    // The home contents tab is personal, while inside a course it opens its TOC.
    private void updateContentsTabLabel(String type){
        if(bottom==null||bottom.getChildCount()<2)return;
        View cell=bottom.getChildAt(1);
        if(!(cell instanceof LinearLayout))return;
        LinearLayout item=(LinearLayout)cell;
        if(item.getChildCount()<2||!(item.getChildAt(1) instanceof TextView))return;
        String label=("home".equals(type)||"personalReadingHub".equals(type))
                ?"Навигация":("analytics".equals(type)||"profile".equals(type)
                ||"taskNavigator".equals(type)||"taskModeQuestions".equals(type)
                ||"knowledgeSnapshot".equals(type))?"Задания":"Содержание";
        ((TextView)item.getChildAt(1)).setText(label);
        item.setContentDescription(label);
    }

    private void navBtn(int iconRes,String label,int color,Runnable r){
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(4),dp(2),dp(4),dp(2));

        ImageView icon=new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(color);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        box.addView(icon,new LinearLayout.LayoutParams(dp(24),dp(24)));

        TextView l=chromeText(label,11.2f,color,false);
        l.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams llp=new LinearLayout.LayoutParams(-1,dp(22));
        llp.setMargins(0,dp(2),0,0);
        box.addView(l,llp);

        final int navPosition=bottom.getChildCount();
        box.setContentDescription(label);
        box.setOnClickListener(v->{
            animateMorphNavTo(navPosition,true);
            r.run();
        });
        installPressMotion(box,.95f);
        bottom.addView(box,new LinearLayout.LayoutParams(0,-1,1));
    }

    // Compositor-only touch feedback: does not re-layout cards, text or scrolling.
    // OnTouch returns false so native clicks, accessibility and back gestures
    // keep their existing behavior. Non-clickable surfaces are not animated.
    private void installPressMotion(View view,float pressedScale){
        view.setOnTouchListener((v,event)->{
            if(!v.isEnabled() || !v.hasOnClickListeners())return false;
            if(Build.VERSION.SDK_INT>=26 &&
                    !android.animation.ValueAnimator.areAnimatorsEnabled())return false;
            switch(event.getActionMasked()){
                case android.view.MotionEvent.ACTION_DOWN:
                    v.animate().cancel();
                    v.animate().scaleX(pressedScale).scaleY(pressedScale)
                            .setDuration(90)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator())
                            .start();
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    v.animate().cancel();
                    v.animate().scaleX(1f).scaleY(1f)
                            .setDuration(175)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(.40f))
                            .start();
                    break;
                default: break;
            }
            return false;
        });
    }

    // Only home cards use true damped spring physics, with no re-layout.
    private void installHomeCardPressMotion(View view){
        final androidx.dynamicanimation.animation.SpringAnimation springX=
                new androidx.dynamicanimation.animation.SpringAnimation(
                        view,androidx.dynamicanimation.animation.DynamicAnimation.SCALE_X);
        final androidx.dynamicanimation.animation.SpringAnimation springY=
                new androidx.dynamicanimation.animation.SpringAnimation(
                        view,androidx.dynamicanimation.animation.DynamicAnimation.SCALE_Y);
        springX.setSpring(new androidx.dynamicanimation.animation.SpringForce(1f)
                .setStiffness(420f).setDampingRatio(.72f));
        springY.setSpring(new androidx.dynamicanimation.animation.SpringForce(1f)
                .setStiffness(420f).setDampingRatio(.72f));
        view.setOnTouchListener((v,event)->{
            if(!v.isEnabled()||!v.hasOnClickListeners()||!morphAnimationsEnabled())
                return false;
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    springX.cancel();
                    springY.cancel();
                    v.animate().cancel();
                    v.animate().setStartDelay(0)
                            .scaleX(.97f).scaleY(.97f)
                            .setDuration(motionIsFull()?100:65)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator())
                            .start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().cancel();
                    springX.setStartVelocity(0f);
                    springY.setStartVelocity(0f);
                    springX.animateToFinalPosition(1f);
                    springY.animateToFinalPosition(1f);
                    break;
                default: break;
            }
            return false;
        });
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            @Override public void onViewAttachedToWindow(View v){}
            @Override public void onViewDetachedFromWindow(View v){
                springX.cancel();
                springY.cancel();
                v.animate().cancel();
            }
        });
    }

    // Make the rebound visible before the next screen removes this card.
    private void openHomeCardWithSpring(View card,Runnable open){
        if(homeCardNavigationPending)return;
        if(!motionIsFull()){open.run();return;}
        homeCardNavigationPending=true;
        final Screen source=current;
        card.postDelayed(()->{
            homeCardNavigationPending=false;
            if(current==source&&card.isAttachedToWindow()&&!isFinishing())
                open.run();
        },110); // Fast feedback without a 300ms blocking pause.
    }

    private void installHomeCardRipple(View card){
        int ink=dark?Color.argb(48,214,226,217):Color.argb(30,82,108,95);
        android.graphics.drawable.GradientDrawable mask=solidBg(Color.WHITE,20,0);
        card.setForeground(new android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(ink),null,mask));
    }

    private GradientDrawable solidBg(int color,float radius,int stroke){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radius));
        if(stroke!=0)g.setStroke(dp(1),stroke);
        return g;
    }

    private GradientDrawable surfaceBg(int start,int end,float radius,int stroke){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});
        g.setCornerRadius(dp(radius));
        if(stroke!=0)g.setStroke(dp(1),stroke);
        return g;
    }

    private TextView text(String s,float size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(s==null?"":s);
        t.setTextSize(sz(size));
        t.setTextColor(color);
        t.setLineSpacing(dp(2),
                current!=null&&isReadingRoute(current.type)&&size>=13
                        ?readingLineSpacing:1.09f);
        t.setTypeface(tf(bold));
        t.setIncludeFontPadding(false);
        t.setPadding(0,dp(4),0,dp(4));
        return t;
    }

    private void add(TextView t){page.addView(t,new LinearLayout.LayoutParams(-1,-2));}
    private Space gap(int h){Space s=new Space(this);page.addView(s,new LinearLayout.LayoutParams(1,dp(h)));return s;}

    private LinearLayout newSurface(int color,float radius,int padding,float elevation){
        LinearLayout c=new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(padding),dp(padding),dp(padding),dp(padding));
        int end=dark?color:blend(color,Color.WHITE,0.22f);
        c.setBackground(surfaceBg(color,end,radius,0));
        c.setElevation(0f);
        return c;
    }

    private LinearLayout homeSurface(int color,float radius,int padding,float elevation){
        LinearLayout c=new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(padding),dp(padding),dp(padding),dp(padding));
        int end=dark?blend(color,Color.BLACK,.015f):blend(color,Color.WHITE,.035f);
        c.setBackground(surfaceBg(color,end,radius,0));
        c.setElevation(0f);
        return c;
    }

    private LinearLayout card(int color){
        LinearLayout c=newSurface(color,18,14,0);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(8),0,dp(8));
        page.addView(c,lp);
        return c;
    }

    private int blend(int a,int b,float f){
        int r=(int)(Color.red(a)*(1-f)+Color.red(b)*f);
        int g=(int)(Color.green(a)*(1-f)+Color.green(b)*f);
        int bl=(int)(Color.blue(a)*(1-f)+Color.blue(b)*f);
        return Color.rgb(r,g,bl);
    }

    private Button action(String label,int color){
        Button b=new Button(this);b.setStateListAnimator(null);
        b.setText(label); b.setTextSize(sz(16)); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setTypeface(tf(false)); b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14),0,dp(14),0);
        b.setBackground(surfaceBg(color,blend(color,Color.BLACK,.08f),18,0));
        b.setElevation(0f);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(56));
        lp.setMargins(0,dp(10),0,0); b.setLayoutParams(lp);
        installPressMotion(b,.975f);
        return b;
    }

    private Button outline(String label){
        Button b=new Button(this);b.setStateListAnimator(null);
        b.setText(label); b.setTextSize(sz(15)); b.setTextColor(ink()); b.setAllCaps(false);
        b.setTypeface(tf(false)); b.setGravity(Gravity.CENTER_VERTICAL|Gravity.CENTER_HORIZONTAL);
        b.setPadding(dp(12),0,dp(12),0);
        b.setBackground(surfaceBg(dark?Color.rgb(43,50,46):Color.rgb(251,249,244),dark?Color.rgb(39,46,42):Color.rgb(247,244,237),16,line()));
        b.setElevation(0f);
        installPressMotion(b,.98f);
        return b;
    }

    private Button miniButton(String label){
        Button b=outline(label);
        b.setTextSize(sz("Aa".equals(label)?16:21));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(50),dp(50));
        lp.setMargins(dp(8),0,0,0); b.setLayoutParams(lp);
        return b;
    }


    private Button tinyAction(String label){
        Button b=outline(label);
        b.setTextSize(sz(11.5f));
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        return b;
    }

    private void copyContent(String content){
        ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        if(cm!=null){
            cm.setPrimaryClip(ClipData.newPlainText("Аль-Фатиха",content));
            toast("Скопировано");
        }
    }

    private void shareContent(String content){
        try{
            Intent i=new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT,content);
            startActivity(Intent.createChooser(i,"Поделиться"));
        }catch(Exception e){
            toast("Не удалось открыть меню «Поделиться»");
        }
    }

    private boolean isMaterialSaved(String id){
        return prefs.getStringSet("material_bookmarks",new HashSet<>()).contains(id);
    }

    private int materialSavedCount(){
        return prefs.getStringSet("material_bookmarks",new HashSet<>()).size();
    }

    private void toggleMaterialSaved(String id){
        HashSet<String> set=new HashSet<>(
                prefs.getStringSet("material_bookmarks",new HashSet<>()));
        if(!set.add(id))set.remove(id);
        prefs.edit().putStringSet("material_bookmarks",set).apply();
    }

    private void addActionCell(LinearLayout row,Button b,boolean first){
        LinearLayout.LayoutParams lp=
                new LinearLayout.LayoutParams(0,dp(46),1);
        if(!first)lp.setMargins(dp(6),0,0,0);
        row.addView(b,lp);
    }

    private LinearLayout contentActions(String saveId,String content,boolean allowSave){
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0,dp(9),0,dp(3));

        boolean first=true;

        if(allowSave){
            Button save=tinyAction(
                    isMaterialSaved(saveId)?"★ Сохранено":"☆ Сохранить");
            save.setOnClickListener(v->{
                toggleMaterialSaved(saveId);
                save.setText(
                        isMaterialSaved(saveId)?"★ Сохранено":"☆ Сохранить");
            });
            addActionCell(row,save,true);
            first=false;
        }

        Button copy=tinyAction("⧉ Копировать");
        copy.setOnClickListener(v->copyContent(content));
        addActionCell(row,copy,first);

        Button share=tinyAction("↗ Поделиться");
        share.setOnClickListener(v->shareContent(content));
        addActionCell(row,share,false);

        return row;
    }

    private void markDone(Button b,String label){
        b.setText(label);
        b.setTextColor(muted());
        b.setBackground(surfaceBg(
                dark?Color.rgb(43,49,46):Color.rgb(241,240,235),
                dark?Color.rgb(39,45,42):Color.rgb(247,245,240),
                18,line()));
        b.setAlpha(.68f);
        b.setEnabled(false);
    }

    private String introShareText(){
        JSONArray a=arr("mind_intro.json");
        StringBuilder b=new StringBuilder("Важное предисловие\n\n");
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);
            if(o==null)continue;
            String title=o.optString("title");
            String body=o.optString("text");
            if(!title.isEmpty())b.append(title).append("\n");
            if(!body.isEmpty())b.append(body).append("\n\n");
        }
        return b.toString().trim();
    }

    private String lessonShareText(JSONObject o){
        StringBuilder b=new StringBuilder();

        b.append(o.optString("t"));
        String ru=o.optString("ru");
        if(!ru.isEmpty())b.append("\n").append(ru);

        JSONArray wa=o.optJSONArray("words");
        if(wa!=null && wa.length()>0){
            b.append("\n\nСлова и смысл:");
            for(int i=0;i<wa.length();i++){
                JSONArray w=wa.optJSONArray(i);
                if(w==null)continue;
                b.append("\n• ")
                 .append(w.optString(0))
                 .append(" — ")
                 .append(w.optString(1));
            }
        }

        String meaning=o.optString("meaning");
        if(!meaning.isEmpty())
            b.append("\n\nПонять смысл:\n").append(meaning);

        String recognition=o.optString("recognition");
        if(!recognition.isEmpty())
            b.append("\n\nЧто я признаю перед Аллахом:\n").append(recognition);

        String heart=o.optString("heart");
        if(!heart.isEmpty())
            b.append("\n\nЧто должно быть в сердце:\n").append(heart);

        String obligation=o.optString("obligation");
        if(!obligation.isEmpty())
            b.append("\n\nК чему это обязывает:\n").append(obligation);

        String prompt=o.optString("prompt");
        if(!prompt.isEmpty())
            b.append("\n\nВо время намаза:\n").append(prompt);

        String mistake=o.optString("mistake");
        if(!mistake.isEmpty())
            b.append("\n\nТипичная ошибка:\n").append(mistake);

        String src=o.optString("src");
        if(!src.isEmpty())
            b.append("\n\nИсточник: ").append(src);

        return b.toString().trim();
    }

    private String deepShareText(String title,JSONArray d){
        StringBuilder b=new StringBuilder(title).append("\n\n");
        for(int j=0;j<d.length();j++){
            Object x=d.opt(j);
            if(x instanceof JSONArray){
                JSONArray a=(JSONArray)x;
                for(int k=0;k<a.length();k++)
                    b.append("• ").append(a.optString(k)).append("\n");
            }else if(x!=null){
                b.append(String.valueOf(x)).append("\n\n");
            }
        }
        return b.toString().trim();
    }

    private String qayyimShareText(JSONObject o){
        StringBuilder b=new StringBuilder("Разбор Ибн аль-Каййима\n\n");

        String words=o.optString("words");
        if(!words.isEmpty())
            b.append("Слова и смысл разбора:\n").append(words).append("\n\n");

        String detail=o.optString("detail");
        if(!detail.isEmpty())
            b.append("Подробнее:\n").append(detail).append("\n\n");

        JSONArray benefits=o.optJSONArray("benefits");
        if(benefits!=null && benefits.length()>0){
            b.append("Пользы для осознанного чтения:\n");
            for(int i=0;i<benefits.length();i++)
                b.append("• ").append(benefits.optString(i)).append("\n");
        }

        String src=o.optString("src");
        if(!src.isEmpty())
            b.append("\nИсточник: ").append(src);

        return b.toString().trim();
    }

    private String quizQuestionShareText(JSONObject q,String mode){
        StringBuilder b=new StringBuilder();

        if("match".equals(mode)||"match".equals(q.optString("type"))){
            b.append(q.optString("title"));
            JSONArray left=q.optJSONArray("left");
            JSONArray right=q.optJSONArray("right");

            if(left!=null){
                b.append("\n\nТермины:");
                for(int i=0;i<left.length();i++)
                    b.append("\n").append(i+1).append(". ").append(left.optString(i));
            }

            if(right!=null){
                b.append("\n\nВарианты:");
                for(int i=0;i<right.length();i++)
                    b.append("\n").append(i+1).append(". ").append(right.optString(i));
            }

            return b.toString().trim();
        }

        b.append(qText(q,mode));

        JSONArray opts=optionsAsArray(q,mode);
        if(opts.length()>0){
            b.append("\n\nВарианты:");
            for(int i=0;i<opts.length();i++)
                b.append("\n").append(i+1).append(". ").append(opts.optString(i));
        }

        return b.toString().trim();
    }

    private String quizResultShareText(JSONObject q,String mode,int correct){
        StringBuilder b=new StringBuilder(quizQuestionShareText(q,mode));
        JSONArray opts=optionsAsArray(q,mode);

        if(correct>=0 && correct<opts.length()){
            b.append("\n\nПравильный ответ: ")
             .append(correct+1)
             .append(". ")
             .append(opts.optString(correct));
        }

        String ex=explanation(q,mode,correct);
        if(!ex.isEmpty())
            b.append("\n\nРазбор:\n").append(ex);

        String src=sources(q);
        if(!src.isEmpty())
            b.append("\n\nИсточник: ").append(src);

        return b.toString().trim();
    }

    private String quizMultiResultShareText(
            JSONObject q,String mode,Set<Integer> correct){

        StringBuilder b=new StringBuilder(quizQuestionShareText(q,mode));
        JSONArray opts=optionsAsArray(q,mode);

        b.append("\n\nПравильные ответы:");

        ArrayList<Integer> sorted=new ArrayList<>(correct);
        Collections.sort(sorted);

        for(int i:sorted){
            b.append("\n").append(i+1);
            if(i>=0 && i<opts.length())
                b.append(". ").append(opts.optString(i));
        }

        String note=q.optString("note");
        if(!note.isEmpty())
            b.append("\n\nРазбор:\n").append(note);

        String src=sources(q);
        if(!src.isEmpty())
            b.append("\n\nИсточник: ").append(src);

        return b.toString().trim();
    }

    private String quizMatchResultShareText(JSONObject q){
        StringBuilder b=new StringBuilder(quizQuestionShareText(q,"match"));

        JSONArray ex=q.optJSONArray("explanations");
        if(ex!=null && ex.length()>0){
            b.append("\n\nРазбор:");
            for(int i=0;i<ex.length();i++)
                b.append("\n• ").append(ex.optString(i));
        }

        String src=sources(q);
        if(!src.isEmpty())
            b.append("\n\nИсточник: ").append(src);

        return b.toString().trim();
    }

    private String freeResultShareText(JSONObject q,String mode){
        StringBuilder b=new StringBuilder(quizQuestionShareText(q,mode));

        String model=q.optString("model");
        if(!model.isEmpty())
            b.append("\n\nЭталон ответа:\n").append(model);

        String key=q.optString("key");
        if(!key.isEmpty())
            b.append("\n\nКлюч: ").append(key);

        String src=sources(q);
        if(!src.isEmpty())
            b.append("\n\nИсточник: ").append(src);

        return b.toString().trim();
    }

    private ArrayAdapter<String> themedSpinnerAdapter(ArrayList<String> values){
        ArrayAdapter<String> ad=new ArrayAdapter<String>(
                this,android.R.layout.simple_spinner_item,values){

            private TextView tune(TextView t,boolean dropdown){
                t.setTextColor(ink());
                t.setTextSize(sz(15));
                t.setTypeface(tf(false));
                t.setPadding(dp(12),dp(12),dp(12),dp(12));

                if(dropdown)
                    t.setBackgroundColor(
                            dark?Color.rgb(42,49,45):Color.rgb(255,254,250));
                else
                    t.setBackgroundColor(Color.TRANSPARENT);

                return t;
            }

            @Override public View getView(
                    int position,View convertView,ViewGroup parent){
                return tune(
                        (TextView)super.getView(position,convertView,parent),
                        false);
            }

            @Override public View getDropDownView(
                    int position,View convertView,ViewGroup parent){
                return tune(
                        (TextView)super.getDropDownView(
                                position,convertView,parent),
                        true);
            }
        };

        ad.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        return ad;
    }


    private boolean isMindMode(String m){return "mind_quick".equals(m)||"mind_exam".equals(m);}
    private boolean isPrayerQuizMode(String m){return "prayer_medium".equals(m)||"prayer_hard".equals(m);}
    private JSONArray quickMindArray(){JSONArray all=arr("mind_exam.json"),out=new JSONArray();Set<Integer> legacy=new HashSet<>(Arrays.asList(1,2,3,4,5,6,7,8,9,11,12,13,14,15,20));for(int i=0;i<all.length();i++){JSONObject q=all.optJSONObject(i);if(q!=null&&legacy.contains(q.optInt("id",-1)))out.put(q);}JSONArray extra=arr("mind_check.json");for(int i=0;i<extra.length();i++)out.put(extra.opt(i));return out;}
    private int savedSetCount(String key){return prefs.getStringSet(key,new HashSet<>()).size();}
    private void markSavedSet(String key,String value){HashSet<String>s=new HashSet<>(prefs.getStringSet(key,new HashSet<>()));s.add(value);prefs.edit().putStringSet(key,s).apply();}
    private String mindQuestionType(JSONObject q){return q==null?"":""+q.optString("type","mcq");}

    private KnowledgeAnalytics analytics(){return new KnowledgeAnalytics(prefs,knowledgeCatalog());}

    private KnowledgeAnalytics.Catalog knowledgeCatalog(){
        if(knowledgeCatalog!=null)return knowledgeCatalog;
        KnowledgeAnalytics.Catalog catalog=new KnowledgeAnalytics.Catalog();
        for(String mode:QUIZ_MODES){
            JSONArray data=quizArray(mode);
            for(int i=0;i<data.length();i++){
                JSONObject q=data.optJSONObject(i);if(q==null)continue;
                String state=qid(mode,q),canonical=canonicalQuestionId(mode,q);
                catalog.add(canonical,state,mode,i,analyticsQuestionTitle(mode,q),analyticsArea(mode,q,i),analyticsErrorType(mode,q,i));
            }
        }
        for(String mode:new String[]{"mind_mistakes","mind_life"}){
            JSONArray data=quizArray(mode);
            for(int i=0;i<data.length();i++){
                JSONObject q=data.optJSONObject(i);if(q==null)continue;
                String state=qid(mode,q);
                catalog.add(state,state,mode,i,analyticsQuestionTitle(mode,q),analyticsArea(mode,q,i),analyticsErrorType(mode,q,i));
            }
        }
        knowledgeCatalog=catalog;return catalog;
    }

    private String canonicalQuestionId(String mode,JSONObject q){
        Object raw=q.opt("id");
        if(("mind_quick".equals(mode)||"mind_exam".equals(mode))&&raw instanceof Number)
            return "mind_core:"+String.valueOf(raw);
        return qid(mode,q);
    }

    private String analyticsQuestionTitle(String mode,JSONObject q){
        String title=q.optString("question");
        if(isMindMode(mode))title=q.optString("q",q.optString("title"));
        if("match".equals(mode)||"match".equals(q.optString("type")))title=q.optString("title",title);
        if("mind_mistakes".equals(mode)||"mind_life".equals(mode))title=q.optString("title")+" — "+q.optString("question");
        if(title.isEmpty())title=modeTitle(mode)+" · задание";
        return title;
    }

    private String analyticsArea(String mode,JSONObject q,int index){
        if("mind_mistakes".equals(mode))return KnowledgeAnalytics.AREA_ERRORS;
        if("mind_life".equals(mode))return KnowledgeAnalytics.AREA_PRACTICE;
        if(isMindMode(mode)){
            String cat=mindAssessmentCategory(mode,q);
            if("connections".equals(cat))return KnowledgeAnalytics.AREA_CONNECTIONS;
            if("heart".equals(cat))return KnowledgeAnalytics.AREA_HEART;
            if("practice".equals(cat))return KnowledgeAnalytics.AREA_PRACTICE;
            if("errors".equals(cat))return KnowledgeAnalytics.AREA_ERRORS;
            return KnowledgeAnalytics.AREA_MEANING;
        }
        if(isPrayerQuizMode(mode)){
            String type=q.optString("error_type");
            if("evidence_strength".equals(type))return KnowledgeAnalytics.AREA_HADITH;
            if("terminology".equals(type))return KnowledgeAnalytics.AREA_ARABIC;
            if("heart_state".equals(type))return KnowledgeAnalytics.AREA_HEART;
            if("practice".equals(type))return KnowledgeAnalytics.AREA_PRACTICE;
            if("verse_links".equals(type))return KnowledgeAnalytics.AREA_CONNECTIONS;
            return KnowledgeAnalytics.AREA_MEANING;
        }
        if("hadith".equals(mode))return KnowledgeAnalytics.AREA_HADITH;
        if("multi".equals(mode))return KnowledgeAnalytics.AREA_MEANING;
        if("match".equals(mode)){
            if(index==0||index==1||index==3||index==7)return KnowledgeAnalytics.AREA_ARABIC;
            if(index==4||index==5||index==18)return KnowledgeAnalytics.AREA_CONNECTIONS;
            if(index==2||index==11||index==16)return KnowledgeAnalytics.AREA_ERRORS;
            if(index==9||index==10||index==14||index==15)return KnowledgeAnalytics.AREA_METHOD;
            if(index==17)return KnowledgeAnalytics.AREA_HADITH;
            if(index==19)return KnowledgeAnalytics.AREA_PRACTICE;
            if(index==8)return KnowledgeAnalytics.AREA_TAFSIR;
            return KnowledgeAnalytics.AREA_MEANING;
        }
        if("expert".equals(mode)||"free".equals(mode)){
            String topic=q.optString("topic");
            if(topic.contains("Методология"))return KnowledgeAnalytics.AREA_METHOD;
            if(topic.contains("Хадисы"))return KnowledgeAnalytics.AREA_HADITH;
            if(topic.contains("Терминология"))return KnowledgeAnalytics.AREA_ARABIC;
            if(topic.contains("Структура"))return KnowledgeAnalytics.AREA_CONNECTIONS;
            return KnowledgeAnalytics.AREA_MEANING;
        }
        String section=q.optString("section"),topic=q.optString("topic");
        if(section.contains("Хадисы")||topic.contains("Хадис"))return KnowledgeAnalytics.AREA_HADITH;
        if(section.contains("Лексика")||topic.contains("Граммат")||topic.contains("чтени")||topic.contains("слова"))return KnowledgeAnalytics.AREA_ARABIC;
        if(section.contains("Прямой путь")||section.contains("Наставление")||section.contains("Ибн аль-Каййима")||section.contains("Хвала"))return KnowledgeAnalytics.AREA_MEANING;
        return KnowledgeAnalytics.AREA_TAFSIR;
    }

    private String analyticsErrorType(String mode,JSONObject q,int index){
        String explicit=q.optString("error_type");if(!explicit.isEmpty())return explicit;
        if(isMindMode(mode)){
            String area=analyticsArea(mode,q,index);
            if(KnowledgeAnalytics.AREA_CONNECTIONS.equals(area))return "verse_links";
            if(KnowledgeAnalytics.AREA_HEART.equals(area))return "heart_state";
            if(KnowledgeAnalytics.AREA_PRACTICE.equals(area))return "practice";
            if(KnowledgeAnalytics.AREA_ERRORS.equals(area))return "surface_memory";
            return "close_meanings";
        }
        if("classic".equals(mode)&&q.optString("section").startsWith("Найди неточность"))
            return q.optString("section").contains("Хадисы")?"evidence_strength":"close_meanings";
        if("expert".equals(mode)||"free".equals(mode)){
            String topic=q.optString("topic");
            if(topic.contains("Методология")||topic.contains("Хадисы"))return "evidence_strength";
            if(topic.contains("Терминология"))return "terminology";
            if(topic.contains("Структура"))return "verse_links";
            return "close_meanings";
        }
        if("match".equals(mode)){
            String area=analyticsArea(mode,q,index);
            if(KnowledgeAnalytics.AREA_METHOD.equals(area))return "evidence_strength";
            if(KnowledgeAnalytics.AREA_ARABIC.equals(area))return "terminology";
            if(KnowledgeAnalytics.AREA_CONNECTIONS.equals(area))return "verse_links";
            if(KnowledgeAnalytics.AREA_ERRORS.equals(area))return "close_meanings";
        }
        return "";
    }

    private void migrateScenarioProgress(){
        if(prefs.getBoolean("analytics_scenario_migration_v1",false))return;
        HashSet<String> answered=new HashSet<>(prefs.getStringSet("answered_ids",new HashSet<>()));
        HashSet<String> wrong=new HashSet<>(prefs.getStringSet("wrong_ids",new HashSet<>()));
        for(String mode:new String[]{"mind_mistakes","mind_life"}){
            Set<String> oldAnswered=prefs.getStringSet(mode+"_answered",new HashSet<>());
            Set<String> oldWrong=prefs.getStringSet(mode+"_wrong",new HashSet<>());
            for(String id:oldAnswered)answered.add(mode+":"+id);
            for(String id:oldWrong)wrong.add(mode+":"+id);
        }
        prefs.edit().putStringSet("answered_ids",answered).putStringSet("wrong_ids",wrong)
                .putBoolean("analytics_scenario_migration_v1",true).apply();
    }
    private String lessonText(JSONObject o){return o.optString("t")+"\n"+o.optString("ru")+"\n\nПонять смысл:\n"+o.optString("meaning")+"\n\nЧто должно быть в сердце:\n"+o.optString("heart")+"\n\nВо время намаза:\n"+o.optString("prompt")+"\n\nИсточник: "+o.optString("src");}
    private String questionText(JSONObject q,String mode){StringBuilder b=new StringBuilder(qText(q,mode));JSONArray a=optionsAsArray(q,mode);if(a.length()>0){b.append("\n\nВарианты:");for(int i=0;i<a.length();i++)b.append("\n").append(i+1).append(". ").append(a.optString(i));}return b.toString();}
    private String answerText(JSONObject q,String mode,int correct){StringBuilder b=new StringBuilder(questionText(q,mode));JSONArray a=optionsAsArray(q,mode);if(correct>=0&&correct<a.length())b.append("\n\nПравильный ответ: ").append(correct+1).append(". ").append(a.optString(correct));String e=explanation(q,mode,correct);if(!e.isEmpty())b.append("\n\nРазбор:\n").append(e);String src=sources(q);if(!src.isEmpty())b.append("\n\nИсточник: ").append(src);return b.toString();}

    private void clear(String type,String arg,boolean push){
        // No delayed inline animation may change the new screen's scroll position.
        cancelInlineCollapseScroll();
        if(push && current!=null && (!current.type.equals(type)||!current.arg.equals(arg))){
            current.scrollY=scroll==null?0:scroll.getScrollY();
            history.push(current);
        }
        rememberReaderPosition();
        current=new Screen(type,arg);
        updateContentsTabLabel(type);
        if(!isReadingRoute(type))readingFocus=false;
        if(bottom!=null)bottom.setVisibility(readingFocus?View.GONE:View.VISIBLE);
        homeCardNavigationPending=false;
        animateMorphNavTo(morphNavDestination(type),true);
        if(topHost!=null)topHost.removeAllViews();
        page.animate().cancel();
        page.removeAllViews();
        page.setPadding(dp(12),dp(4),dp(12),dp(24));
        page.setBackgroundColor(bg());
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.scrollTo(0,0);
        final Screen arriving=current;
        final boolean home="home".equals(type);
        final boolean fromHome=push && !history.isEmpty()
                && "home".equals(history.peek().type);
        final boolean softHomeTransition=home || fromHome;
        if(morphAnimationsEnabled()){
            page.setAlpha(softHomeTransition?.965f:.94f);
            page.setTranslationX(softHomeTransition?0:dp(push?10:-7));
            page.setTranslationY(dp(softHomeTransition?6:3));
            page.setScaleX(softHomeTransition?1f:.997f);
            page.setScaleY(softHomeTransition?1f:.997f);
            page.post(()->{
                if(current!=arriving)return;
                page.animate().alpha(1f).translationX(0f).translationY(0f)
                        .scaleX(1f).scaleY(1f)
                        .setDuration(motionIsFull()?(softHomeTransition?235:205):130)
                        .setInterpolator(softHomeTransition
                                ?new android.view.animation.PathInterpolator(.22f,0f,.12f,1f)
                                :new android.view.animation.DecelerateInterpolator())
                        .start();
            });
        }else{
            page.setAlpha(1f);
            page.setTranslationX(0f);
            page.setTranslationY(0f);
            page.setScaleX(1f);
            page.setScaleY(1f);
        }
    }

    private TextView chromeText(String value,float size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(value==null?"":value);
        // App chrome is intentionally independent from reading font scale and font mode.
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,dp(size));
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        t.setSingleLine(true);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(0,0,0,0);
        return t;
    }

    private TextView homeText(String value,float size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(value==null?"":value);
        // Home/dashboard typography is layout chrome, not reading content:
        // changing the reader font size must never reflow the dashboard.
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,dp(size));
        t.setTextColor(color);
        t.setTypeface(Typeface.create(bold?"serif":"sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        t.setLineSpacing(dp(1),1.03f);
        t.setPadding(0,0,0,0);
        return t;
    }

    private Button homeAction(String label,int color){
        Button b=new Button(this);b.setStateListAnimator(null);
        b.setText(label);
        b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,dp(14.2f));
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setTypeface(Typeface.create("serif",Typeface.BOLD));
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14),0,dp(14),0);
        b.setMinHeight(0); b.setMinimumHeight(0);
        b.setBackground(surfaceBg(color,blend(color,Color.BLACK,.06f),19,0));
        b.setElevation(0f);
        installPressMotion(b,.965f);
        return b;
    }

    private Button chromeMiniButton(String label){
        Button b=new Button(this);b.setStateListAnimator(null);
        b.setText(label);
        b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,dp("Aa".equals(label)?15:19));
        b.setTextColor(ink());
        b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        b.setGravity(Gravity.CENTER);
        b.setPadding(0,0,0,0);
        b.setMinWidth(0);b.setMinimumWidth(0);
        b.setMinHeight(0);b.setMinimumHeight(0);
        b.setBackground(surfaceBg(
                dark?Color.rgb(43,50,46):Color.rgb(251,249,244),
                dark?Color.rgb(39,46,42):Color.rgb(247,244,237),
                15,line()));
        b.setElevation(0f);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(38),dp(38));
        lp.setMargins(dp(4),0,0,0);
        b.setLayoutParams(lp);
        installPressMotion(b,.97f);
        return b;
    }

    private String chromeSectionTitle(){
        switch(currentSection){
            case "mind": return "Аль-Фатиха";
            case "prayerSecrets": return "Тайны молитвы";
            case "minorShirk": return "Малый ширк";
            case "hadithQudsi": return "Хадисы-кудси";
            case "quiz": return "Викторины";
            case "review": return "Повторение";
            case "exam": return "Экзамен";
            case "profile": return "Прогресс";
            case "settings": return "Настройки";
            case "search": return "Поиск";
            default: return "Компас сердца";
        }
    }

    private String chromeSectionSubtitle(){
        switch(currentSection){
            case "mind": return "Слова и глубокий смысл";
            case "prayerSecrets": return "Действия, слова и сердце";
            case "minorShirk": return "Защита единобожия";
            case "hadithQudsi": return "Достоверные · сахих и хасан";
            case "quiz": return "Проверка понимания";
            case "review": return "Работа над ошибками";
            case "exam": return "Итоговая проверка";
            case "profile": return "Ваш путь и результаты";
            case "settings": return "Текст, тема и чтение";
            case "search": return "Поиск по материалам";
            default: return "Следи, к Кому обращено сердце.";
        }
    }

    private int chromeSectionIcon(){
        switch(currentSection){
            case "mind": return R.drawable.home_book_mockup;
            case "prayerSecrets": return R.drawable.home_mihrab_mockup;
            case "minorShirk": return R.drawable.home_minor_shirk_exact;
            case "hadithQudsi": return R.drawable.home_resume_mockup;
            case "quiz":
            case "review":
            case "exam": return R.drawable.home_quiz_mockup;
            case "profile": return R.drawable.ic_nav_progress;
            case "settings": return R.drawable.heart_prayer_logo_exact;
            case "search": return R.drawable.ic_nav_contents;
            default: return R.drawable.heart_prayer_logo_exact;
        }
    }

    private boolean chromeUsesDashboardArtwork(){
        return "home".equals(currentSection)
                || "mind".equals(currentSection)
                || "prayerSecrets".equals(currentSection)
                || "minorShirk".equals(currentSection)
                || "hadithQudsi".equals(currentSection)
                || "quiz".equals(currentSection)
                || "review".equals(currentSection)
                || "exam".equals(currentSection)
                || "settings".equals(currentSection);
    }

    private int minorShirkAccent(){
        return dark?Color.rgb(111,132,122):Color.rgb(105,128,117);
    }

    private int minorShirkSoft(){
        return dark?Color.rgb(42,49,46):Color.rgb(241,242,237);
    }

    private void appTop(){
        final boolean homeTop="home".equals(current.type);

        LinearLayout host=topHost!=null?topHost:page;
        if(readingFocus && isReadingRoute(current.type)){
            if(topHost!=null){
                topHost.removeAllViews();
                topHost.setPadding(dp(12),0,dp(12),0);
            }
            LinearLayout compact=new LinearLayout(this);
            compact.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            Button show=chromeMiniButton("↙");
            show.setContentDescription("Показать панели чтения");
            show.setOnClickListener(v->toggleReadingFocus());
            compact.addView(show);
            host.addView(compact,new LinearLayout.LayoutParams(-1,dp(40)));
            return;
        }
        if(topHost!=null){
            topHost.removeAllViews();
            topHost.setPadding(
                    homeTop?dp(12):0,
                    homeTop?dp(6):0,
                    homeTop?dp(12):0,
                    homeTop?dp(1):0
            );
        }

        LinearLayout top;
        if(homeTop){
            top=homeSurface(
                    dark?Color.rgb(36,43,39):Color.rgb(251,247,240),
                    20,
                    5,
                    2
            );
        }else{
            top=new LinearLayout(this);
            top.setPadding(dp(10),dp(8),dp(10),dp(8));
            top.setBackgroundColor(bg());
        }
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams tlp=
                new LinearLayout.LayoutParams(-1,dp(homeTop?64:68));
        tlp.setMargins(0,0,0,homeTop?dp(4):0);
        host.addView(top,tlp);

        ImageView mark=new ImageView(this);
        mark.setImageResource(chromeSectionIcon());
        mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int iconPad=chromeUsesDashboardArtwork()?0:dp(8);
        mark.setPadding(iconPad,iconPad,iconPad,iconPad);

        boolean heartChrome=
                homeTop || "personalReadingHub".equals(current.type)
                || "settings".equals(currentSection);
        if(heartChrome){
            mark.setBackground(surfaceBg(
                    dark?Color.rgb(45,54,49):Color.rgb(247,242,232),
                    dark?Color.rgb(42,50,46):Color.rgb(251,247,239),
                    14,
                    dark?Color.rgb(57,66,61):Color.rgb(231,223,211)
            ));
            mark.setClipToOutline(true);
        }else{
            mark.setBackgroundColor(Color.TRANSPARENT);
        }

        int iconSize=homeTop?44:52;
        top.addView(
                mark,
                new LinearLayout.LayoutParams(dp(iconSize),dp(iconSize))
        );

        LinearLayout titles=new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setGravity(Gravity.CENTER_VERTICAL);
        titles.setPadding(dp(homeTop?7:10),0,dp(4),0);
        titles.setTranslationY(dp(homeTop?4:2));

        TextView title=chromeText(
                chromeSectionTitle(),
                homeTop?15.8f:16.2f,
                ink(),
                true
        );
        title.setSingleLine(true);
        title.setGravity(Gravity.BOTTOM|Gravity.LEFT);
        title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        title.setTextScaleX(1f);
        if(homeTop) title.setLetterSpacing(-.012f);

        titles.addView(
                title,
                new LinearLayout.LayoutParams(-1,dp(homeTop?23:24))
        );

        TextView subtitle=chromeText(
                chromeSectionSubtitle(),
                homeTop?9.4f:11.0f,
                muted(),
                false
        );
        subtitle.setTypeface(
                Typeface.create("sans-serif",Typeface.NORMAL)
        );
        subtitle.setSingleLine(!homeTop);
        subtitle.setMaxLines(homeTop?2:1);
        subtitle.setEllipsize(
                homeTop?null:android.text.TextUtils.TruncateAt.END
        );
        subtitle.setGravity(Gravity.TOP|Gravity.LEFT);
        subtitle.setLineSpacing(0,1.00f);

        LinearLayout.LayoutParams subtitleLp=
                new LinearLayout.LayoutParams(-1,dp(homeTop?28:18));
        subtitleLp.setMargins(0,dp(1),0,0);
        titles.addView(subtitle,subtitleLp);

        top.addView(
                titles,
                new LinearLayout.LayoutParams(0,dp(homeTop?54:52),1)
        );

        Button search=chromeMiniButton("⌕");
        search.setContentDescription("Поиск по приложению");
        search.setOnClickListener(v->renderSearch(true));
        top.addView(search);

        Button theme=chromeMiniButton(dark?"☀":"☾");
        theme.setContentDescription(dark?"Светлая тема":"Тёмная тема");
        theme.setOnClickListener(v->{
            Screen screen=current;
            screen.scrollY=scroll==null?0:scroll.getScrollY();
            chooseThemeMode(dark?"light":"dark");
            buildShell();
            restore(screen);
            current.scrollY=screen.scrollY;
            scroll.post(()->scroll.scrollTo(0,screen.scrollY));
        });
        top.addView(theme);

        if(isReadingRoute(current.type)){
            Button focus=chromeMiniButton("⤢");
            focus.setContentDescription("Режим сосредоточенного чтения");
            focus.setOnClickListener(v->toggleReadingFocus());
            top.addView(focus);
        }
        Button aa=chromeMiniButton("Aa");
        aa.setContentDescription("Настройки текста");
        aa.setOnClickListener(v->renderSettings(true));
        top.addView(aa);

        if(!homeTop){
            View divider=new View(this);
            divider.setBackgroundColor(line());
            host.addView(
                    divider,
                    new LinearLayout.LayoutParams(-1,dp(1))
            );
        }
    }

    private void addCourseDots(){
        LinearLayout dots=new LinearLayout(this); dots.setOrientation(LinearLayout.HORIZONTAL); dots.setGravity(Gravity.CENTER);
        HashSet<String> seen=new HashSet<>(prefs.getStringSet("mind_seen",new HashSet<>()));
        for(int i=0;i<8;i++){
            View v=new View(this);
            v.setBackground(solidBg(seen.contains(String.valueOf(i))?C_BLUE:blend(C_BLUE,Color.WHITE,.55f),99,0));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(7),1); lp.setMargins(dp(2),dp(6),dp(2),dp(8)); dots.addView(v,lp);
        }
        page.addView(dots,new LinearLayout.LayoutParams(-1,-2));
    }

    private void heroArabic(){
        gap(2);
        TextView ar=text("اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",30,ink(),true);
        ar.setGravity(Gravity.CENTER); ar.setTextDirection(View.TEXT_DIRECTION_RTL); ar.setTypeface(Typeface.create("serif",Typeface.BOLD));
        add(ar);
        TextView tr=text("«Веди нас прямым путём»",14,muted(),false); tr.setGravity(Gravity.CENTER); add(tr); gap(13);
    }

    private void header(String title,String sub){
        TextView t=text(title,27,ink(),false); add(t);
        if(sub!=null&&!sub.isEmpty()){TextView s=text(sub,14.5f,muted(),false); s.setPadding(0,dp(4),0,dp(5));add(s);} gap(8);
    }

    private TextView kicker(String s,int color){
        int tc=dark?blend(color,Color.WHITE,.48f):color;
        TextView t=text(s,11.5f,tc,true);t.setLetterSpacing(.06f);t.setAllCaps(true);
        int fill=dark?blend(color,Color.BLACK,.58f):blend(color,Color.WHITE,.70f);
        int border=dark?blend(color,Color.WHITE,.34f):blend(color,Color.WHITE,.55f);
        t.setBackground(solidBg(fill,99,border));t.setPadding(dp(10),dp(6),dp(10),dp(6));return t;
    }

    private TextView arrowChip(){
        TextView a=text("→",19,muted(),false);a.setGravity(Gravity.CENTER);
        a.setBackground(surfaceBg(dark?Color.rgb(44,51,47):Color.rgb(244,245,241),dark?Color.rgb(40,47,43):Color.rgb(239,242,238),15,line()));
        a.setElevation(0f); return a;
    }

    private TextView cardHead(LinearLayout card,String tag,int tagColor,String title){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.TOP);
        LinearLayout left=new LinearLayout(this);left.setOrientation(LinearLayout.VERTICAL);
        left.addView(kicker(tag,tagColor),new LinearLayout.LayoutParams(-2,-2));
        TextView h=text(title,25,ink(),false); h.setPadding(0,dp(10),0,0); left.addView(h);
        row.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        TextView arrow=arrowChip();row.addView(arrow,new LinearLayout.LayoutParams(dp(48),dp(48)));
        card.addView(row);return arrow;
    }

    private ProgressBar progressBar(int progress,int color){
        ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        p.setMax(100);p.setProgress(progress);p.setIndeterminate(false);
        p.setProgressTintList(ColorStateList.valueOf(color));
        p.setProgressBackgroundTintList(ColorStateList.valueOf(dark?Color.rgb(58,67,62):Color.rgb(214,222,217)));
        p.setPadding(0,0,0,0);return p;
    }

    private int seenMindCount(){return Math.min(8,prefs.getStringSet("mind_seen",new HashSet<>()).size());}

    private void markPrimaryLearningTrack(String track){
        prefs.edit().putString("last_learning_track",track).apply();
    }

    private String primaryLearningTrack(){
        String saved=prefs.getString("last_learning_track","");
        if("mind".equals(saved)||"prayer".equals(saved))return saved;
        return seenPrayerSecretCount()>0&&seenMindCount()==0?"prayer":"mind";
    }

    private int primaryLearningProgress(){
        if("prayer".equals(primaryLearningTrack())){
            int total=Math.max(1,arr("prayer_secrets.json").length()-1);
            return Math.min(100,seenPrayerSecretCount()*100/total);
        }
        return Math.min(100,seenMindCount()*100/8);
    }

    private String primaryLearningResumeText(){
        if("prayer".equals(primaryLearningTrack())){
            String line=prayerSecretResumeLine().replace("Продолжить · ","");
            return "Тайны молитвы · "+line;
        }
        String line=mindCourseResumeLine().replace("Продолжить · ","");
        if("Начать курс".equals(line))line="часть 1 из 8";
        return "Аль-Фатиха · "+line;
    }

    private void continuePrimaryLearning(){
        if("prayer".equals(primaryLearningTrack()))continuePrayerSecrets();
        else continueMindCourse();
    }

    private int quizAnsweredCount(String mode){
        JSONArray data=quizArray(mode);
        Set<String> answered=prefs.getStringSet("answered_ids",new HashSet<>());
        int done=0;
        for(int i=0;i<data.length();i++){
            JSONObject q=data.optJSONObject(i);
            if(q!=null&&answered.contains(qid(mode,q)))done++;
        }
        return done;
    }

    private String lastQuizKey(){
        String key=prefs.getString("last_quiz_kind","");
        if(!key.isEmpty())return key;
        String mode=prefs.getString("last_quiz_mode","");
        return mode.isEmpty()?"classic":mode;
    }

    private int lastQuizTotal(){
        String key=lastQuizKey();
        if("minor_shirk".equals(key))return arr("minor_shirk_quiz.json").length();
        if("prayer_basic".equals(key))return arr("prayer_check.json").length();
        return quizArray(key).length();
    }

    private int lastQuizAnswered(){
        String key=lastQuizKey();
        if("minor_shirk".equals(key))return minorShirkSeenCount("minor_shirk_quiz_answered");
        if("prayer_basic".equals(key))return prayerCheckAnsweredCount();
        return quizAnsweredCount(key);
    }

    private String lastQuizTitle(){
        String key=lastQuizKey();
        if("minor_shirk".equals(key))return "Малый ширк";
        if("prayer_basic".equals(key))return "Тайны молитвы · базовый";
        return modeTitle(key);
    }

    private void continueLastQuiz(){
        String key=lastQuizKey();
        if("minor_shirk".equals(key)){continueMinorShirkQuiz();return;}
        if("prayer_basic".equals(key)){continuePrayerCheck();return;}
        continueQuiz(key);
    }

    private int repeatCount(){return prefs.getStringSet("wrong_ids",new HashSet<>()).size();}

    private void openMindExam(){
        if(seenMindCount()<8){
            toast("Сначала пройдите все 8 смысловых частей");
            return;
        }
        beginFlow("exam_final",questionRefsForMode("mind_exam"));
    }

    private ArrayList<KnowledgeAnalytics.QuestionRef> questionRefsForMode(String mode){
        ArrayList<KnowledgeAnalytics.QuestionRef> out=new ArrayList<>();JSONArray data=quizArray(mode);
        for(int i=0;i<data.length();i++){
            JSONObject q=data.optJSONObject(i);if(q==null)continue;
            out.add(new KnowledgeAnalytics.QuestionRef(canonicalQuestionId(mode,q),qid(mode,q),mode,i,
                    analyticsQuestionTitle(mode,q),analyticsArea(mode,q,i),analyticsErrorType(mode,q,i)));
        }
        return out;
    }


    private String pickHeroPhraseForLaunch(){
        final int n=HERO_PHRASES.length;
        if(prefs==null || n==0)return "";
        ArrayList<Integer> order=new ArrayList<>();
        String saved=prefs.getString("home_phrase_order","");
        int pos=prefs.getInt("home_phrase_pos",0);
        boolean valid=!saved.isEmpty();
        HashSet<Integer> seen=new HashSet<>();
        if(valid){
            String[] parts=saved.split(",");
            if(parts.length!=n)valid=false;
            if(valid){
                for(String part:parts){
                    try{
                        int v=Integer.parseInt(part.trim());
                        if(v<0 || v>=n || !seen.add(v)){valid=false;break;}
                        order.add(v);
                    }catch(Exception e){
                        valid=false;
                        break;
                    }
                }
            }
        }
        if(!valid || pos<0 || pos>=n){
            order.clear();
            for(int i=0;i<n;i++)order.add(i);
            int last=prefs.getInt("home_phrase_last",-1);
            Collections.shuffle(order,new Random(System.nanoTime()^System.currentTimeMillis()));
            if(n>1 && order.get(0)==last)Collections.swap(order,0,1);
            pos=0;
        }
        int index=order.get(pos);
        StringBuilder encoded=new StringBuilder();
        for(int i=0;i<order.size();i++){
            if(i>0)encoded.append(',');
            encoded.append(order.get(i));
        }
        prefs.edit()
                .putString("home_phrase_order",encoded.toString())
                .putInt("home_phrase_pos",pos+1)
                .putInt("home_phrase_last",index)
                .apply();
        return HERO_PHRASES[index];
    }

    private float heroPhraseSizeDp(String phrase,int heroH){
        int len=phrase==null?0:phrase.length();
        float size;
        if(len>=95)size=19.0f;
        else if(len>=78)size=20.0f;
        else if(len>=62)size=21.0f;
        else if(len>=48)size=22.0f;
        else size=23.0f;
        if(heroH<=180)size-=1.2f;
        else if(heroH<=198)size-=.6f;
        return Math.max(17.5f,size);
    }

    private Typeface heartHandwritingTypeface;
    private Typeface heartHandwritingTypeface(){
        if(heartHandwritingTypeface==null){
            try{
                Typeface bundled=Typeface.createFromAsset(getAssets(),"fonts/Neucha.ttf");
                // Preserve the authentic script's fine strokes; synthetic bold hurts legibility.
                heartHandwritingTypeface=Typeface.create(bundled,Typeface.NORMAL);
            }catch(RuntimeException missingAsset){
                // Fail open if an incomplete development build lacks font assets.
                heartHandwritingTypeface=Typeface.create("casual",Typeface.NORMAL);
            }
        }
        return heartHandwritingTypeface;
    }

    // A real handwritten Cyrillic font, sized to fit without bitmap particles.
    private final class SandPhraseView extends View {
        private final String phrase;
        private final int phraseColor;
        private final float preferredSizeDp;
        private final boolean animateOnAttach;
        private final android.text.TextPaint textPaint=new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG|android.graphics.Paint.SUBPIXEL_TEXT_FLAG);
        private final android.graphics.Paint particlePaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private android.text.StaticLayout textLayout;
        private float layoutTop=0f;
        private float progress=1f;
        private android.animation.ValueAnimator animator;
        private float[] targetX,targetY,startX,startY,phase,radius,delay;
        private final Runnable startCallback=this::startSandAnimation;

        SandPhraseView(Context context,String phrase,float sizeDp,int color,boolean animate){
            super(context);
            this.phrase=phrase==null?"":phrase;
            this.preferredSizeDp=sizeDp;
            this.phraseColor=color;
            this.animateOnAttach=animate;
            textPaint.setColor(color);
            textPaint.setTypeface(heartHandwritingTypeface());
            particlePaint.setColor(color);
            particlePaint.setStyle(android.graphics.Paint.Style.FILL);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            setContentDescription(this.phrase);
            if(!animate)progress=1f;
        }

        @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){
            super.onSizeChanged(w,h,oldw,oldh);
            rebuildPhrase(w,h);
        }

        private android.text.StaticLayout makeLayout(int width,float textSizePx){
            textPaint.setTextSize(textSizePx);
            return android.text.StaticLayout.Builder
                    .obtain(phrase,0,phrase.length(),textPaint,Math.max(1,width))
                    .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false)
                    .setLineSpacing(0f,1.03f)
                    .build();
        }

        private void rebuildPhrase(int w,int h){
            if(w<=0 || h<=0)return;
            float sizePx=dp(preferredSizeDp);
            textLayout=makeLayout(w,sizePx);
            float minPx=dp(16.0f);
            float step=Math.max(1f,dp(.35f));
            while(textLayout.getHeight()>h && sizePx>minPx){
                sizePx=Math.max(minPx,sizePx-step);
                textLayout=makeLayout(w,sizePx);
            }
            layoutTop=Math.max(0f,(h-textLayout.getHeight())*.46f);
            if(animateOnAttach && morphAnimationsEnabled())buildSandParticles(w,h);
        }

        private void buildSandParticles(int w,int h){
            if(textLayout==null || w<=0 || h<=0)return;
            android.graphics.Bitmap mask=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas mc=new android.graphics.Canvas(mask);
            int oldColor=textPaint.getColor();
            int oldAlpha=textPaint.getAlpha();
            textPaint.setColor(Color.WHITE);
            textPaint.setAlpha(255);
            mc.save();
            mc.translate(0f,layoutTop);
            textLayout.draw(mc);
            mc.restore();
            textPaint.setColor(oldColor);
            textPaint.setAlpha(oldAlpha);

            int scan=Math.max(4,dp(1.30f));
            ArrayList<Integer> points=new ArrayList<>();
            int[] row=new int[w];
            for(int y=0;y<h;y+=scan){
                mask.getPixels(row,0,w,0,y,w,1);
                for(int x=0;x<w;x+=scan){
                    if(Color.alpha(row[x])>80)points.add((y<<16)|(x&0xffff));
                }
            }
            mask.recycle();

            Random random=new Random(phrase.hashCode()*1103515245L+12345L);
            Collections.shuffle(points,random);
            int count=Math.min(590,points.size());
            targetX=new float[count];
            targetY=new float[count];
            startX=new float[count];
            startY=new float[count];
            phase=new float[count];
            radius=new float[count];
            delay=new float[count];

            for(int i=0;i<count;i++){
                int packed=points.get(i);
                float tx=packed&0xffff;
                float ty=(packed>>>16)&0xffff;
                targetX[i]=tx;
                targetY[i]=ty;
                startX[i]=tx-dp(24f+random.nextFloat()*76f)-random.nextFloat()*dp(28f);
                startY[i]=ty+dp((random.nextFloat()-.5f)*38f);
                phase[i]=(float)(random.nextFloat()*Math.PI*2.0);
                radius[i]=Math.max(.7f,dp(.42f+random.nextFloat()*.48f));
                float leftToRight=(w<=1?0f:tx/(float)w)*.20f;
                delay[i]=Math.min(.34f,leftToRight+random.nextFloat()*.10f);
            }
        }

        @Override protected void onAttachedToWindow(){
            super.onAttachedToWindow();
            if(animateOnAttach && motionIsFull()){
                progress=0f;
                postDelayed(startCallback,90);
            }else{
                progress=1f;
            }
        }

        private void startSandAnimation(){
            if(!isAttachedToWindow() || getWidth()<=0 || textLayout==null){progress=1f;invalidate();return;}
            if(animator!=null)animator.cancel();
            animator=android.animation.ValueAnimator.ofFloat(0f,1f);
            long duration=Math.min(2250L,1620L+phrase.length()*6L);
            animator.setDuration(duration);
            animator.setInterpolator(new android.view.animation.LinearInterpolator());
            animator.addUpdateListener(a->{
                progress=(Float)a.getAnimatedValue();
                invalidate();
            });
            animator.addListener(new android.animation.AnimatorListenerAdapter(){
                @Override public void onAnimationEnd(android.animation.Animator animation){
                    progress=1f;
                    invalidate();
                }
            });
            animator.start();
        }

        private float clamp01(float v){
            return v<0f?0f:(v>1f?1f:v);
        }

        private void drawFinalText(android.graphics.Canvas canvas,int alpha){
            if(textLayout==null)return;
            int old=textPaint.getAlpha();
            textPaint.setColor(phraseColor);
            textPaint.setAlpha(Math.max(0,Math.min(255,alpha)));
            canvas.save();
            canvas.translate(0f,layoutTop);
            textLayout.draw(canvas);
            canvas.restore();
            textPaint.setAlpha(old);
        }

        @Override protected void onDraw(android.graphics.Canvas canvas){
            super.onDraw(canvas);
            if(textLayout==null)return;
            if(!animateOnAttach || progress>=.999f || targetX==null){
                drawFinalText(canvas,255);
                return;
            }

            // Lettering becomes readable as the particles travel into place.
            float textReveal=clamp01((progress-.36f)/.55f);
            if(textReveal>0f)drawFinalText(canvas,(int)(255f*textReveal));

            particlePaint.setColor(phraseColor);
            float particleFade=1f-clamp01((progress-.80f)/.20f);
            for(int i=0;i<targetX.length;i++){
                float local=clamp01((progress-delay[i])/(1f-delay[i]));
                if(local<=0f)continue;
                float ease=1f-(float)Math.pow(1f-local,3.0);
                float wind=(float)Math.sin(phase[i]+local*7.2f)*dp(3.1f)*(1f-ease);
                float lift=(float)Math.cos(phase[i]*.73f+local*5.4f)*dp(1.8f)*(1f-ease);
                float x=startX[i]+(targetX[i]-startX[i])*ease+wind;
                float y=startY[i]+(targetY[i]-startY[i])*ease+lift;
                int alpha=(int)(210f*particleFade*clamp01(.18f+local*1.35f));
                if(alpha<=0)continue;
                particlePaint.setAlpha(alpha);
                canvas.drawCircle(x,y,radius[i]*(.72f+.28f*local),particlePaint);
            }
        }

        @Override protected void onDetachedFromWindow(){
            removeCallbacks(startCallback);
            if(animator!=null)animator.cancel();
            animator=null;
            super.onDetachedFromWindow();
        }
    }

    private void renderHome(boolean push){
        clearActiveFlow();
        clear("home","",push);
        currentSection="home";
        appTop();

        // Home is intentionally a one-screen dashboard. Scale only its chrome
        // to the available phone height; course/reader typography is untouched.
        page.setPadding(dp(12),dp(1),dp(12),dp(4));
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        int screenH=getResources().getConfiguration().screenHeightDp;
        final int heroH;
        final int resumeH;
        if(screenH<=700){
            heroH=164; resumeH=0; homeTileHeightDp=122; homeTileIconDp=46;
            homeTileTitleSp=14.0f; homeTileSubSp=12.0f;
        }else if(screenH<=760){
            heroH=184; resumeH=0; homeTileHeightDp=128; homeTileIconDp=48;
            homeTileTitleSp=14.4f; homeTileSubSp=12.0f;
        }else{
            // Restore the approved visual scale: icons and typography must not
            // shrink just to force the dashboard into a single viewport.
            heroH=207; resumeH=0; homeTileHeightDp=136; homeTileIconDp=52;
            homeTileTitleSp=15.0f; homeTileSubSp=12.4f;
        }

        int pct=primaryLearningProgress();

        // Hero: real native text/actions over the approved interior artwork.
        FrameLayout hero=new FrameLayout(this);
        hero.setBackground(surfaceBg(
                dark?Color.rgb(39,45,41):Color.rgb(248,243,234),
                dark?Color.rgb(35,41,38):Color.rgb(252,248,241),
                25,0));
        hero.setElevation(0f);
        hero.setClipToOutline(true);
        hero.setForeground(null); // No decorative frame around the approved artwork.
        hero.setContentDescription("Продолжить обучение");
        hero.setOnClickListener(v->openHomeCardWithSpring(hero,this::continuePrimaryLearning));
        installHomeCardPressMotion(hero);

        ImageView heroArt=new ImageView(this);
        heroArt.setImageResource(R.drawable.heart_prayer_hero_exact);
        heroArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        heroArt.setContentDescription(null);
        hero.addView(heroArt,new FrameLayout.LayoutParams(-1,-1));

        // Gently calm the detailed right side so the reflection stays dominant.
        View rightTone=new View(this);
        GradientDrawable rightToneBg=new GradientDrawable(
                GradientDrawable.Orientation.RIGHT_LEFT,
                new int[]{
                        dark?Color.argb(24,18,25,22):Color.argb(18,48,65,57),
                        Color.TRANSPARENT
                });
        rightTone.setBackground(rightToneBg);
        FrameLayout.LayoutParams rtlp=new FrameLayout.LayoutParams(dp(210),-1);
        rtlp.gravity=Gravity.RIGHT;
        hero.addView(rightTone,rtlp);

        // A very light wash keeps text readable without hiding the photograph.
        View wash=new View(this);
        GradientDrawable washBg=new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        dark?Color.argb(220,31,37,34):Color.argb(230,248,243,234),
                        dark?Color.argb(112,31,37,34):Color.argb(108,248,243,234),
                        Color.TRANSPARENT
                });
        wash.setBackground(washBg);
        FrameLayout.LayoutParams wlp=new FrameLayout.LayoutParams(dp(258), -1);
        wlp.gravity=Gravity.LEFT;
        hero.addView(wash,wlp);

        LinearLayout heroText=new LinearLayout(this);
        heroText.setOrientation(LinearLayout.VERTICAL);
        heroText.setGravity(Gravity.TOP);
        heroText.setPadding(dp(16),dp(13),dp(4),dp(10));

        int mutedHeroGreen=dark?Color.rgb(72,91,83):Color.rgb(96,119,108);

        boolean animatePhrase=!heroPhraseAnimationPlayed;
        SandPhraseView phraseView=new SandPhraseView(
                this,
                sessionHeroPhrase,
                heroPhraseSizeDp(sessionHeroPhrase,heroH),
                dark?Color.rgb(239,241,238):Color.rgb(27,50,42),
                animatePhrase
        );
        heroPhraseAnimationPlayed=true;
        LinearLayout.LayoutParams phraseLp=
                new LinearLayout.LayoutParams(-1,0,1f);
        phraseLp.setMargins(0,dp(2),0,dp(5));
        heroText.addView(phraseView,phraseLp);

        LinearLayout heroResume=new LinearLayout(this);
        heroResume.setOrientation(LinearLayout.HORIZONTAL);
        heroResume.setGravity(Gravity.CENTER_VERTICAL);
        heroResume.setPadding(dp(8),dp(4),dp(7),dp(4));
        heroResume.setBackground(surfaceBg(
                dark?Color.rgb(43,51,47):Color.rgb(250,246,238),
                dark?Color.rgb(39,47,43):Color.rgb(247,241,231),
                14,
                dark?Color.rgb(57,65,61):Color.rgb(236,230,220)
        ));
        heroResume.setOnClickListener(v->openHomeCardWithSpring(hero,this::continuePrimaryLearning));

        LinearLayout heroResumeLeft=new LinearLayout(this);
        heroResumeLeft.setOrientation(LinearLayout.VERTICAL);
        heroResumeLeft.setGravity(Gravity.CENTER_VERTICAL);

        String heroResumeText=primaryLearningResumeText();
        TextView heroResumeLabel=homeText(
                heroResumeText,
                10.0f,
                dark?Color.rgb(209,216,212):Color.rgb(68,82,76),
                true
        );
        heroResumeLabel.setMaxLines(2);
        heroResumeLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heroResumeLabel.setLineSpacing(0,1.00f);

        LinearLayout.LayoutParams heroLabelLp=
                new LinearLayout.LayoutParams(-1,-2);
        heroLabelLp.setMargins(0,dp(2),0,0);
        heroResumeLeft.addView(
                heroResumeLabel,
                heroLabelLp
        );

        LinearLayout heroProgressRow=new LinearLayout(this);
        heroProgressRow.setOrientation(LinearLayout.HORIZONTAL);
        heroProgressRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams heroBarLp=
                new LinearLayout.LayoutParams(0,dp(4),1);
        heroBarLp.setMargins(0,dp(4),dp(6),0);
        heroProgressRow.addView(
                progressBar(pct,mutedHeroGreen),
                heroBarLp
        );
        TextView heroPct=homeText(
                pct+"%",
                9.4f,
                dark?Color.rgb(184,193,188):Color.rgb(108,105,99),
                false
        );
        heroPct.setGravity(Gravity.CENTER);
        heroProgressRow.addView(
                heroPct,
                new LinearLayout.LayoutParams(dp(32),dp(18))
        );
        heroResumeLeft.addView(
                heroProgressRow,
                new LinearLayout.LayoutParams(-1,-2)
        );

        heroResume.addView(
                heroResumeLeft,
                new LinearLayout.LayoutParams(0,-1,1f)
        );

        TextView continueBtn=homeText(
                "Продолжить ›",
                9.5f,
                Color.WHITE,
                true
        );
        continueBtn.setGravity(Gravity.CENTER);
        continueBtn.setSingleLine(true);
        continueBtn.setTextScaleX(.96f);
        continueBtn.setBackground(surfaceBg(
                dark?Color.rgb(78,96,88):Color.rgb(82,107,96),
                dark?Color.rgb(71,90,82):Color.rgb(74,99,88),
                16,
                0
        ));
        continueBtn.setOnClickListener(v->openHomeCardWithSpring(hero,this::continuePrimaryLearning));
        LinearLayout.LayoutParams continueLp=
                new LinearLayout.LayoutParams(dp(78),dp(30));
        continueLp.setMargins(dp(6),0,0,0);
        heroResume.addView(continueBtn,continueLp);

        LinearLayout.LayoutParams hap=
                new LinearLayout.LayoutParams(dp(214),dp(44));
        heroText.addView(heroResume,hap);

        FrameLayout.LayoutParams htlp=new FrameLayout.LayoutParams(dp(248),-1);
        htlp.gravity=Gravity.LEFT|Gravity.CENTER_VERTICAL;
        hero.addView(heroText,htlp);

        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,dp(heroH));
        hp.setMargins(0,0,0,dp(10));
        page.addView(hero,hp);

        int quizTotal=Math.max(1,lastQuizTotal());
        int quizDone=Math.min(quizTotal,lastQuizAnswered());
        int quizPct=Math.min(100,quizDone*100/quizTotal);
        LinearLayout quizResume=homeSurface(
                dark?Color.rgb(40,47,43):Color.rgb(251,247,240),
                20,8,2
        );
        quizResume.setOrientation(LinearLayout.HORIZONTAL);
        quizResume.setGravity(Gravity.CENTER_VERTICAL);
        quizResume.setPadding(dp(12),dp(6),dp(9),dp(6));
        quizResume.setElevation(0f);
        int quizResumeTone=dark?Color.rgb(40,47,43):Color.rgb(251,247,240);
        int quizResumeEnd=dark
                ?blend(quizResumeTone,Color.BLACK,.03f)
                :blend(quizResumeTone,Color.WHITE,.10f);
        quizResume.setBackground(surfaceBg(
                quizResumeTone,
                quizResumeEnd,
                20,
                0
        ));
        int reviewDue=analytics().reviewNowCount();
        quizResume.setOnClickListener(v->openHomeCardWithSpring(quizResume,
                reviewDue>0?()->renderReviewToday(true):this::continueLastQuiz));

        LinearLayout qrTop=new LinearLayout(this);
        qrTop.setOrientation(LinearLayout.HORIZONTAL);
        qrTop.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout qrText=new LinearLayout(this);
        qrText.setOrientation(LinearLayout.VERTICAL);
        TextView quizResumeTitle=homeText(
                reviewDue>0?"Повторить сегодня · "+reviewDue:"Продолжить викторину",
                14.0f,ink(),true);
        quizResumeTitle.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        quizResumeTitle.setLetterSpacing(-.012f);
        qrText.addView(quizResumeTitle);
        qrText.addView(homeText(reviewDue>0?"Материал по расписанию и ошибки":lastQuizTitle()+" · "+quizDone+" из "+quizTotal,12.0f,muted(),false));
        qrTop.addView(qrText,new LinearLayout.LayoutParams(0,-2,1));
        TextView qrArrow=homeText("›",20,ink(),false);
        qrArrow.setGravity(Gravity.CENTER);
        qrArrow.setBackgroundColor(Color.TRANSPARENT);
        qrTop.addView(qrArrow,new LinearLayout.LayoutParams(dp(34),dp(34)));
        quizResume.addView(qrTop,new LinearLayout.LayoutParams(0,-1,1));

        LinearLayout qrProgress=new LinearLayout(this);
        qrProgress.setOrientation(LinearLayout.VERTICAL);
        qrProgress.setGravity(Gravity.CENTER_VERTICAL);
        TextView qrPct=homeText(quizPct+"%",10.0f,muted(),false);
        qrPct.setGravity(Gravity.CENTER);
        qrProgress.addView(qrPct,new LinearLayout.LayoutParams(dp(38),dp(17)));
        LinearLayout.LayoutParams qrBarLp=new LinearLayout.LayoutParams(dp(38),dp(4));
        qrBarLp.setMargins(0,dp(2),0,0);
        qrProgress.addView(progressBar(quizPct,C_BLUE),qrBarLp);
        LinearLayout.LayoutParams qrpLp=new LinearLayout.LayoutParams(dp(44),-1);
        qrpLp.setMargins(dp(6),0,0,0);
        quizResume.addView(qrProgress,qrpLp);

        LinearLayout.LayoutParams qrLp=new LinearLayout.LayoutParams(-1,dp(54));
        qrLp.setMargins(0,0,0,dp(2));
        installHomeCardRipple(quizResume);
        installHomeCardPressMotion(quizResume);
        page.addView(quizResume,qrLp);

        // Six primary sections. Continue/progress now lives inside the hero.
        int dashboardCard=dark?Color.rgb(40,47,43):Color.rgb(251,247,240);

        LinearLayout row1=new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout f1=homeFeature(
                R.drawable.home_book_mockup,
                "Осознанное\nчтение Аль-Фатихи",
                "Слова и глубокий смысл",
                dashboardCard,()->renderMindHub(true));
        LinearLayout f2=homeFeature(
                R.drawable.home_mihrab_mockup,
                "Тайны молитвы",
                "Действия, слова\nи состояние сердца",
                dashboardCard,()->renderPrayerSecretsHub(true));
        LinearLayout.LayoutParams r1a=new LinearLayout.LayoutParams(0,dp(homeTileHeightDp),1);
        LinearLayout.LayoutParams r1b=new LinearLayout.LayoutParams(0,dp(homeTileHeightDp),1);
        r1b.setMargins(dp(7),0,0,0);
        row1.addView(f1,r1a);
        row1.addView(f2,r1b);
        LinearLayout.LayoutParams row1lp=new LinearLayout.LayoutParams(-1,-2);
        row1lp.setMargins(0,dp(7),0,0);
        page.addView(row1,row1lp);

        LinearLayout row2=new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout f3=homeFeature(
                R.drawable.home_minor_shirk_exact,
                "Малый ширк",
                "Защита единобожия",
                dashboardCard,()->renderMinorShirkHub(true));
        LinearLayout f4=homeFeature(
                R.drawable.home_resume_mockup,
                "Хадисы-кудси",
                "44 достоверных · сахих и хасан",
                dashboardCard,()->renderHadithQudsiHub(true));
        LinearLayout.LayoutParams r2a=new LinearLayout.LayoutParams(0,dp(homeTileHeightDp),1);
        LinearLayout.LayoutParams r2b=new LinearLayout.LayoutParams(0,dp(homeTileHeightDp),1);
        r2b.setMargins(dp(7),0,0,0);
        row2.addView(f3,r2a);
        row2.addView(f4,r2b);
        LinearLayout.LayoutParams row2lp=new LinearLayout.LayoutParams(-1,-2);
        row2lp.setMargins(0,dp(7),0,0);
        page.addView(row2,row2lp);

        LinearLayout row3=new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout f5=homeFeature(
                R.drawable.home_quiz_mockup,
                "Викторины",
                "Проверка понимания",
                dashboardCard,()->renderQuizCenter(true));
        LinearLayout f6=homeFeature(
                R.drawable.home_azkar_mockup,
                "Азкары",
                "Утро и вечер · ат-Тарифи",
                dashboardCard,this::openAzkar);
        LinearLayout.LayoutParams r3a=new LinearLayout.LayoutParams(0,dp(homeTileHeightDp),1);
        LinearLayout.LayoutParams r3b=new LinearLayout.LayoutParams(0,dp(homeTileHeightDp),1);
        r3b.setMargins(dp(7),0,0,0);
        row3.addView(f5,r3a);
        row3.addView(f6,r3b);
        LinearLayout.LayoutParams row3lp=new LinearLayout.LayoutParams(-1,-2);
        row3lp.setMargins(0,dp(7),0,0);
        page.addView(row3,row3lp);
    }

    private LinearLayout homeFeature(
            int iconRes,String title,String sub,int tone,Runnable open){

        int cardTone=tone;
        final boolean medicineTile=title!=null && title.startsWith("Медицина");

        int tilePad=homeTileHeightDp<=128?8:9;
        LinearLayout c=homeSurface(cardTone,20,tilePad,1);
        // Tighten only vertical chrome so two title lines + two subtitle lines
        // never push the last row below the fixed dashboard tile height.
        c.setPadding(dp(tilePad),dp(7),dp(tilePad),dp(7));
        c.setMinimumHeight(dp(homeTileHeightDp));
        // Center a stable-size content region for all six cards. The same
        // minimum text region height keeps icons and title baselines aligned
        // even when headings occupy one or two lines.
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setElevation(0f);

        int featureEnd=dark
                ?blend(cardTone,Color.BLACK,.028f)
                :blend(cardTone,Color.WHITE,.085f);
        int featureStroke=0; // No inner ornamental outline.
        c.setBackground(surfaceBg(cardTone,featureEnd,20,featureStroke));

        // Header row: identical geometry on all six cards.
        // Center icons independently of the trailing chevron.
        FrameLayout top=new FrameLayout(this);

        ImageView badge=new ImageView(this);
        badge.setImageResource(iconRes);
        badge.setScaleType(ImageView.ScaleType.FIT_CENTER);
        badge.setPadding(0,0,0,0);
        badge.setBackgroundColor(Color.TRANSPARENT);
        FrameLayout.LayoutParams badgeLp=new FrameLayout.LayoutParams(
                dp(homeTileIconDp),dp(homeTileIconDp),
                Gravity.CENTER_HORIZONTAL|Gravity.CENTER_VERTICAL);
        top.addView(badge,badgeLp);

        TextView arrow=homeText("›",19.2f,ink(),false);
        arrow.setGravity(Gravity.CENTER);
        arrow.setBackgroundColor(Color.TRANSPARENT);
        arrow.setElevation(0f);

        FrameLayout.LayoutParams arrowLp=new FrameLayout.LayoutParams(
                dp(26),dp(40),Gravity.END|Gravity.CENTER_VERTICAL);
        top.addView(arrow,arrowLp);
        c.addView(top,new LinearLayout.LayoutParams(-1,dp(homeTileIconDp)));

        // A narrow, consistent separation keeps the block visually grouped.
        c.addView(new Space(this),new LinearLayout.LayoutParams(1,dp(2)));

        LinearLayout textBlock=new LinearLayout(this);
        textBlock.setOrientation(LinearLayout.VERTICAL);
        textBlock.setGravity(Gravity.CENTER);
        // Reserve an equal-height region for centered one- and two-line
        // titles and subtitles, keeping each pair close together.
        textBlock.setMinimumHeight(dp(homeTileHeightDp<=128?54:62));

        float titleSp=medicineTile
                ?Math.max(12.2f,homeTileTitleSp-.10f)
                :homeTileTitleSp;
        TextView t=homeText(title,titleSp,ink(),true);
        t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setLetterSpacing(-.012f);

        if(medicineTile && title!=null && title.contains("ﷺ")){
            android.text.SpannableString styledTitle=
                    new android.text.SpannableString(title);
            int salawatStart=title.indexOf("ﷺ");
            styledTitle.setSpan(
                    new android.text.style.RelativeSizeSpan(.56f),
                    salawatStart,
                    salawatStart+1,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
            styledTitle.setSpan(
                    new android.text.style.SuperscriptSpan(),
                    salawatStart,
                    salawatStart+1,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
            t.setText(styledTitle);
        }

        t.setMinLines(1);
        t.setMaxLines(2);
        t.setEllipsize(null);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0,1.00f);
        t.setPadding(0,0,0,0);
        textBlock.addView(t,new LinearLayout.LayoutParams(-1,-2));

        TextView st=homeText(sub,homeTileSubSp,muted(),false);
        st.setMinLines(1);
        st.setMaxLines(2);
        st.setEllipsize(null);
        st.setGravity(Gravity.CENTER);
        st.setLineSpacing(0,1.00f);
        st.setPadding(0,0,0,0);

        LinearLayout.LayoutParams subLp=
                new LinearLayout.LayoutParams(-1,-2);
        subLp.setMargins(0,dp(2),0,0);
        textBlock.addView(st,subLp);

        // A one-line title plus one-line caption sits lower than the adjacent
        // two-line caption. Lift only this text block, not the icon or card.
        if ("Малый ширк".equals(title)) {
            textBlock.setTranslationY(-dp(8));
        }
        c.addView(textBlock,new LinearLayout.LayoutParams(-1,-2));

        c.setOnClickListener(v->openHomeCardWithSpring(c,open));
        installHomeCardRipple(c);
        installHomeCardPressMotion(c);
        return c;
    }

    // --- Малый ширк ---

    private int minorShirkSeenCount(String key){
        return prefs.getStringSet(key,new HashSet<>()).size();
    }

    private void markMinorShirkSeen(String key,int idx){
        HashSet<String> set=new HashSet<>(prefs.getStringSet(key,new HashSet<>()));
        set.add(String.valueOf(idx));
        SharedPreferences.Editor e=prefs.edit().putStringSet(key,set);
        if("minor_shirk_course_seen".equals(key))e.putInt("minor_shirk_last_idx",idx);
        e.apply();
    }

    private void continueMinorShirkCourse(){
        JSONArray a=arr("minor_shirk_course.json");
        if(a.length()==0)return;
        Set<String> seen=prefs.getStringSet("minor_shirk_course_seen",new HashSet<>());
        int last=Math.max(-1,Math.min(a.length()-1,prefs.getInt("minor_shirk_last_idx",-1)));
        for(int step=1;step<=a.length();step++){
            int idx=(last+step+a.length())%a.length();
            if(!seen.contains(String.valueOf(idx))){renderMinorShirkCourse(idx,true);return;}
        }
        renderMinorShirkCourse(Math.max(0,last),true);
    }

    private int minorShirkNextCourseIndex(){
        JSONArray a=arr("minor_shirk_course.json");
        if(a.length()==0)return 0;
        Set<String> seen=prefs.getStringSet(
                "minor_shirk_course_seen",
                new HashSet<>()
        );
        int last=Math.max(
                -1,
                Math.min(
                        a.length()-1,
                        prefs.getInt("minor_shirk_last_idx",-1)
                )
        );
        for(int step=1;step<=a.length();step++){
            int idx=(last+step+a.length())%a.length();
            if(!seen.contains(String.valueOf(idx)))return idx;
        }
        return Math.max(0,last);
    }

    private boolean isMinorShirkBookmarked(String id){
        return prefs.getStringSet(
                "minor_shirk_bookmarks",
                new HashSet<>()
        ).contains(id);
    }

    private int minorShirkBookmarkCount(){
        return prefs.getStringSet(
                "minor_shirk_bookmarks",
                new HashSet<>()
        ).size();
    }

    private void toggleMinorShirkBookmark(String id){
        HashSet<String> set=new HashSet<>(
                prefs.getStringSet(
                        "minor_shirk_bookmarks",
                        new HashSet<>()
                )
        );
        if(!set.add(id))set.remove(id);
        prefs.edit()
                .putStringSet("minor_shirk_bookmarks",set)
                .apply();
    }

    private int minorShirkWrongQuizCount(){
        Set<String> answered=prefs.getStringSet(
                "minor_shirk_quiz_answered",
                new HashSet<>()
        );
        Set<String> correct=prefs.getStringSet(
                "minor_shirk_quiz_correct",
                new HashSet<>()
        );
        int count=0;
        for(String id:answered)if(!correct.contains(id))count++;
        return count;
    }

    private int nextMinorShirkWrongQuizIndex(int after){
        JSONArray a=arr("minor_shirk_quiz.json");
        Set<String> answered=prefs.getStringSet(
                "minor_shirk_quiz_answered",
                new HashSet<>()
        );
        Set<String> correct=prefs.getStringSet(
                "minor_shirk_quiz_correct",
                new HashSet<>()
        );
        if(a.length()==0)return -1;
        for(int step=1;step<=a.length();step++){
            int idx=(after+step+a.length())%a.length();
            String id=String.valueOf(idx);
            if(answered.contains(id)&&!correct.contains(id))return idx;
        }
        return -1;
    }

    private void continueMinorShirkWrongQuiz(){
        int next=nextMinorShirkWrongQuizIndex(-1);
        if(next<0){
            toast("Ошибок для повторения пока нет");
            return;
        }
        prefs.edit()
                .putBoolean("minor_shirk_wrong_mode",true)
                .remove("minor_shirk_topic_mode")
                .apply();
        renderMinorShirkQuiz(next,true);
    }

    private int firstMinorShirkTopicQuizIndex(String topicId){
        JSONArray a=arr("minor_shirk_quiz.json");
        for(int i=0;i<a.length();i++){
            JSONObject q=a.optJSONObject(i);
            if(q!=null&&topicId.equals(q.optString("topic")))return i;
        }
        return -1;
    }

    private int nextMinorShirkTopicQuizIndex(String topicId,int after){
        JSONArray a=arr("minor_shirk_quiz.json");
        for(int i=after+1;i<a.length();i++){
            JSONObject q=a.optJSONObject(i);
            if(q!=null&&topicId.equals(q.optString("topic")))return i;
        }
        return -1;
    }

    private void openMinorShirkTopicCheck(String topicId){
        int idx=firstMinorShirkTopicQuizIndex(topicId);
        if(idx<0){
            toast("Для этой темы проверка пока не найдена");
            return;
        }
        prefs.edit()
                .putBoolean("minor_shirk_wrong_mode",false)
                .putString("minor_shirk_topic_mode",topicId)
                .apply();
        renderMinorShirkQuiz(idx,true);
    }

    private LinearLayout minorShirkHubTile(
            int iconRes,
            String title,
            String sub,
            Runnable open){

        LinearLayout tile=homeSurface(
                dark?Color.rgb(39,45,42):Color.rgb(250,248,243),
                20,
                11,
                1
        );
        tile.setGravity(Gravity.TOP);
        tile.setOnClickListener(v->open.run());

        LinearLayout top=new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        ImageView badge=new ImageView(this);
        badge.setImageResource(iconRes);
        badge.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        badge.setPadding(dp(10),dp(10),dp(10),dp(10));
        badge.setBackground(surfaceBg(
                dark?Color.rgb(49,57,53):Color.rgb(241,242,237),
                dark?Color.rgb(46,53,50):Color.rgb(245,244,239),
                14,
                dark?Color.rgb(66,75,70):Color.rgb(226,226,219)
        ));
        top.addView(
                badge,
                new LinearLayout.LayoutParams(dp(46),dp(46))
        );

        top.addView(
                new Space(this),
                new LinearLayout.LayoutParams(0,1,1)
        );

        TextView arrow=text("›",21,ink(),false);
        arrow.setGravity(Gravity.CENTER);
        arrow.setPadding(0,0,0,0);
        top.addView(
                arrow,
                new LinearLayout.LayoutParams(dp(28),dp(42))
        );
        tile.addView(top,new LinearLayout.LayoutParams(-1,dp(46)));

        Space gap=new Space(this);
        tile.addView(
                gap,
                new LinearLayout.LayoutParams(1,dp(8))
        );

        TextView titleView=text(title,15.8f,ink(),true);
        titleView.setMaxLines(1);
        titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleView.setPadding(0,0,0,0);
        tile.addView(titleView,new LinearLayout.LayoutParams(-1,-2));

        TextView subView=text(sub,11.1f,muted(),false);
        subView.setMaxLines(2);
        subView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        subView.setLineSpacing(0,1.03f);
        subView.setPadding(0,dp(3),0,0);
        tile.addView(subView,new LinearLayout.LayoutParams(-1,-2));

        return tile;
    }

    private LinearLayout minorShirkQuickCard(
            String title,
            String sub,
            String footer,
            Runnable open){

        LinearLayout c=homeSurface(
                dark?Color.rgb(40,47,43):Color.rgb(251,247,240),
                19,
                12,
                1
        );
        c.setOnClickListener(v->open.run());
        c.setGravity(Gravity.TOP);

        TextView h=text(title,16.0f,ink(),true);
        h.setMaxLines(2);
        h.setEllipsize(null);
        h.setPadding(0,0,0,0);
        c.addView(h,new LinearLayout.LayoutParams(-1,-2));

        TextView d=text(sub,11.8f,muted(),false);
        d.setMaxLines(3);
        d.setEllipsize(null);
        d.setPadding(0,dp(5),0,0);
        c.addView(d,new LinearLayout.LayoutParams(-1,-2));

        c.addView(
                new Space(this),
                new LinearLayout.LayoutParams(1,0,1)
        );

        TextView f=text(footer+"  ›",11.3f,minorShirkAccent(),false);
        f.setPadding(0,0,0,0);
        c.addView(f,new LinearLayout.LayoutParams(-1,-2));

        return c;
    }

    private void addMinorShirkTwoColumnRow(
            LinearLayout left,
            LinearLayout right,
            int heightDp,
            int topMarginDp){

        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout.LayoutParams l=
                new LinearLayout.LayoutParams(0,dp(heightDp),1);
        LinearLayout.LayoutParams rr=
                new LinearLayout.LayoutParams(0,dp(heightDp),1);
        rr.setMargins(dp(7),0,0,0);

        row.addView(left,l);
        row.addView(right,rr);

        LinearLayout.LayoutParams rowLp=
                new LinearLayout.LayoutParams(-1,dp(heightDp));
        rowLp.setMargins(0,dp(topMarginDp),0,0);
        page.addView(row,rowLp);
    }

    private String minorShirkCourseShareText(JSONObject o){
        StringBuilder b=new StringBuilder();
        b.append(o.optString("title"));

        String shortText=o.optString("short");
        if(!shortText.isEmpty())
            b.append("\n\nКоротко:\n").append(shortText);

        String understand=o.optString("understand");
        if(!understand.isEmpty())
            b.append("\n\nКак понять:\n").append(understand);

        String element=o.optString("element");
        if(!element.isEmpty())
            b.append("\n\nГде элемент малого ширка:\n")
             .append(element);

        String boundary=o.optString("boundary");
        if(!boundary.isEmpty())
            b.append("\n\nТонкая граница:\n")
             .append(boundary);

        String example=o.optString("example");
        if(!example.isEmpty())
            b.append("\n\nПример:\n").append(example);

        String deep=o.optString("deep");
        if(!deep.isEmpty())
            b.append("\n\nГлубже:\n").append(deep);

        JSONArray sources=o.optJSONArray("sources");
        if(sources!=null&&sources.length()>0){
            b.append("\n\nИсточники:");
            for(int i=0;i<sources.length();i++)
                b.append("\n• ").append(sources.optString(i));
        }
        return b.toString().trim();
    }

    private String minorShirkDailyShareText(JSONObject o){
        StringBuilder b=new StringBuilder();
        b.append(o.optString("title"));

        String caseText=o.optString("case");
        if(!caseText.isEmpty())
            b.append("\n\nСитуация:\n").append(caseText);

        String verdict=o.optString("verdict");
        if(!verdict.isEmpty())
            b.append("\n\nИтог:\n").append(verdict);

        String inner=o.optString("inner");
        if(!inner.isEmpty())
            b.append("\n\nЧто происходит в сердце:\n")
             .append(inner);

        String element=o.optString("element");
        if(!element.isEmpty())
            b.append("\n\nГде элемент малого ширка:\n")
             .append(element);

        String boundary=o.optString("boundary");
        if(!boundary.isEmpty())
            b.append("\n\nТонкая граница:\n")
             .append(boundary);

        String correct=o.optString("correct");
        if(!correct.isEmpty())
            b.append("\n\nПравильное состояние сердца:\n")
             .append(correct);

        String source=o.optString("source");
        if(!source.isEmpty())
            b.append("\n\nИсточник и основание:\n")
             .append(source);

        return b.toString().trim();
    }

    private LinearLayout minorShirkDetailActions(
            String saveId,
            String content){

        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        Button save=tinyAction(
                isMinorShirkBookmarked(saveId)
                        ?"★ Сохранено"
                        :"☆ Сохранить"
        );
        save.setOnClickListener(v->{
            toggleMinorShirkBookmark(saveId);
            save.setText(
                    isMinorShirkBookmarked(saveId)
                            ?"★ Сохранено"
                            :"☆ Сохранить"
            );
        });

        Button copy=tinyAction("⧉ Копировать");
        copy.setOnClickListener(v->copyContent(content));

        Button share=tinyAction("↗ Поделиться");
        share.setOnClickListener(v->shareContent(content));

        addActionCell(row,save,true);
        addActionCell(row,copy,false);
        addActionCell(row,share,false);

        return row;
    }

    private void renderMinorShirkIntro(boolean push){
        clear("minorShirkIntro","",push);
        currentSection="minorShirk";
        appTop();

        JSONArray data=arr("minor_shirk_intro.json");
        JSONObject o=data.optJSONObject(0);
        if(o==null){
            renderMinorShirkHub(false);
            return;
        }
        prefs.edit().putBoolean("minor_shirk_intro_seen",true).apply();

        header(o.optString("title"),o.optString("subtitle"));
        sectionCard(
                "Зачем этот раздел",
                o.optString("lead"),
                minorShirkSoft(),
                minorShirkAccent()
        );

        JSONArray sections=o.optJSONArray("sections");
        if(sections!=null){
            for(int i=0;i<sections.length();i++){
                JSONArray row=sections.optJSONArray(i);
                if(row==null)continue;
                int tone=i%3;
                sectionCard(
                        row.optString(0),
                        row.optString(1),
                        tone==0?panel():tone==1?blueSoft():sandSoft(),
                        tone==0?minorShirkAccent():tone==1?C_BLUE:Color.rgb(145,104,42)
                );
            }
        }

        JSONArray roadmap=o.optJSONArray("roadmap");
        if(roadmap!=null&&roadmap.length()>0){
            LinearLayout card=card(panel());
            card.addView(kicker("КАК ПРОХОДИТЬ РАЗДЕЛ",minorShirkAccent()));
            for(int i=0;i<roadmap.length();i++){
                card.addView(text(
                        (i+1)+". "+roadmap.optString(i),
                        13.5f,
                        ink(),
                        false
                ));
            }
        }

        JSONArray sources=o.optJSONArray("sources");
        if(sources!=null&&sources.length()>0){
            LinearLayout card=card(panel());
            card.addView(kicker("ОСНОВАНИЯ И ИСТОЧНИКИ",C_BLUE));
            for(int i=0;i<sources.length();i++){
                card.addView(text(
                        "• "+sources.optString(i),
                        12.8f,
                        muted(),
                        false
                ));
            }
        }

        Button start=action("Перейти к курсу →",minorShirkAccent());
        start.setOnClickListener(v->renderMinorShirkCourseList(true));
        page.addView(start);
    }

    private void renderMinorShirkHub(boolean push){
        clearActiveFlow();
        clear("minorShirkHub","",push);
        currentSection="minorShirk";
        appTop();

        JSONArray course=arr("minor_shirk_course.json");
        JSONArray daily=arr("minor_shirk_daily.json");
        JSONArray quiz=arr("minor_shirk_quiz.json");

        header(
                "Защита единобожия",
                "Малый ширк и деяния сердца: как грехи ослабляют таухид, как страсть порабощает сердце и где начинается специальный хукм малого ширка."
        );

        boolean introSeen=prefs.getBoolean("minor_shirk_intro_seen",false);
        LinearLayout introCard=homeSurface(
                dark?Color.rgb(43,49,46):Color.rgb(248,246,240),
                20,
                13,
                1
        );
        introCard.setOrientation(LinearLayout.HORIZONTAL);
        introCard.setGravity(Gravity.CENTER_VERTICAL);
        introCard.setOnClickListener(v->renderMinorShirkIntro(true));

        LinearLayout introText=new LinearLayout(this);
        introText.setOrientation(LinearLayout.VERTICAL);
        TextView introTitle=text(
                introSeen?"Предисловие · прочитано":"Сначала прочитайте предисловие",
                15.6f,
                ink(),
                true
        );
        introTitle.setPadding(0,0,0,0);
        introText.addView(introTitle);
        TextView introSub=text(
                "Почему все грехи ослабляют таухид и где начинается специальный хукм малого ширка.",
                11.8f,
                muted(),
                false
        );
        introSub.setPadding(0,dp(3),0,0);
        introText.addView(introSub);
        introCard.addView(introText,new LinearLayout.LayoutParams(0,-2,1));
        TextView introArrow=text("›",24,minorShirkAccent(),false);
        introArrow.setGravity(Gravity.CENTER);
        introArrow.setPadding(0,0,0,0);
        introCard.addView(introArrow,new LinearLayout.LayoutParams(dp(34),dp(46)));

        LinearLayout.LayoutParams introLp=
                new LinearLayout.LayoutParams(-1,-2);
        introLp.setMargins(0,dp(2),0,dp(8));
        page.addView(introCard,introLp);

        int courseSeen=minorShirkSeenCount(
                "minor_shirk_course_seen"
        );
        int courseTotal=Math.max(1,course.length());
        int courseLeft=Math.max(0,courseTotal-courseSeen);
        int coursePct=Math.min(
                100,
                courseSeen*100/courseTotal
        );
        int nextIndex=minorShirkNextCourseIndex();
        JSONObject nextTopic=course.optJSONObject(nextIndex);

        LinearLayout resume=homeSurface(
                dark?Color.rgb(42,48,45):Color.rgb(242,243,238),
                22,
                14,
                2
        );
        LinearLayout.LayoutParams resumeLp=
                new LinearLayout.LayoutParams(-1,dp(208));
        resumeLp.setMargins(0,dp(4),0,dp(8));
        page.addView(resume,resumeLp);

        TextView resumeTag=kicker(
                "ПРОДОЛЖИТЬ ИЗУЧЕНИЕ",
                minorShirkAccent()
        );
        resume.addView(
                resumeTag,
                new LinearLayout.LayoutParams(-2,-2)
        );

        TextView resumeTitle=text(
                !introSeen
                        ?"Сначала: предисловие"
                        :courseSeen==0
                                ?"Начать курс"
                                :"Продолжить: "+
                                  shortText(
                                          nextTopic==null
                                                  ?"следующая тема"
                                                  :nextTopic.optString("title"),
                                          58
                                  ),
                18.2f,
                ink(),
                true
        );
        resumeTitle.setMaxLines(2);
        resumeTitle.setEllipsize(null);
        resumeTitle.setPadding(0,dp(7),0,0);
        resume.addView(
                resumeTitle,
                new LinearLayout.LayoutParams(-1,-2)
        );

        TextView status=text(
                "Пройдено "+courseSeen+" из "+courseTotal+
                " · осталось "+courseLeft,
                12.4f,
                muted(),
                false
        );
        status.setPadding(0,dp(4),0,0);
        resume.addView(status);

        LinearLayout.LayoutParams progressLp=
                new LinearLayout.LayoutParams(-1,dp(6));
        progressLp.setMargins(0,dp(7),0,0);
        resume.addView(
                progressBar(coursePct,minorShirkAccent()),
                progressLp
        );

        Button continueButton=action(
                !introSeen
                        ?"Открыть предисловие →"
                        :courseLeft==0
                                ?"Повторить курс"
                                :"Продолжить →",
                minorShirkAccent()
        );
        continueButton.setTextSize(sz(14.2f));
        continueButton.setOnClickListener(
                v->{if(!introSeen)renderMinorShirkIntro(true);else continueMinorShirkCourse();}
        );
        resume.addView(continueButton);
        resume.setOnClickListener(
                v->{if(!introSeen)renderMinorShirkIntro(true);else continueMinorShirkCourse();}
        );

        LinearLayout searchCard=homeSurface(
                dark?Color.rgb(40,47,43):Color.rgb(251,247,240),
                18,
                12,
                1
        );
        searchCard.setOrientation(LinearLayout.HORIZONTAL);
        searchCard.setGravity(Gravity.CENTER_VERTICAL);
        searchCard.setOnClickListener(
                v->renderMinorShirkSearch(true)
        );

        TextView searchIcon=text("⌕",24,ink(),false);
        searchIcon.setGravity(Gravity.CENTER);
        searchIcon.setPadding(0,0,0,0);
        searchCard.addView(
                searchIcon,
                new LinearLayout.LayoutParams(dp(38),dp(38))
        );

        TextView searchText=text(
                "Поиск по всему разделу",
                15.0f,
                ink(),
                false
        );
        searchText.setPadding(dp(4),0,0,0);
        searchCard.addView(
                searchText,
                new LinearLayout.LayoutParams(0,-2,1)
        );

        TextView searchArrow=text("›",23,ink(),false);
        searchArrow.setGravity(Gravity.CENTER);
        searchArrow.setPadding(0,0,0,0);
        searchCard.addView(
                searchArrow,
                new LinearLayout.LayoutParams(dp(34),dp(38))
        );

        LinearLayout.LayoutParams searchLp=
                new LinearLayout.LayoutParams(-1,dp(58));
        searchLp.setMargins(0,0,0,dp(7));
        page.addView(searchCard,searchLp);

        LinearLayout courseTile=minorShirkHubTile(
                R.drawable.ic_minor_course_modern,
                "Читать курс",
                course.length()+" тем · основы, границы и тонкости",
                ()->renderMinorShirkCourseList(true)
        );
        LinearLayout dailyTile=minorShirkHubTile(
                R.drawable.ic_minor_cases_modern,
                "Ситуации",
                daily.length()+" ситуаций · сердце, причины и опасная грань",
                ()->renderMinorShirkDailyList(true)
        );
        addMinorShirkTwoColumnRow(
                courseTile,
                dailyTile,
                136,
                0
        );

        LinearLayout quizTile=minorShirkHubTile(
                R.drawable.ic_minor_check_modern,
                "Проверка",
                quiz.length()+" сложных вопросов · продвинутый уровень",
                this::continueMinorShirkQuiz
        );
        LinearLayout savedTile=minorShirkHubTile(
                R.drawable.ic_minor_bookmark_modern,
                "Закладки",
                minorShirkBookmarkCount()+" сохранено · важные темы и ситуации",
                ()->renderMinorShirkSaved(true)
        );
        addMinorShirkTwoColumnRow(
                quizTile,
                savedTile,
                136,
                7
        );

        int trainerSeen=minorShirkSeenCount("minor_shirk_trainer_seen");
        LinearLayout trainerTile=minorShirkHubTile(
                R.drawable.ic_minor_cases_modern,
                "Тренажёр",
                trainerSeen+" из "+daily.length()+" ситуаций · сначала разбор, потом ответ",
                ()->renderMinorShirkTrainer(
                        Math.min(
                                Math.max(0,prefs.getInt("minor_shirk_trainer_idx",0)),
                                Math.max(0,daily.length()-1)
                        ),
                        true
                )
        );
        int wrongCount=minorShirkWrongQuizCount();
        LinearLayout wrongTile=minorShirkHubTile(
                R.drawable.ic_tool_repeat_modern,
                "Ошибки",
                wrongCount==0
                        ?"Нет ошибок · появятся после проверки"
                        :wrongCount+" вопросов · повторить слабые места",
                this::continueMinorShirkWrongQuiz
        );
        addMinorShirkTwoColumnRow(
                trainerTile,
                wrongTile,
                142,
                7
        );

        LinearLayout quickHead=new LinearLayout(this);
        quickHead.setOrientation(LinearLayout.HORIZONTAL);
        quickHead.setGravity(Gravity.CENTER_VERTICAL);

        TextView quickTitle=text(
                "Быстрые подборки",
                18.8f,
                ink(),
                true
        );
        quickTitle.setPadding(0,0,0,0);
        quickHead.addView(
                quickTitle,
                new LinearLayout.LayoutParams(0,dp(34),1)
        );

        TextView all=text("Все",12.6f,minorShirkAccent(),false);
        all.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
        all.setPadding(dp(8),0,0,0);
        all.setOnClickListener(
                v->renderMinorShirkCourseList(true)
        );
        quickHead.addView(
                all,
                new LinearLayout.LayoutParams(dp(54),dp(34))
        );

        LinearLayout.LayoutParams quickHeadLp=
                new LinearLayout.LayoutParams(-1,dp(34));
        quickHeadLp.setMargins(0,dp(18),0,dp(5));
        page.addView(quickHead,quickHeadLp);

        LinearLayout q1=minorShirkQuickCard(
                "Упование и причины",
                "Лекарства, деньги, люди и средства.",
                "Подборка",
                ()->renderMinorShirkCollection("causes",true)
        );
        LinearLayout q2=minorShirkQuickCard(
                "Рия и намерение",
                "Показуха, похвала и скрытая цель.",
                "Подборка",
                ()->renderMinorShirkCollection("riya",true)
        );
        addMinorShirkTwoColumnRow(q1,q2,144,0);

        LinearLayout q3=minorShirkQuickCard(
                "Страх и надежда",
                "Что сердце ждёт от созданного.",
                "Подборка",
                ()->renderMinorShirkCollection("heart",true)
        );
        LinearLayout q4=minorShirkQuickCard(
                "Кадар и «если бы»",
                "Недовольство, время и потерянное.",
                "Подборка",
                ()->renderMinorShirkCollection("qadar",true)
        );
        addMinorShirkTwoColumnRow(q3,q4,144,7);

        LinearLayout q5=minorShirkQuickCard(
                "Слова и клятвы",
                "Клятвы, «Аллах и ты», благодарность и приписывание результата.",
                "Подборка",
                ()->renderMinorShirkCollection("words",true)
        );
        LinearLayout q6=minorShirkQuickCard(
                "Суеверия и ложные причины",
                "Амулеты, гороскопы, приметы, счастливые числа и знаки.",
                "Подборка",
                ()->renderMinorShirkCollection("omens",true)
        );
        addMinorShirkTwoColumnRow(q5,q6,154,7);

        TextView moreTitle=text(
                "Продолжить изучение",
                18.8f,
                ink(),
                true
        );
        moreTitle.setPadding(0,0,0,0);
        LinearLayout.LayoutParams moreTitleLp=
                new LinearLayout.LayoutParams(-1,dp(34));
        moreTitleLp.setMargins(0,dp(18),0,dp(7));
        page.addView(moreTitle,moreTitleLp);

        HorizontalScrollView chipsScroll=
                new HorizontalScrollView(this);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        chipsScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

        LinearLayout chips=new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0,0,dp(6),0);

        String[] labels={
                "Предисловие",
                "Справочник",
                "Тонкие границы",
                "Реальные ситуации",
                "Мои закладки"
        };
        Runnable[] opens={
                ()->renderMinorShirkIntro(true),
                ()->renderMinorShirkGlossary(true),
                ()->renderMinorShirkCollection("boundaries",true),
                ()->renderMinorShirkDailyList(true),
                ()->renderMinorShirkSaved(true)
        };

        for(int i=0;i<labels.length;i++){
            Button chip=outline(labels[i]);
            chip.setTextSize(sz(12.2f));
            chip.setSingleLine(true);
            final Runnable open=opens[i];
            chip.setOnClickListener(v->open.run());

            LinearLayout.LayoutParams chipLp=
                    new LinearLayout.LayoutParams(-2,dp(44));
            if(i>0)chipLp.setMargins(dp(7),0,0,0);
            chips.addView(chip,chipLp);
        }

        chipsScroll.addView(
                chips,
                new HorizontalScrollView.LayoutParams(-2,dp(44))
        );

        LinearLayout.LayoutParams chipsLp=
                new LinearLayout.LayoutParams(-1,dp(44));
        chipsLp.setMargins(0,0,0,dp(12));
        page.addView(chipsScroll,chipsLp);
    }

    private boolean minorShirkMatches(
            JSONObject o,
            boolean daily,
            String[] keywords){

        StringBuilder b=new StringBuilder();
        b.append(o.optString("title")).append(' ');
        if(daily){
            b.append(o.optString("case")).append(' ')
             .append(o.optString("verdict")).append(' ')
             .append(o.optString("inner")).append(' ')
             .append(o.optString("element")).append(' ')
             .append(o.optString("boundary")).append(' ')
             .append(o.optString("correct"));
        }else{
            b.append(o.optString("short")).append(' ')
             .append(o.optString("understand")).append(' ')
             .append(o.optString("element")).append(' ')
             .append(o.optString("boundary")).append(' ')
             .append(o.optString("example")).append(' ')
             .append(o.optString("deep"));
        }

        String hay=b.toString().toLowerCase(Locale.ROOT);
        for(String keyword:keywords){
            if(hay.contains(keyword.toLowerCase(Locale.ROOT)))
                return true;
        }
        return false;
    }

    private String[] minorShirkCollectionKeywords(String key){
        switch(key){
            case "causes":
                return new String[]{
                        "причин","лекар","деньг","долг",
                        "средств","амулет","помощ"
                };
            case "riya":
                return new String[]{
                        "рия","показух","похвал",
                        "намерен","сум‘а","людей"
                };
            case "heart":
                return new String[]{
                        "страх","надежд","упован",
                        "сердц","человек"
                };
            case "qadar":
                return new String[]{
                        "кадар","предопредел","если бы",
                        "время","недоволь","потер"
                };
            case "words":
                return new String[]{
                        "клятв","аллах и","аллах, затем",
                        "слова","благодар","приписыв","воля"
                };
            case "omens":
                return new String[]{
                        "амулет","суевер","примет","гороскоп",
                        "звезд","зодиак","счастлив","тийар","ложн"
                };
            case "boundaries":
            default:
                return new String[]{
                        "границ","тонк","не является",
                        "не становится","отлич"
                };
        }
    }

    private String minorShirkCollectionTitle(String key){
        switch(key){
            case "causes": return "Упование и причины";
            case "riya": return "Рия и намерение";
            case "heart": return "Страх и надежда";
            case "qadar": return "Кадар и «если бы»";
            case "words": return "Слова и клятвы";
            case "omens": return "Суеверия и ложные причины";
            default: return "Тонкие границы";
        }
    }

    private void renderMinorShirkCollection(
            String key,
            boolean push){

        clear(
                "minorShirkCollection",
                key,
                push
        );
        currentSection="minorShirk";
        appTop();

        header(
                minorShirkCollectionTitle(key),
                "Подборка материалов из курса и повседневных ситуаций."
        );

        String[] keywords=
                minorShirkCollectionKeywords(key);
        JSONArray course=arr("minor_shirk_course.json");
        JSONArray daily=arr("minor_shirk_daily.json");

        int added=0;

        for(int i=0;i<course.length();i++){
            JSONObject o=course.optJSONObject(i);
            if(o==null||!minorShirkMatches(
                    o,
                    false,
                    keywords
            ))continue;

            final int idx=i;
            LinearLayout c=card(panel());
            c.addView(kicker("ТЕМА "+(i+1),minorShirkAccent()));

            TextView h=text(
                    o.optString("title"),
                    17.2f,
                    ink(),
                    true
            );
            h.setMaxLines(3);
            h.setEllipsize(null);
            c.addView(h);

            c.addView(text(
                    o.optString("short"),
                    12.8f,
                    muted(),
                    false
            ));
            c.setOnClickListener(
                    v->renderMinorShirkCourse(idx,true)
            );
            added++;
        }

        for(int i=0;i<daily.length();i++){
            JSONObject o=daily.optJSONObject(i);
            if(o==null||!minorShirkMatches(
                    o,
                    true,
                    keywords
            ))continue;

            final int idx=i;
            LinearLayout c=card(
                    dark?Color.rgb(42,49,46):blueSoft()
            );
            c.addView(kicker("СИТУАЦИЯ "+(i+1),C_BLUE));

            TextView h=text(
                    o.optString("title"),
                    17.2f,
                    ink(),
                    true
            );
            h.setMaxLines(3);
            h.setEllipsize(null);
            c.addView(h);

            c.addView(text(
                    shortText(o.optString("case"),145),
                    12.8f,
                    muted(),
                    false
            ));
            c.setOnClickListener(
                    v->renderMinorShirkDaily(idx,true)
            );
            added++;
        }

        if(added==0){
            LinearLayout empty=card(panel());
            empty.addView(text(
                    "В этой подборке пока нет материалов.",
                    14.2f,
                    muted(),
                    false
            ));
        }
    }

    private void populateMinorShirkSearchResults(
            LinearLayout results,
            String query){

        results.removeAllViews();
        String q=query==null
                ?""
                :query.trim().toLowerCase(Locale.ROOT);

        if(q.length()<2){
            TextView hint=text(
                    "Введите хотя бы 2 буквы. Поиск идёт по темам курса и реальным ситуациям.",
                    13.0f,
                    muted(),
                    false
            );
            hint.setPadding(0,dp(10),0,dp(8));
            results.addView(hint);
            return;
        }

        JSONArray course=arr("minor_shirk_course.json");
        JSONArray daily=arr("minor_shirk_daily.json");
        int count=0;

        for(int i=0;i<course.length();i++){
            JSONObject o=course.optJSONObject(i);
            if(o==null)continue;

            String hay=(
                    o.optString("title")+" "+
                    o.optString("short")+" "+
                    o.optString("understand")+" "+
                    o.optString("element")+" "+
                    o.optString("boundary")
            ).toLowerCase(Locale.ROOT);

            if(!hay.contains(q))continue;

            final int idx=i;
            LinearLayout c=homeSurface(
                    dark?Color.rgb(40,47,43):Color.rgb(251,247,240),
                    18,
                    12,
                    1
            );
            c.addView(kicker("КУРС",minorShirkAccent()));

            TextView h=text(
                    o.optString("title"),
                    16.4f,
                    ink(),
                    true
            );
            h.setMaxLines(3);
            h.setEllipsize(null);
            c.addView(h);

            TextView d=text(
                    shortText(o.optString("short"),130),
                    12.5f,
                    muted(),
                    false
            );
            c.addView(d);

            c.setOnClickListener(
                    v->renderMinorShirkCourse(idx,true)
            );

            LinearLayout.LayoutParams lp=
                    new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,dp(5),0,dp(5));
            results.addView(c,lp);
            count++;
        }

        for(int i=0;i<daily.length();i++){
            JSONObject o=daily.optJSONObject(i);
            if(o==null)continue;

            String hay=(
                    o.optString("title")+" "+
                    o.optString("case")+" "+
                    o.optString("verdict")+" "+
                    o.optString("inner")+" "+
                    o.optString("boundary")+" "+
                    o.optString("correct")
            ).toLowerCase(Locale.ROOT);

            if(!hay.contains(q))continue;

            final int idx=i;
            LinearLayout c=homeSurface(
                    dark?Color.rgb(42,49,46):Color.rgb(247,249,248),
                    18,
                    12,
                    1
            );
            c.addView(kicker("СИТУАЦИЯ",C_BLUE));

            TextView h=text(
                    o.optString("title"),
                    16.4f,
                    ink(),
                    true
            );
            h.setMaxLines(3);
            h.setEllipsize(null);
            c.addView(h);

            TextView d=text(
                    shortText(o.optString("case"),130),
                    12.5f,
                    muted(),
                    false
            );
            c.addView(d);

            c.setOnClickListener(
                    v->renderMinorShirkDaily(idx,true)
            );

            LinearLayout.LayoutParams lp=
                    new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,dp(5),0,dp(5));
            results.addView(c,lp);
            count++;
        }

        if(count==0){
            TextView empty=text(
                    "Ничего не найдено.",
                    13.2f,
                    muted(),
                    false
            );
            empty.setPadding(0,dp(14),0,dp(10));
            results.addView(empty);
        }
    }

    private void renderMinorShirkSearch(boolean push){
        clear(
                "minorShirkSearch",
                "",
                push
        );
        currentSection="minorShirk";
        appTop();

        header(
                "Поиск",
                "Поиск по курсу, тонким границам и реальным ситуациям."
        );

        EditText input=new EditText(this);
        input.setHint("Например: лекарство, рия, страх…");
        input.setSingleLine(true);
        input.setTextSize(sz(14.2f));
        input.setTextColor(ink());
        input.setHintTextColor(muted());
        input.setPadding(dp(14),0,dp(14),0);
        input.setBackground(surfaceBg(
                dark?Color.rgb(43,50,46):Color.rgb(251,249,244),
                dark?Color.rgb(39,46,42):Color.rgb(247,244,237),
                18,
                line()
        ));

        LinearLayout.LayoutParams inputLp=
                new LinearLayout.LayoutParams(-1,dp(56));
        inputLp.setMargins(0,0,0,dp(6));
        page.addView(input,inputLp);

        LinearLayout results=new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        page.addView(
                results,
                new LinearLayout.LayoutParams(-1,-2)
        );

        populateMinorShirkSearchResults(results,"");

        input.addTextChangedListener(
                new android.text.TextWatcher(){
                    @Override public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after){}

                    @Override public void onTextChanged(
                            CharSequence value,
                            int start,
                            int before,
                            int count){
                        populateMinorShirkSearchResults(
                                results,
                                value==null?"":value.toString()
                        );
                    }

                    @Override public void afterTextChanged(
                            android.text.Editable e){}
                }
        );
    }

    private void renderMinorShirkSaved(boolean push){
        clear(
                "minorShirkSaved",
                "",
                push
        );
        currentSection="minorShirk";
        appTop();

        header(
                "Закладки",
                "Сохранённые темы курса и реальные ситуации."
        );

        Set<String> saved=prefs.getStringSet(
                "minor_shirk_bookmarks",
                new HashSet<>()
        );
        if(saved.isEmpty()){
            LinearLayout empty=card(panel());
            empty.addView(text(
                    "Пока ничего не сохранено.",
                    16.0f,
                    ink(),
                    true
            ));
            empty.addView(text(
                    "Откройте тему или ситуацию и нажмите «Сохранить».",
                    13.0f,
                    muted(),
                    false
            ));
            return;
        }

        JSONArray course=arr("minor_shirk_course.json");
        JSONArray daily=arr("minor_shirk_daily.json");

        ArrayList<String> savedIds=
                new ArrayList<>(saved);
        Collections.sort(savedIds);

        for(String id:savedIds){
            if(id.startsWith("course:")){
                int idx=parseInt(id.substring(7));
                JSONObject o=course.optJSONObject(idx);
                if(o==null)continue;

                LinearLayout c=card(panel());
                c.addView(kicker("КУРС",minorShirkAccent()));
                c.addView(text(
                        o.optString("title"),
                        16.8f,
                        ink(),
                        true
                ));
                final int openIdx=idx;
                c.setOnClickListener(
                        v->renderMinorShirkCourse(
                                openIdx,
                                true
                        )
                );
            }else if(id.startsWith("daily:")){
                int idx=parseInt(id.substring(6));
                JSONObject o=daily.optJSONObject(idx);
                if(o==null)continue;

                LinearLayout c=card(blueSoft());
                c.addView(kicker("СИТУАЦИЯ",C_BLUE));
                c.addView(text(
                        o.optString("title"),
                        16.8f,
                        ink(),
                        true
                ));
                final int openIdx=idx;
                c.setOnClickListener(
                        v->renderMinorShirkDaily(
                                openIdx,
                                true
                        )
                );
            }
        }
    }

    private void renderMinorShirkCourseList(boolean push){
        clear("minorShirkCourseList","",push);currentSection="minorShirk";appTop();
        JSONArray a=arr("minor_shirk_course.json");
        header("Малый ширк · курс",a.length()+" тем: определения, словесный ширк, рия, причины, суеверия, современные ситуации и точные границы.");
        Set<String> seen=prefs.getStringSet("minor_shirk_course_seen",new HashSet<>());
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);if(o==null)continue;final int idx=i;
            LinearLayout c=card(i%3==0?minorShirkSoft():i%3==1?blueSoft():sandSoft());
            c.addView(kicker(String.format(Locale.ROOT,"%02d",i+1),i%3==0?minorShirkAccent():i%3==1?C_BLUE:Color.rgb(145,104,42)));
            c.addView(text(o.optString("title"),18.2f,ink(),true));
            c.addView(text(o.optString("short"),13.2f,muted(),false));
            if(seen.contains(String.valueOf(i)))c.addView(text("✓ Пройдено",11.8f,C_GOOD,true));
            c.setOnClickListener(v->renderMinorShirkCourse(idx,true));
        }
    }

    private void renderMinorShirkCourse(int idx,boolean push){
        JSONArray a=arr("minor_shirk_course.json");if(a.length()==0)return;
        if(idx<0||idx>=a.length())idx=0;
        clear("minorShirkCourse",String.valueOf(idx),push);currentSection="minorShirk";appTop();
        final int currentIdx=idx;
        JSONObject o=a.optJSONObject(idx);if(o==null)return;
        markMinorShirkSeen("minor_shirk_course_seen",idx);

        header(o.optString("title"),"Тема "+(idx+1)+" из "+a.length());
        sectionCard("Коротко",o.optString("short"),minorShirkSoft(),minorShirkAccent());

        JSONArray terms=o.optJSONArray("terms");
        if(terms!=null&&terms.length()>0){
            LinearLayout tc=card(panel());tc.addView(kicker("ТЕРМИНЫ",C_BLUE));
            for(int i=0;i<terms.length();i++){
                JSONArray t=terms.optJSONArray(i);if(t==null)continue;
                tc.addView(text(t.optString(0),14.5f,ink(),true));
                TextView meaning=text(t.optString(1),13.4f,muted(),false);
                meaning.setPadding(0,0,0,dp(7));
                tc.addView(meaning);
            }
        }

        sectionCard("Как понять",o.optString("understand"),blueSoft(),C_BLUE);
        sectionCard("Связь с таухидом и малым ширком",o.optString("element"),sandSoft(),Color.rgb(145,104,42));
        sectionCard("Тонкая граница",o.optString("boundary"),lavSoft(),Color.rgb(112,96,134));
        sectionCard("Пример",o.optString("example"),panel(),minorShirkAccent());
        sectionCard("Глубже",o.optString("deep"),minorShirkSoft(),minorShirkAccent());

        JSONArray src=o.optJSONArray("sources");
        if(src!=null){
            LinearLayout sc=card(panel());sc.addView(kicker("ИСТОЧНИКИ",C_BLUE));
            for(int i=0;i<src.length();i++)sc.addView(text("• "+src.optString(i),12.8f,muted(),false));
        }

        LinearLayout courseActions=minorShirkDetailActions(
                "course:"+idx,
                minorShirkCourseShareText(o)
        );
        LinearLayout.LayoutParams courseActionsLp=
                new LinearLayout.LayoutParams(-1,dp(46));
        courseActionsLp.setMargins(0,dp(5),0,dp(9));
        page.addView(courseActions,courseActionsLp);

        final String topicId=o.optString("id");
        if(firstMinorShirkTopicQuizIndex(topicId)>=0){
            Button topicCheck=outline("Проверить тему · 2 вопроса");
            topicCheck.setOnClickListener(v->openMinorShirkTopicCheck(topicId));
            LinearLayout.LayoutParams checkLp=
                    new LinearLayout.LayoutParams(-1,dp(50));
            checkLp.setMargins(0,0,0,dp(9));
            page.addView(topicCheck,checkLp);
        }

        LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);
        Button prev=outline("← Предыдущая");prev.setEnabled(idx>0);prev.setAlpha(idx>0?1f:.45f);
        if(idx>0){final int p=idx-1;prev.setOnClickListener(v->renderMinorShirkCourse(p,true));}
        Button next=action(idx==a.length()-1?"К содержанию":"Следующая →",minorShirkAccent());
        next.setOnClickListener(v->{if(currentIdx+1<a.length())renderMinorShirkCourse(currentIdx+1,true);else renderMinorShirkCourseList(true);});
        nav.addView(prev,new LinearLayout.LayoutParams(0,dp(52),1));
        LinearLayout.LayoutParams nlp=new LinearLayout.LayoutParams(0,dp(52),1);nlp.setMargins(dp(7),0,0,0);nav.addView(next,nlp);
        page.addView(nav);
    }

    private void renderMinorShirkDailyList(boolean push){
        clear("minorShirkDailyList","",push);currentSection="minorShirk";appTop();
        JSONArray a=arr("minor_shirk_daily.json");
        header("Повседневные ситуации",a.length()+" реальных ситуаций · ситуация → сердце → точная граница → правильное состояние.");
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);if(o==null)continue;final int idx=i;
            LinearLayout c=card(i%2==0?blueSoft():panel());
            c.addView(kicker(String.format(Locale.ROOT,"%02d",i+1),i%2==0?C_BLUE:minorShirkAccent()));
            c.addView(text(o.optString("title"),17.8f,ink(),true));
            c.addView(text(shortText(o.optString("case"),150),13.1f,muted(),false));
            c.setOnClickListener(v->renderMinorShirkDaily(idx,true));
        }
    }

    private void renderMinorShirkDaily(int idx,boolean push){
        JSONArray a=arr("minor_shirk_daily.json");if(a.length()==0)return;
        if(idx<0||idx>=a.length())idx=0;
        clear("minorShirkDaily",String.valueOf(idx),push);currentSection="minorShirk";appTop();
        final int currentIdx=idx;
        JSONObject o=a.optJSONObject(idx);if(o==null)return;
        markMinorShirkSeen("minor_shirk_daily_seen",idx);

        header(o.optString("title"),"Повседневная ситуация · "+(idx+1)+" из "+a.length());
        sectionCard("Ситуация",o.optString("case"),panel(),C_BLUE);

        JSONArray levels=o.optJSONArray("levels");
        if(levels!=null&&levels.length()>0){
            LinearLayout lc=card(blueSoft());lc.addView(kicker("ГРАНИЦЫ СИТУАЦИИ",C_BLUE));
            for(int i=0;i<levels.length();i++){
                JSONArray row=levels.optJSONArray(i);if(row==null)continue;
                lc.addView(text((i+1)+". "+row.optString(0),14.2f,ink(),true));
                TextView d=text(row.optString(1),13.2f,muted(),false);
                d.setPadding(0,0,0,dp(6));lc.addView(d);
            }
        }

        sectionCard("Итог",o.optString("verdict"),minorShirkSoft(),minorShirkAccent());
        sectionCard("Что происходит в сердце",o.optString("inner"),panel(),C_BLUE);
        sectionCard("Где элемент малого ширка",o.optString("element"),sandSoft(),Color.rgb(145,104,42));
        sectionCard("Кому или чему сердце отдало лишнюю долю",o.optString("partner"),lavSoft(),Color.rgb(112,96,134));
        sectionCard("Где опасность",o.optString("danger"),dark?Color.rgb(64,42,41):C_BAD_BG,C_BAD);
        sectionCard("Тонкая граница",o.optString("boundary"),blueSoft(),C_BLUE);
        sectionCard("Правильное состояние сердца",o.optString("correct"),minorShirkSoft(),minorShirkAccent());

        String source=o.optString("source");
        if(!source.isEmpty())sectionCard("Источник и основание",source,panel(),C_BLUE);

        LinearLayout dailyActions=minorShirkDetailActions(
                "daily:"+idx,
                minorShirkDailyShareText(o)
        );
        LinearLayout.LayoutParams dailyActionsLp=
                new LinearLayout.LayoutParams(-1,dp(46));
        dailyActionsLp.setMargins(0,dp(5),0,dp(9));
        page.addView(dailyActions,dailyActionsLp);

        LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);
        Button prev=outline("← Предыдущий");prev.setEnabled(idx>0);prev.setAlpha(idx>0?1f:.45f);
        if(idx>0){final int p=idx-1;prev.setOnClickListener(v->renderMinorShirkDaily(p,true));}
        Button next=action(idx==a.length()-1?"К списку":"Следующий →",C_BLUE);
        next.setOnClickListener(v->{if(currentIdx+1<a.length())renderMinorShirkDaily(currentIdx+1,true);else renderMinorShirkDailyList(true);});
        nav.addView(prev,new LinearLayout.LayoutParams(0,dp(52),1));
        LinearLayout.LayoutParams nlp=new LinearLayout.LayoutParams(0,dp(52),1);nlp.setMargins(dp(7),0,0,0);nav.addView(next,nlp);
        page.addView(nav);
    }

    private void renderMinorShirkGlossary(boolean push){
        clear("minorShirkGlossary","",push);
        currentSection="minorShirk";
        appTop();

        JSONArray course=arr("minor_shirk_course.json");
        LinkedHashMap<String,String> glossary=new LinkedHashMap<>();
        for(int i=0;i<course.length();i++){
            JSONObject o=course.optJSONObject(i);
            if(o==null)continue;
            JSONArray terms=o.optJSONArray("terms");
            if(terms==null)continue;
            for(int j=0;j<terms.length();j++){
                JSONArray row=terms.optJSONArray(j);
                if(row==null)continue;
                String name=row.optString(0).trim();
                String meaning=row.optString(1).trim();
                if(name.isEmpty()||meaning.isEmpty())continue;
                boolean exists=false;
                for(String key:glossary.keySet()){
                    if(key.equalsIgnoreCase(name)){
                        exists=true;
                        break;
                    }
                }
                if(!exists)glossary.put(name,meaning);
            }
        }

        header(
                "Справочник терминов",
                glossary.size()+" понятий из курса · короткие определения для повторения."
        );

        ArrayList<String> keys=new ArrayList<>(glossary.keySet());
        Collections.sort(keys,String.CASE_INSENSITIVE_ORDER);
        for(String key:keys){
            LinearLayout item=homeSurface(
                    dark?Color.rgb(40,47,43):Color.rgb(251,247,240),
                    16,
                    11,
                    1
            );
            TextView term=text(key,15.4f,ink(),true);
            term.setPadding(0,0,0,0);
            item.addView(term);
            TextView meaning=text(glossary.get(key),12.8f,muted(),false);
            meaning.setPadding(0,dp(3),0,0);
            item.addView(meaning);
            LinearLayout.LayoutParams lp=
                    new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,0,0,dp(6));
            page.addView(item,lp);
        }
    }

    private void renderMinorShirkTrainer(int idx,boolean push){
        JSONArray a=arr("minor_shirk_daily.json");
        if(a.length()==0)return;
        if(idx<0||idx>=a.length())idx=0;

        clear("minorShirkTrainer",String.valueOf(idx),push);
        currentSection="minorShirk";
        appTop();

        final int currentIdx=idx;
        final JSONObject o=a.optJSONObject(idx);
        if(o==null)return;
        prefs.edit().putInt("minor_shirk_trainer_idx",idx).apply();

        int seen=minorShirkSeenCount("minor_shirk_trainer_seen");
        header(
                "Тренажёр разбора",
                (idx+1)+" из "+a.length()+" · разобрано "+seen+
                ". Сначала сформулируйте ответ сами, затем откройте разбор."
        );

        LinearLayout caseCard=card(panel());
        caseCard.addView(kicker("СИТУАЦИЯ",C_BLUE));
        caseCard.addView(text(o.optString("title"),18.4f,ink(),true));
        TextView body=text(o.optString("case"),14.0f,ink(),false);
        body.setPadding(0,dp(6),0,0);
        caseCard.addView(body);

        LinearLayout task=card(dark?Color.rgb(47,48,39):sandSoft());
        task.addView(kicker("САМОСТОЯТЕЛЬНЫЙ РАЗБОР",Color.rgb(145,104,42)));
        String[] prompts={
                "1. Что здесь является реальной причиной, а что только предполагаемой?",
                "2. Какое действие сердца проявилось: намерение, страх, надежда, упование, любовь или возвеличивание?",
                "3. Что здесь уже является نقصом таухида, а что имеет специальный хукм малого ширка?",
                "4. Что в этом случае подчинилось страсти или созданной причине и как это исправить?"
        };
        for(String p:prompts){
            TextView line=text(p,13.5f,ink(),false);
            line.setPadding(0,dp(4),0,0);
            task.addView(line);
        }

        LinearLayout revealHost=new LinearLayout(this);
        revealHost.setOrientation(LinearLayout.VERTICAL);
        page.addView(revealHost,new LinearLayout.LayoutParams(-1,-2));

        Button reveal=outline("Показать разбор");
        LinearLayout.LayoutParams revealLp=
                new LinearLayout.LayoutParams(-1,dp(50));
        revealLp.setMargins(0,dp(4),0,dp(8));
        page.addView(reveal,revealLp);

        Button next=action(
                currentIdx==a.length()-1?"С начала тренажёра":"Следующая →",
                C_BLUE
        );
        next.setVisibility(View.GONE);
        page.addView(next,new LinearLayout.LayoutParams(-1,dp(52)));

        final boolean[] opened={false};
        reveal.setOnClickListener(v->{
            if(opened[0])return;
            opened[0]=true;
            markMinorShirkSeen("minor_shirk_trainer_seen",currentIdx);

            LinearLayout result=newSurface(minorShirkSoft(),24,18,4);
            result.addView(kicker("ЭТАЛОННЫЙ РАЗБОР",minorShirkAccent()));
            result.addView(text("Итог",14.0f,ink(),true));
            result.addView(text(o.optString("verdict"),13.4f,muted(),false));
            TextView heartTitle=text("Что происходит в сердце",14.0f,ink(),true);
            heartTitle.setPadding(0,dp(8),0,0);
            result.addView(heartTitle);
            result.addView(text(o.optString("inner"),13.4f,muted(),false));
            TextView boundaryTitle=text("Точная граница",14.0f,ink(),true);
            boundaryTitle.setPadding(0,dp(8),0,0);
            result.addView(boundaryTitle);
            result.addView(text(o.optString("boundary"),13.4f,muted(),false));
            TextView correctTitle=text("Правильное состояние",14.0f,ink(),true);
            correctTitle.setPadding(0,dp(8),0,0);
            result.addView(correctTitle);
            result.addView(text(o.optString("correct"),13.4f,muted(),false));
            LinearLayout.LayoutParams resultLp=
                    new LinearLayout.LayoutParams(-1,-2);
            resultLp.setMargins(0,dp(7),0,dp(7));
            revealHost.addView(result,resultLp);

            reveal.setText("✓ Разбор открыт");
            reveal.setEnabled(false);
            reveal.setAlpha(.70f);
            next.setVisibility(View.VISIBLE);
            next.post(()->scroll.smoothScrollTo(
                    0,
                    Math.max(0,revealHost.getTop()-dp(12))
            ));
        });

        next.setOnClickListener(v->{
            int n=currentIdx+1<a.length()?currentIdx+1:0;
            prefs.edit().putInt("minor_shirk_trainer_idx",n).apply();
            renderMinorShirkTrainer(n,true);
        });
    }

    private int nextMinorShirkQuizIndex(){
        JSONArray a=arr("minor_shirk_quiz.json");
        Set<String> answered=prefs.getStringSet("minor_shirk_quiz_answered",new HashSet<>());
        for(int i=0;i<a.length();i++)if(!answered.contains(String.valueOf(i)))return i;
        return -1;
    }

    private void continueMinorShirkQuiz(){
        prefs.edit()
                .putBoolean("minor_shirk_wrong_mode",false)
                .remove("minor_shirk_topic_mode")
                .apply();
        int next=nextMinorShirkQuizIndex();
        if(next<0)renderMinorShirkQuizResult(true);else renderMinorShirkQuiz(next,true);
    }

    private int minorShirkTopicQuizCount(String topicId){
        JSONArray a=arr("minor_shirk_quiz.json");
        int count=0;
        for(int i=0;i<a.length();i++){
            JSONObject q=a.optJSONObject(i);
            if(q!=null&&topicId.equals(q.optString("topic")))count++;
        }
        return count;
    }

    private int minorShirkTopicQuizPosition(String topicId,int currentIdx){
        JSONArray a=arr("minor_shirk_quiz.json");
        int pos=0;
        for(int i=0;i<a.length();i++){
            JSONObject q=a.optJSONObject(i);
            if(q==null||!topicId.equals(q.optString("topic")))continue;
            pos++;
            if(i==currentIdx)return pos;
        }
        return 1;
    }

    private int minorShirkCourseIndexById(String topicId){
        JSONArray a=arr("minor_shirk_course.json");
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);
            if(o!=null&&topicId.equals(o.optString("id")))return i;
        }
        return 0;
    }

    private void advanceMinorShirkQuiz(int currentIdx){
        JSONArray a=arr("minor_shirk_quiz.json");
        boolean wrongMode=prefs.getBoolean("minor_shirk_wrong_mode",false);
        String topicMode=prefs.getString("minor_shirk_topic_mode","");

        if(wrongMode){
            int next=nextMinorShirkWrongQuizIndex(currentIdx);
            if(next>=0){
                renderMinorShirkQuiz(next,true);
                return;
            }
            prefs.edit().putBoolean("minor_shirk_wrong_mode",false).apply();
            toast("Ошибки повторены");
            renderMinorShirkHub(true);
            return;
        }

        if(!topicMode.isEmpty()){
            int next=nextMinorShirkTopicQuizIndex(topicMode,currentIdx);
            if(next>=0){
                renderMinorShirkQuiz(next,true);
                return;
            }
            prefs.edit().remove("minor_shirk_topic_mode").apply();
            toast("Тема закреплена");
            renderMinorShirkCourse(
                    minorShirkCourseIndexById(topicMode),
                    true
            );
            return;
        }

        if(currentIdx+1<a.length()){
            renderMinorShirkQuiz(currentIdx+1,true);
        }else{
            renderMinorShirkQuizResult(true);
        }
    }

    private void saveMinorShirkQuizAnswer(int idx,boolean ok){
        HashSet<String> answered=new HashSet<>(prefs.getStringSet("minor_shirk_quiz_answered",new HashSet<>()));
        HashSet<String> correct=new HashSet<>(prefs.getStringSet("minor_shirk_quiz_correct",new HashSet<>()));
        String id=String.valueOf(idx);
        answered.add(id);if(ok)correct.add(id);else correct.remove(id);
        prefs.edit().putStringSet("minor_shirk_quiz_answered",answered).putStringSet("minor_shirk_quiz_correct",correct)
                .putString("last_quiz_kind","minor_shirk").apply();
    }

    private void renderMinorShirkQuiz(int idx,boolean push){
        JSONArray a=arr("minor_shirk_quiz.json");if(a.length()==0)return;
        if(idx<0||idx>=a.length())idx=0;
        clear("minorShirkQuiz",String.valueOf(idx),push);currentSection="quiz";
        prefs.edit().putString("last_quiz_kind","minor_shirk").apply();
        appTop();
        final int currentIdx=idx;
        JSONObject q=a.optJSONObject(idx);if(q==null)return;

        boolean wrongMode=prefs.getBoolean("minor_shirk_wrong_mode",false);
        String topicMode=prefs.getString("minor_shirk_topic_mode","");
        String quizTitle=wrongMode
                ?"Повторение ошибок"
                :!topicMode.isEmpty()
                        ?"Проверка темы"
                        :"Викторина · Малый ширк";
        String quizSub;
        int progressPct;
        if(!topicMode.isEmpty()){
            int topicCount=Math.max(1,minorShirkTopicQuizCount(topicMode));
            int topicPos=Math.max(1,minorShirkTopicQuizPosition(topicMode,idx));
            quizSub="Закрепление материала · вопрос "+topicPos+" из "+topicCount+
                    " · выбирайте самую точную границу.";
            progressPct=topicPos*100/topicCount;
        }else if(wrongMode){
            quizSub="Повторяем только вопросы, где раньше была ошибка. Осталось: "+
                    Math.max(1,minorShirkWrongQuizCount())+".";
            progressPct=0;
        }else{
            quizSub="Продвинутый уровень · вопрос "+(idx+1)+" из "+a.length()+
                    " · все варианты намеренно близкие.";
            progressPct=(idx+1)*100/a.length();
        }
        header(quizTitle,quizSub);
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(7));pp.setMargins(0,0,0,dp(8));
        page.addView(progressBar(progressPct,minorShirkAccent()),pp);

        LinearLayout qc=card(panel());
        qc.addView(text(q.optString("q"),19.2f,ink(),true));
        JSONArray opts=q.optJSONArray("o");
        int correct=q.optInt("c",-1);
        ArrayList<ChoiceView> choices=new ArrayList<>();
        final boolean[] locked={false};

        for(int i=0;i<(opts==null?0:opts.length());i++){
            ChoiceView cv=choice(i,opts.optString(i),false);
            choices.add(cv);final int selected=i;
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(5),0,dp(5));qc.addView(cv.root,lp);
            cv.root.setOnClickListener(v->{
                if(locked[0])return;locked[0]=true;
                boolean ok=selected==correct;saveMinorShirkQuizAnswer(currentIdx,ok);
                for(ChoiceView x:choices){
                    renderChoice(x,x.index==selected,x.index==correct,x.index==selected&&!ok);
                    x.root.setOnClickListener(null);
                }
                LinearLayout result=card(ok?(dark?Color.rgb(36,60,48):C_GOOD_BG):(dark?Color.rgb(64,42,41):C_BAD_BG));
                result.addView(text(ok?"✓ Верно":"✕ Нужно уточнить",18,ok?C_GOOD:C_BAD,true));
                result.addView(text(q.optString("e"),14.2f,ink(),false));
                boolean specialMode=
                        prefs.getBoolean("minor_shirk_wrong_mode",false)
                        ||!prefs.getString("minor_shirk_topic_mode","").isEmpty();
                Button next=action(
                        specialMode
                                ?"Дальше →"
                                :currentIdx==a.length()-1
                                        ?"Результат"
                                        :"Следующий вопрос",
                        minorShirkAccent()
                );
                next.setOnClickListener(x->advanceMinorShirkQuiz(currentIdx));
                result.addView(next);
                result.post(()->scroll.smoothScrollTo(0,Math.max(0,result.getTop()-dp(12))));
            });
        }
    }

    private void renderMinorShirkQuizResult(boolean push){
        clear("minorShirkQuizResult","",push);currentSection="quiz";appTop();
        JSONArray a=arr("minor_shirk_quiz.json");
        int answered=minorShirkSeenCount("minor_shirk_quiz_answered");
        int correct=prefs.getStringSet("minor_shirk_quiz_correct",new HashSet<>()).size();
        int pct=answered==0?0:Math.round(correct*100f/answered);
        header("Результат · Малый ширк","Проверка точности понимания границ и сердечных механизмов.");
        LinearLayout c=card(minorShirkSoft());
        c.addView(kicker("РЕЗУЛЬТАТ",minorShirkAccent()));
        c.addView(text(correct+" из "+answered+" верно",23,ink(),true));
        c.addView(text(pct+"% точности · всего "+a.length()+" вопросов",13.5f,muted(),false));
        c.addView(progressBar(pct,minorShirkAccent()),new LinearLayout.LayoutParams(-1,dp(9)));
        Button again=outline("Пройти заново");
        again.setOnClickListener(v->{prefs.edit().remove("minor_shirk_quiz_answered").remove("minor_shirk_quiz_correct").apply();renderMinorShirkQuiz(0,true);});
        c.addView(again,new LinearLayout.LayoutParams(-1,dp(52)));

        int wrong=minorShirkWrongQuizCount();
        if(wrong>0){
            Button repeatWrong=action(
                    "Повторить ошибки · "+wrong,
                    minorShirkAccent()
            );
            repeatWrong.setOnClickListener(v->continueMinorShirkWrongQuiz());
            LinearLayout.LayoutParams wrongLp=
                    new LinearLayout.LayoutParams(-1,dp(52));
            wrongLp.setMargins(0,dp(7),0,0);
            c.addView(repeatWrong,wrongLp);
        }
    }


    private void addHeartReminder(){
        final String[][] reminders={
            {
                "Коран 20:14",
                "«Совершай молитву для Моего поминания».",
                "Цель не в том, чтобы просто пройти курс. Пусть знакомые слова постепенно перестают проходить мимо сердца."
            },
            {
                "Сахих Муслим №395a",
                "Аль-Фатиха — не монолог.",
                "В достоверном хадисе кудси переданы ответы Аллаха на её части. Читая суру, помни: это обращение раба к своему Господу."
            },
            {
                "Коран 2:45",
                "«Ищите помощи в терпении и молитве».",
                "Когда становится тяжело, намаз — не ещё одна нагрузка в списке дел. Это место, где раб снова просит помощи у Аллаха."
            },
            {
                "Сахих Муслим №482",
                "Ближе всего раб к своему Господу — в суджуде.",
                "Не спеши через суджуд только ради следующего движения. Это положение, в котором Пророк ﷺ особенно побуждал к ду‘а."
            },
            {
                "Коран 13:28",
                "«Поминанием Аллаха успокаиваются сердца».",
                "Осознанная молитва — не погоня за сильными эмоциями. Это возвращение сердца к Тому, для Кого оно создано."
            }
        };

        Calendar now=Calendar.getInstance();
        int index=Math.floorMod(now.get(Calendar.DAY_OF_YEAR),reminders.length);
        String[] r=reminders[index];

        LinearLayout box=card(dark?Color.rgb(47,48,39):sandSoft());
        box.addView(kicker("НАПОМИНАНИЕ ДЛЯ СЕРДЦА",Color.rgb(145,104,42)));

        TextView line=text(r[1],19.5f,ink(),true);
        line.setLineSpacing(dp(3),1.08f);
        box.addView(line);

        TextView body=text(r[2],14.2f,muted(),false);
        body.setPadding(0,dp(5),0,dp(5));
        box.addView(body);

        TextView source=text(r[0],12.3f,Color.rgb(145,104,42),true);
        source.setGravity(Gravity.END);
        box.addView(source);
    }

    private void renderHeartCourseHub(boolean push){
        clearActiveFlow();
        clear("heartCourseHub","",push);
        currentSection="home";
        appTop();

        header(
                "Аль-Фатиха и тайны молитвы",
                "Два связанных направления: понимание Аль-Фатихи и осознанность в самой молитве."
        );

        LinearLayout fatiha=card(sageSoft());
        fatiha.addView(kicker("АЛЬ-ФАТИХА",C_SAGE));
        fatiha.addView(text("Осознанное чтение Аль-Фатихи",20.5f,ink(),true));
        fatiha.addView(text("Слова и глубокий смысл",13.5f,muted(),false));
        Button fatihaOpen=action("Открыть раздел",C_SAGE);
        fatihaOpen.setOnClickListener(v->renderMindHub(true));
        fatiha.addView(fatihaOpen);

        LinearLayout prayer=card(sandSoft());
        prayer.addView(kicker("МОЛИТВА",Color.rgb(145,104,42)));
        prayer.addView(text("Тайны молитвы",20.5f,ink(),true));
        prayer.addView(text("Действия, слова и состояние сердца",13.5f,muted(),false));
        Button prayerOpen=action("Открыть раздел",Color.rgb(154,104,36));
        prayerOpen.setOnClickListener(v->renderPrayerSecretsHub(true));
        prayer.addView(prayerOpen);
    }

    private void openAzkar(){
        try{
            // Keep DataStore/catalog warm and let the target activity paint an
            // opaque first frame. This avoids the brief black surface that could
            // appear while Compose was creating its first frame.
            app.xalidmuslim.azkar.AzkarWarmup.preload(getApplicationContext());
            Intent i=new Intent(this,app.xalidmuslim.azkar.MainActivity.class);
            android.app.ActivityOptions options=
                    android.app.ActivityOptions.makeCustomAnimation(
                            this,
                            app.xalidmuslim.azkar.R.anim.azkar_enter,
                            app.xalidmuslim.azkar.R.anim.azkar_exit
                    );
            startActivity(i,options.toBundle());
        }catch(Exception e){
            toast("Не удалось открыть раздел азкаров");
        }
    }

    private void openMedicine(){openMedicineChapter(null,null);}

    private void openMedicineChapter(String chapterId,String query){
        try{
            Intent i=new Intent(this,com.xalid.meditsinaproroka.nativeapp.MainActivity.class);
            if(chapterId!=null&&!chapterId.isEmpty())i.putExtra("medicine_chapter_id",chapterId);
            if(query!=null&&!query.trim().isEmpty())i.putExtra("medicine_search_query",query);
            android.app.ActivityOptions options=
                    android.app.ActivityOptions.makeCustomAnimation(
                            this,
                            com.xalid.meditsinaproroka.nativeapp.R.anim.section_enter,
                            com.xalid.meditsinaproroka.nativeapp.R.anim.section_exit
                    );
            startActivity(i,options.toBundle());
        }catch(Exception e){
            toast("Не удалось открыть «Медицину Пророка ﷺ»");
        }
    }

    private void renderHadithQudsiHub(boolean push){
        clearActiveFlow();
        clear("hadithQudsiHub","",push);
        currentSection="hadithQudsi";
        appTop();

        JSONArray data=arr("hadith_qudsi.json");
        JSONObject meta=obj("hadith_qudsi_meta.json");

        header("Достоверные хадисы-кудси","Сахих и хасан");

        LinearLayout about=card(sageSoft());
        about.addView(kicker("О СБОРНИКЕ",C_SAGE));
        about.addView(text("Хадисов: 44",14.6f,ink(),true));
        TextView counts=text("Сахих: 32 · Хасан: 12",16.2f,ink(),false);
        counts.setPadding(0,dp(5),0,dp(6));
        about.addView(counts);

        JSONArray intro=meta.optJSONArray("intro");
        if(intro!=null){
            for(int i=0;i<intro.length();i++){
                TextView p=text(intro.optString(i),14.6f,ink(),false);
                p.setLineSpacing(dp(2),1.04f);
                LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);
                pp.setMargins(0,i==0?dp(3):dp(8),0,0);
                about.addView(p,pp);
            }
        }

        String section="";
        for(int i=0;i<data.length();i++){
            JSONObject o=data.optJSONObject(i);
            if(o==null)continue;
            String nextSection=o.optString("section");
            if(!nextSection.equals(section)){
                section=nextSection;
                TextView label=text(
                        section+" · "+("Сахих".equals(section)?"32":"12"),
                        18.2f,ink(),true
                );
                LinearLayout.LayoutParams labelLp=new LinearLayout.LayoutParams(-1,-2);
                labelLp.setMargins(0,dp(14),0,dp(3));
                page.addView(label,labelLp);
            }

            final int index=i;
            LinearLayout item=newSurface(panel(),18,13,1);
            item.setOnClickListener(v->renderHadithQudsiDetail(index,true));

            LinearLayout top=new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView n=text(
                    "№ "+o.optInt("number"),
                    12.0f,
                    "Сахих".equals(o.optString("section"))?C_SAGE:Color.rgb(145,104,42),
                    true
            );
            top.addView(n,new LinearLayout.LayoutParams(0,-2,1));

            TextView grade=text(o.optString("grade"),11.4f,muted(),false);
            grade.setGravity(Gravity.RIGHT);
            top.addView(grade,new LinearLayout.LayoutParams(-2,-2));
            item.addView(top);

            TextView title=text(o.optString("title"),17.2f,ink(),true);
            title.setPadding(0,dp(6),0,0);
            item.addView(title);

            TextView source=text(o.optString("source"),12.1f,muted(),false);
            source.setPadding(0,dp(5),0,0);
            item.addView(source);

            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,dp(4),0,dp(4));
            page.addView(item,lp);
        }

        LinearLayout sourcesBox=card(panel());
        Button sourcesToggle=outline("Использованные источники   ↓");
        sourcesToggle.setTextSize(sz(13.2f));
        sourcesBox.addView(sourcesToggle,new LinearLayout.LayoutParams(-1,dp(54)));

        LinearLayout sourcesHolder=newSurface(
                dark?Color.rgb(40,47,43):Color.rgb(248,246,240),
                18,14,1
        );
        sourcesHolder.setVisibility(View.GONE);
        sourcesHolder.addView(text("Использованные источники",17.0f,ink(),true));

        JSONArray sources=meta.optJSONArray("sources");
        if(sources!=null){
            for(int i=0;i<sources.length();i++){
                TextView line=text("• "+sources.optString(i),14.5f,ink(),false);
                line.setPadding(0,dp(5),0,0);
                sourcesHolder.addView(line);
            }
        }

        TextView verifyTitle=text("Сверка текстов и оценок",15.2f,ink(),true);
        verifyTitle.setPadding(0,dp(14),0,0);
        sourcesHolder.addView(verifyTitle);

        JSONArray verification=meta.optJSONArray("verification");
        if(verification!=null){
            for(int i=0;i<verification.length();i++){
                TextView line=text("• "+verification.optString(i),14.5f,ink(),false);
                line.setPadding(0,dp(5),0,0);
                sourcesHolder.addView(line);
            }
        }

        sourcesBox.addView(sourcesHolder);
        sourcesToggle.setOnClickListener(v->toggleInline(
                sourcesHolder,
                sourcesToggle,
                "Использованные источники   ↓",
                "Скрыть использованные источники   ↑"
        ));
    }


    private void renderHadithQudsiDetail(int index,boolean push){
        JSONArray data=arr("hadith_qudsi.json");
        JSONArray notes=arr("hadith_qudsi_notes.json");
        if(index<0||index>=data.length()){
            renderHadithQudsiHub(push);
            return;
        }
        JSONObject o=data.optJSONObject(index);
        if(o==null){
            renderHadithQudsiHub(push);
            return;
        }
        JSONObject note=index<notes.length()?notes.optJSONObject(index):null;

        clearActiveFlow();
        clear("hadithQudsiDetail",String.valueOf(index),push);
        currentSection="hadithQudsi";
        appTop();

        header("Хадис № "+o.optInt("number"),o.optString("title"));

        LinearLayout meta=card(
                "Сахих".equals(o.optString("section"))?sageSoft():sandSoft()
        );
        meta.addView(kicker(
                o.optString("section"),
                "Сахих".equals(o.optString("section"))?C_SAGE:Color.rgb(145,104,42)
        ));
        TextView grade=text("Степень: "+o.optString("grade"),13.4f,ink(),true);
        grade.setPadding(0,dp(8),0,0);
        meta.addView(grade);
        TextView source=text("Источник: "+o.optString("source"),13.2f,muted(),false);
        source.setPadding(0,dp(5),0,0);
        meta.addView(source);

        LinearLayout body=card(panel());
        TextView hadith=text(o.optString("text"),14.8f,ink(),false);
        hadith.setLineSpacing(dp(2),1.04f);
        body.addView(hadith);

        if(note!=null){
            addQudsiDisclosure(
                    "Разбор",
                    sageSoft(),
                    C_SAGE,
                    note.optString("analysis"),
                    null,
                    ""
            );
            addQudsiDisclosure(
                    "Выводы и пользы",
                    sandSoft(),
                    Color.rgb(145,104,42),
                    "",
                    note.optJSONArray("benefits"),
                    ""
            );
            addQudsiDisclosure(
                    "Слова учёных",
                    blueSoft(),
                    C_BLUE,
                    note.optString("scholars"),
                    null,
                    note.optString("scholar_sources")
            );
            addQudsiDisclosure(
                    "Актуальные примеры",
                    lavSoft(),
                    Color.rgb(112,96,134),
                    "",
                    note.optJSONArray("modern"),
                    ""
            );
        }

        LinearLayout nav=new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);

        if(index>0){
            Button prev=outline("← Предыдущий");
            prev.setOnClickListener(v->renderHadithQudsiDetail(index-1,true));
            nav.addView(prev,new LinearLayout.LayoutParams(0,dp(54),1));
        }

        Button next=outline(index<data.length()-1?"Следующий →":"К содержанию");
        next.setOnClickListener(v->{
            if(index<data.length()-1)renderHadithQudsiDetail(index+1,true);
            else renderHadithQudsiHub(true);
        });
        LinearLayout.LayoutParams nextLp=new LinearLayout.LayoutParams(0,dp(54),1);
        if(index>0)nextLp.setMargins(dp(8),0,0,0);
        nav.addView(next,nextLp);

        LinearLayout.LayoutParams navLp=new LinearLayout.LayoutParams(-1,-2);
        navLp.setMargins(0,dp(6),0,dp(12));
        page.addView(nav,navLp);
    }

    private void addQudsiDisclosure(
            String label,
            int tone,
            int accent,
            String body,
            JSONArray bullets,
            String source
    ){
        // Qudsi disclosures are intentionally denser than ordinary content cards:
        // the collapsed state should read as a compact row, not a large empty panel.
        LinearLayout box=newSurface(tone,20,8,2);
        LinearLayout.LayoutParams boxLp=new LinearLayout.LayoutParams(-1,-2);
        boxLp.setMargins(0,dp(4),0,dp(4));
        page.addView(box,boxLp);

        Button toggle=outline(label+"   ↓");
        toggle.setTextSize(sz(13.0f));
        toggle.setMinHeight(0);
        toggle.setMinimumHeight(0);
        box.addView(toggle,new LinearLayout.LayoutParams(-1,dp(46)));

        LinearLayout holder=newSurface(panel(),16,11,1);
        holder.setVisibility(View.GONE);
        holder.addView(kicker(label.toUpperCase(Locale.ROOT),accent));

        if(body!=null&&!body.trim().isEmpty()){
            LinearLayout textHolder=new LinearLayout(this);
            textHolder.setOrientation(LinearLayout.VERTICAL);
            addParagraphs(textHolder,body,14.5f);
            LinearLayout.LayoutParams textLp=new LinearLayout.LayoutParams(-1,-2);
            textLp.setMargins(0,dp(4),0,0);
            holder.addView(textHolder,textLp);
        }

        if(bullets!=null){
            for(int i=0;i<bullets.length();i++){
                TextView item=text("• "+bullets.optString(i),14.5f,ink(),false);
                item.setLineSpacing(dp(2),1.04f);
                LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);
                ip.setMargins(0,dp(5),0,0);
                holder.addView(item,ip);
            }
        }

        if(source!=null&&!source.trim().isEmpty()){
            TextView src=text("Опора для комментария: "+source,12.4f,muted(),false);
            LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);
            sp.setMargins(0,dp(8),0,0);
            holder.addView(src,sp);
        }

        LinearLayout.LayoutParams holderLp=new LinearLayout.LayoutParams(-1,-2);
        holderLp.setMargins(0,dp(7),0,0);
        box.addView(holder,holderLp);

        toggle.setOnClickListener(v->toggleInline(
                holder,
                toggle,
                label+"   ↓",
                "Скрыть · "+label+"   ↑"
        ));
    }


    private String progressSummary(){
        KnowledgeAnalytics.Summary s=analytics().summary();
        return "Проверено: "+s.answered+" из "+s.total+"   •   Точность: "+s.accuracy+"%";
    }

    private void rememberMindCourse(String screen,String arg,String label){
        prefs.edit().putString("mind_course_screen",screen).putString("mind_course_arg",arg==null?"":arg)
                .putString("mind_course_label",label==null?"":label)
                .putString("last_learning_track","mind").apply();
    }

    private String mindCourseResumeLine(){
        String label=prefs.getString("mind_course_label","");
        if(!label.isEmpty())return "Продолжить · "+label;
        int last=prefs.getInt("mind_last_idx",-1);
        return last>=0?"Продолжить · часть "+(last+1)+" из 8":"Начать курс";
    }

    private void continueMindCourse(){
        String screen=prefs.getString("mind_course_screen","");
        String arg=prefs.getString("mind_course_arg","");
        try{
            switch(screen){
                case"intro":renderIntro(true);return;
                case"lesson":renderMindLesson(Integer.parseInt(arg),true);return;
                case"connections":renderMindConnections(true);return;
                case"heart":renderMindLesson(Integer.parseInt(arg),true);return;
                case"mistakes":renderMindMistakes(Integer.parseInt(arg),true);return;
                case"practice":String[] p=arg.split(":");renderMindReadingTraining(Integer.parseInt(p[0]),Integer.parseInt(p[1]),true);return;
                case"training":String[] t=arg.split(":");renderMindReadingTraining(Integer.parseInt(t[0]),Integer.parseInt(t[1]),true);return;
                case"life":renderMindLife(Integer.parseInt(arg),true);return;
                case"quick":openMindAssessment("mind_quick");return;
            }
        }catch(Exception ignored){}
        int last=prefs.getInt("mind_last_idx",-1);
        if(last>=0&&last<8)renderMindLesson(last,true);else renderMindHub(true);
    }

    private int seenPrayerSecretCount(){
        Set<String> seen=prefs.getStringSet("prayer_secrets_seen",new HashSet<>());
        int count=0;
        for(String x:seen)if(!"0".equals(x))count++;
        return count;
    }

    private void markPrayerSecretSeen(int idx){
        HashSet<String> seen=new HashSet<>(prefs.getStringSet("prayer_secrets_seen",new HashSet<>()));
        seen.add(String.valueOf(idx));
        prefs.edit().putStringSet("prayer_secrets_seen",seen).putInt("prayer_secrets_last_idx",idx)
                .putString("last_learning_track","prayer").apply();
    }

    private String prayerSecretResumeLine(){
        int total=Math.max(0,arr("prayer_secrets.json").length()-1);
        int last=prefs.getInt("prayer_secrets_last_idx",-1);
        if(last>=1&&last<=total)return "Продолжить · шаг "+last+" из "+total;
        return "Начать с подготовки";
    }

    private void continuePrayerSecrets(){
        int total=arr("prayer_secrets.json").length();
        int last=prefs.getInt("prayer_secrets_last_idx",-1);
        if(last>=1&&last<total)renderPrayerSecretLesson(last,true);else renderPrayerSecretsHub(true);
    }

    private String prayerSecretShareText(JSONObject o){
        StringBuilder b=new StringBuilder();
        b.append(o.optString("title"));
        String sub=o.optString("subtitle");if(!sub.isEmpty())b.append("\n").append(sub);
        String actionText=o.optString("action");if(!actionText.isEmpty())b.append("\n\nДействие:\n").append(actionText);
        String words=o.optString("words");if(!words.isEmpty())b.append("\n\nСлова:\n").append(words);
        JSONArray wm=o.optJSONArray("word_map");
        if(wm!=null&&wm.length()>0){
            b.append("\n\nРазбор слов:");
            for(int i=0;i<wm.length();i++){
                JSONObject w=wm.optJSONObject(i);if(w==null)continue;
                b.append("\n• ").append(w.optString("phrase")).append(" — ").append(w.optString("meaning"));
                String detail=w.optString("detail");if(!detail.isEmpty())b.append("\n  Подробнее: ").append(detail);
                String example=w.optString("example");if(!example.isEmpty())b.append("\n  Пример: ").append(example);
                String application=w.optString("application");if(!application.isEmpty())b.append("\n  В молитве: ").append(application);
                String h=w.optString("heart");if(!h.isEmpty())b.append("\n  Сердце: ").append(h);
            }
        }
        String meaning=o.optString("meaning");if(!meaning.isEmpty())b.append("\n\nСмысл:\n").append(meaning);
        String heart=o.optString("heart");if(!heart.isEmpty())b.append("\n\nСостояние сердца:\n").append(heart);
        String calls=o.optString("calls_to");if(!calls.isEmpty())b.append("\n\nК чему призывает:\n").append(calls);
        String reflect=o.optString("reflect");if(!reflect.isEmpty())b.append("\n\nДля размышления:\n").append(reflect);
        String mistake=o.optString("mistake");if(!mistake.isEmpty())b.append("\n\nТипичная потеря смысла:\n").append(mistake);
        String source=o.optString("source");if(!source.isEmpty())b.append("\n\nИсточник: ").append(source);
        return b.toString().trim();
    }

    private void renderPrayerSecretsHub(boolean push){
        markPrimaryLearningTrack("prayer");
        clearActiveFlow();clear("prayerSecretsHub","",push);currentSection="prayerSecrets";appTop();
        JSONArray data=arr("prayer_secrets.json");
        int total=Math.max(0,data.length()-1),seen=seenPrayerSecretCount();
        header("Тайны молитвы","Последовательный разбор подготовки и самой молитвы: слова, движения, смысл и состояние сердца.");

        LinearLayout preface=card(sandSoft());
        preface.addView(kicker("ВАЖНОЕ ПРЕДИСЛОВИЕ",Color.rgb(145,104,42)));
        preface.addView(text("Зачем сердцу понимать движения молитвы",20.5f,ink(),true));
        preface.addView(text("Сердце молитвы, поклонение тела и сердца и как изучать смыслы без перегрузки самой молитвы.",14,muted(),false));
        preface.setOnClickListener(v->renderPrayerIntro(true));

        LinearLayout progress=card(sageSoft());
        progress.addView(kicker("ПРОГРЕСС",C_SAGE));
        progress.addView(text(seen+" из "+total+" этапов открыто · осталось "+Math.max(0,total-seen),17,ink(),true));
        progress.addView(progressBar(total==0?0:Math.min(100,seen*100/total),C_SAGE),new LinearLayout.LayoutParams(-1,dp(10)));
        Button resume=action(seen>0?prayerSecretResumeLine():"Начать курс",C_SAGE);
        resume.setOnClickListener(v->continuePrayerSecrets());
        progress.addView(resume);

        gap(10);TextView prep=text("ПОДГОТОВКА К МОЛИТВЕ",12,Color.rgb(145,104,42),true);prep.setLetterSpacing(.07f);add(prep);
        for(int i=1;i<=2&&i<data.length();i++){JSONObject o=data.optJSONObject(i);if(o==null)continue;final int idx=i;courseStep(String.format(Locale.ROOT,"%02d",i),o.optString("title"),o.optString("subtitle"),Color.rgb(145,104,42),()->renderPrayerSecretLesson(idx,true),false);}

        gap(12);TextView prayer=text("САМА МОЛИТВА",12,C_SAGE,true);prayer.setLetterSpacing(.07f);add(prayer);
        for(int i=3;i<data.length();i++){JSONObject o=data.optJSONObject(i);if(o==null)continue;final int idx=i;int accent=i%3==0?C_SAGE:i%3==1?C_BLUE:Color.rgb(112,96,134);courseStep(String.format(Locale.ROOT,"%02d",i),o.optString("title"),o.optString("subtitle"),accent,()->renderPrayerSecretLesson(idx,true),false);}

        LinearLayout errs=card(dark?Color.rgb(61,43,43):C_BAD_BG);
        errs.addView(kicker("ОШИБКИ СЕРДЦА",C_BAD));
        errs.addView(text("Когда тело молится, а смысл теряется",20,ink(),true));
        errs.addView(text("12 ситуаций: как заметить разрыв между внешним действием и внутренним поклонением.",14,muted(),false));
        Button eb=action("Разобрать ошибки",C_BAD);eb.setOnClickListener(v->renderPrayerErrorsHub(true));errs.addView(eb);

        LinearLayout glossary=card(lavSoft());
        glossary.addView(kicker("СЛОВАРЬ",Color.rgb(112,96,134)));
        glossary.addView(text("Повторяющиеся слова молитвы",19,ink(),true));
        glossary.addView(text("«Рабби», «Субхана», «хамд», «салям» и другие слова — одно глубокое значение и все места, где оно встречается.",13.8f,muted(),false));
        Button gb=outline("Открыть словарь");gb.setOnClickListener(v->renderPrayerGlossary(true));glossary.addView(gb,new LinearLayout.LayoutParams(-1,dp(52)));
    }

    private void renderPrayerQuizHub(boolean push){
        clearActiveFlow();clear("prayerQuizHub","",push);currentSection="quiz";appTop();
        header("Викторина · Тайны молитвы","Три уровня сложности: от ситуационной проверки понимания до тонких различий между доказательством, смысловым разбором и учебным применением.");

        int qa=prayerCheckAnsweredCount(),qt=arr("prayer_check.json").length();
        LinearLayout basic=card(blueSoft());
        basic.addView(kicker("БАЗОВЫЙ",C_BLUE));
        basic.addView(text("Проверка понимания",20.5f,ink(),true));
        basic.addView(text(qt+" ситуационных вопросов · состояние сердца и смысл положений · пройдено "+qa+" из "+qt,14,muted(),false));
        Button bb=action(qa>=qt?"Посмотреть результат":qa>0?"Продолжить":"Начать",C_BLUE);
        bb.setOnClickListener(v->{if(qa>=qt)renderPrayerCheckResult(true);else continuePrayerCheck();});
        basic.addView(bb);
        basic.setOnClickListener(v->{if(qa>=qt)renderPrayerCheckResult(true);else continuePrayerCheck();});

        modeCard("СРЕДНИЙ","Средний уровень",modeCount("prayer_medium")+" вопросов · слова, положения, хадисы и состояние сердца","prayer_medium",C_SAGE,sageSoft());
        modeCard("СЛОЖНЫЙ","Сложный уровень",modeCount("prayer_hard")+" вопросов · близкие варианты без очевидных подсказок","prayer_hard",Color.rgb(112,96,134),lavSoft());

        LinearLayout note=card(panel());
        note.addView(kicker("ПРИНЦИП СЛОЖНОГО УРОВНЯ",C_BLUE));
        note.addView(text("Варианты специально близкие. Нужно отличать: что прямо установлено Кораном или достоверным хадисом, что является смысловым разбором Ибн аль-Каййима, а что — учебным применением приложения. Ответ, который звучит правдоподобно, но делает вывод шире источника, считается неточным.",13.8f,muted(),false));
    }


    private void renderPrayerIntro(boolean push){
        clearActiveFlow();clear("prayerIntro","",push);currentSection="prayerSecrets";appTop();
        header("Важное предисловие","Как читать «Тайны молитвы», чтобы знание действительно вошло в намаз.");
        JSONObject core=arr("prayer_secrets.json").optJSONObject(0);
        if(core!=null){
            LinearLayout coreCard=card(sageSoft());coreCard.addView(kicker("СЕРДЦЕ МОЛИТВЫ",C_SAGE));
            coreCard.addView(text(core.optString("meaning"),15,ink(),false));
            coreCard.addView(text("Состояние сердца: "+core.optString("heart"),14,muted(),false));
        }
        JSONArray a=arr("prayer_intro.json");
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);if(o==null)continue;
            LinearLayout box=card(i%3==0?sandSoft():i%3==1?sageSoft():blueSoft());
            box.addView(kicker(String.format(Locale.ROOT,"%02d",i+1),i%3==0?Color.rgb(145,104,42):i%3==1?C_SAGE:C_BLUE));
            box.addView(text(o.optString("title"),19,ink(),true));
            addParagraphs(box,o.optString("text"),14.7f);
        }
        LinearLayout src=card(panel());
        src.addView(kicker("ОСНОВА КУРСА",C_SAGE));
        src.addView(text("Ибн аль-Каййим, «Асрар ас-саля» («Тайны молитвы»)",15,ink(),true));
        src.addView(text("Опора: начало книги о месте молитвы в жизни сердца; раздел о трёх степенях обращения в молитве; отдельные разделы об ‘убудийе стояния, руку‘, выпрямления, суджуда и ташаххуда.",13.5f,muted(),false));
        src.addView(text("Важно: методика самого приложения — изучать материал поэтапно вне намаза, не превращать намаз в мысленный урок перевода и постепенно соединять изученные смыслы — является учебной рекомендацией курса, а не дословной цитатой Ибн аль-Каййима.",13.2f,muted(),false));
        Button start=action("Перейти к первому шагу",C_SAGE);start.setOnClickListener(v->renderPrayerSecretLesson(0,true));page.addView(start);
    }

    private int prayerCheckAnsweredCount(){
        return prefs.getStringSet("prayer_check_answered",new HashSet<>()).size();
    }

    private int prayerCheckCorrectCount(){
        return prefs.getStringSet("prayer_check_correct",new HashSet<>()).size();
    }

    private int nextPrayerCheckIndex(){
        JSONArray a=arr("prayer_check.json");
        Set<String> answered=prefs.getStringSet("prayer_check_answered",new HashSet<>());
        for(int i=0;i<a.length();i++){
            JSONObject q=a.optJSONObject(i);if(q!=null&&!answered.contains(q.optString("id")))return i;
        }
        return a.length()>0?Math.max(0,Math.min(a.length()-1,prefs.getInt("prayer_check_last_idx",0))):0;
    }

    private void continuePrayerCheck(){
        JSONArray a=arr("prayer_check.json");if(a.length()==0){toast("Нет данных");return;}
        if(prayerCheckAnsweredCount()>=a.length())renderPrayerCheckResult(true);
        else renderPrayerCheck(nextPrayerCheckIndex(),true);
    }

    private void recordPrayerCheck(JSONObject q,boolean ok,int idx){
        HashSet<String> answered=new HashSet<>(prefs.getStringSet("prayer_check_answered",new HashSet<>()));
        HashSet<String> correct=new HashSet<>(prefs.getStringSet("prayer_check_correct",new HashSet<>()));
        String id=q.optString("id",String.valueOf(idx));
        answered.add(id);
        if(ok)correct.add(id);else correct.remove(id);
        prefs.edit().putStringSet("prayer_check_answered",answered).putStringSet("prayer_check_correct",correct).putInt("prayer_check_last_idx",idx)
                .putString("last_quiz_kind","prayer_basic").apply();
    }

    private void renderPrayerCheck(int idx,boolean push){
        JSONArray a=arr("prayer_check.json");if(a.length()==0)return;
        if(idx<0||idx>=a.length())idx=0;
        clear("prayerCheck",String.valueOf(idx),push);currentSection="quiz";
        prefs.edit().putString("last_quiz_kind","prayer_basic").apply();
        appTop();
        JSONObject q=a.optJSONObject(idx);if(q==null)return;

        LinearLayout meta=new LinearLayout(this);meta.setOrientation(LinearLayout.HORIZONTAL);meta.setGravity(Gravity.CENTER_VERTICAL);
        meta.addView(kicker(q.optString("format","ПРОВЕРКА"),Color.rgb(112,96,134)),new LinearLayout.LayoutParams(0,-2,1));
        meta.addView(text((idx+1)+" / "+a.length(),13,muted(),true));
        page.addView(meta);
        LinearLayout.LayoutParams plp=new LinearLayout.LayoutParams(-1,dp(8));plp.setMargins(0,dp(8),0,dp(10));
        page.addView(progressBar((idx+1)*100/a.length(),Color.rgb(112,96,134)),plp);

        addPrayerCheckQuickNavigation(idx,a.length());

        LinearLayout qc=card(panel());
        qc.addView(text(q.optString("question"),20.5f,ink(),false));
        JSONArray opts=q.optJSONArray("options");
        final int correct=q.optInt("correct",-1);
        ArrayList<ChoiceView> choices=new ArrayList<>();
        final boolean[] locked={false};

        for(int i=0;i<(opts==null?0:opts.length());i++){
            ChoiceView cv=choice(i,opts.optString(i),false);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(6));qc.addView(cv.root,lp);
            choices.add(cv);final int ix=i;final int questionIdx=idx;
            cv.root.setOnClickListener(v->{
                if(locked[0])return;
                locked[0]=true;
                boolean ok=ix==correct;
                for(ChoiceView x:choices){
                    renderChoice(x,x.index==ix,x.index==correct,x.index==ix&&!ok);
                    x.root.setOnClickListener(null);
                }
                recordPrayerCheck(q,ok,questionIdx);
                addPrayerCheckExplanation(q,ix,correct,questionIdx,a.length());
            });
        }
    }

    private void addPrayerCheckQuickNavigation(int idx,int total){
        LinearLayout nav=new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);

        Button first=outline("↺ С 1 вопроса");
        Button prev=outline("← Предыдущий");
        Button next=outline("Следующий →");

        first.setTextSize(sz(11.7f));prev.setTextSize(sz(11.7f));next.setTextSize(sz(11.7f));
        first.setSingleLine(true);prev.setSingleLine(true);next.setSingleLine(true);

        if(idx==0){
            first.setEnabled(false);prev.setEnabled(false);
            first.setAlpha(.45f);prev.setAlpha(.45f);
        }else{
            first.setOnClickListener(v->renderPrayerCheck(0,true));
            final int pi=idx-1;
            prev.setOnClickListener(v->renderPrayerCheck(pi,true));
        }

        if(idx>=total-1){
            next.setEnabled(false);
            next.setAlpha(.45f);
        }else{
            final int ni=idx+1;
            next.setOnClickListener(v->renderPrayerCheck(ni,true));
        }

        LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,dp(48),1);
        LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(0,dp(48),1);b.setMargins(dp(6),0,0,0);
        LinearLayout.LayoutParams c=new LinearLayout.LayoutParams(0,dp(48),1);c.setMargins(dp(6),0,0,0);

        nav.addView(first,a);nav.addView(prev,b);nav.addView(next,c);

        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);
        np.setMargins(0,0,0,dp(7));
        page.addView(nav,np);
    }

    private void addPrayerCheckExplanation(JSONObject q,int selected,int correct,int idx,int total){
        LinearLayout result=card(selected==correct?(dark?Color.rgb(36,60,48):C_GOOD_BG):(dark?Color.rgb(68,42,42):C_BAD_BG));
        result.addView(kicker(selected==correct?"ВЕРНО":"НУЖНО УТОЧНИТЬ",selected==correct?C_GOOD:C_BAD));
        JSONArray opts=q.optJSONArray("options"),ex=q.optJSONArray("explanations");
        if(opts!=null&&correct>=0&&correct<opts.length())result.addView(text("Правильный ответ: "+opts.optString(correct),16,ink(),true));

        LinearLayout details=card(panel());
        details.addView(kicker("РАЗБОР ВСЕХ ВАРИАНТОВ",C_BLUE));
        if(opts!=null){
            for(int i=0;i<opts.length();i++){
                LinearLayout item=newSurface(i==correct?sageSoft():panel(),16,12,1);
                item.addView(text((i==correct?"✓ ":"")+(i+1)+". "+opts.optString(i),14.8f,ink(),i==correct));
                if(ex!=null&&i<ex.length())item.addView(text(ex.optString(i),13.6f,muted(),false));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(5),0,dp(5));details.addView(item,lp);
            }
        }

        String src=q.optString("source");
        if(!src.isEmpty())sectionCard("Источник",src,panel(),C_SAGE);

        Button next=action(idx<total-1?"Следующий вопрос":"Показать результат",Color.rgb(112,96,134));
        final int ni=idx+1;
        next.setOnClickListener(v->{if(ni<total)renderPrayerCheck(ni,true);else renderPrayerCheckResult(true);});
        page.addView(next);
    }

    private void renderPrayerCheckResult(boolean push){
        JSONArray a=arr("prayer_check.json");
        clear("prayerCheckResult","",push);currentSection="quiz";appTop();
        int answered=prayerCheckAnsweredCount(),correct=prayerCheckCorrectCount(),total=a.length();
        int pct=answered==0?0:correct*100/answered;
        header("Проверка понимания","Результат нужен не для оценки молитвы, а чтобы понять, какие смыслы курса ещё стоит повторить.");
        LinearLayout score=card(sageSoft());
        score.addView(kicker("ИТОГ",C_SAGE));
        score.addView(text(correct+" из "+answered+" верно",27,ink(),true));
        score.addView(text("Точность по отвеченным вопросам: "+pct+"%",14,muted(),false));

        if(answered<total){
            Button cont=action("Продолжить · осталось "+(total-answered),Color.rgb(112,96,134));
            cont.setOnClickListener(v->renderPrayerCheck(nextPrayerCheckIndex(),true));page.addView(cont);
        }else{
            LinearLayout done=card(panel());
            done.addView(text("Все "+total+" ситуаций пройдены.",17,ink(),true));
            done.addView(text("Если какой-то вопрос оказался трудным, лучше вернуться к соответствующему этапу курса, а не просто запоминать правильную кнопку.",13.8f,muted(),false));
        }

        Button errors=outline("Повторить «Ошибки сердца»");
        errors.setOnClickListener(v->renderPrayerErrorsHub(true));page.addView(errors,new LinearLayout.LayoutParams(-1,dp(54)));

        Button levels=outline("К уровням викторины");
        levels.setOnClickListener(v->renderPrayerQuizHub(true));
        page.addView(levels,new LinearLayout.LayoutParams(-1,dp(54)));

        Button reset=outline("Пройти базовый уровень заново");
        reset.setOnClickListener(v->{prefs.edit().remove("prayer_check_answered").remove("prayer_check_correct").remove("prayer_check_last_idx").apply();renderPrayerCheck(0,true);});
        page.addView(reset,new LinearLayout.LayoutParams(-1,dp(54)));
    }

    private int seenPrayerErrorCount(){
        return prefs.getStringSet("prayer_errors_seen",new HashSet<>()).size();
    }

    private void markPrayerErrorSeen(int idx){
        HashSet<String> seen=new HashSet<>(prefs.getStringSet("prayer_errors_seen",new HashSet<>()));
        seen.add(String.valueOf(idx));
        prefs.edit().putStringSet("prayer_errors_seen",seen).putInt("prayer_error_last_idx",idx).apply();
    }

    private void renderPrayerErrorsHub(boolean push){
        clearActiveFlow();clear("prayerErrorsHub","",push);currentSection="prayerSecrets";appTop();
        JSONArray a=arr("prayer_heart_errors.json");
        header("Ошибки сердца в молитве","Это не список для самоуничижения. Цель — заметить, где внешнее действие оторвалось от внутреннего смысла, и спокойно вернуть сердце.");
        LinearLayout intro=card(sageSoft());
        intro.addView(kicker("ТРИ НАПРАВЛЕНИЯ",C_SAGE));
        intro.addView(text("Что именно нужно возвращать",19,ink(),true));
        intro.addView(text("1. Беречь сердце от страстей, васваса и беспорядочных мыслей.\n\n2. Обращаться к Аллаху с муракаба (осознанием Его наблюдения).\n\n3. Обращаться к смыслам речи Аллаха и каждого действия молитвы.",14.4f,ink(),false));
        intro.addView(text("Ибн аль-Каййим, «Асрар ас-саля»: три степени обращения в молитве.",12.8f,muted(),false));

        int seen=seenPrayerErrorCount();
        LinearLayout progress=card(panel());
        progress.addView(kicker("ПРОГРЕСС",C_BAD));
        progress.addView(text(seen+" из "+a.length()+" ситуаций разобрано",16,ink(),true));
        progress.addView(progressBar(a.length()==0?0:Math.min(100,seen*100/a.length()),C_BAD),new LinearLayout.LayoutParams(-1,dp(9)));

        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);if(o==null)continue;
            final int idx=i;
            courseStep(String.format(Locale.ROOT,"%02d",i+1),o.optString("title"),o.optString("stage"),C_BAD,()->renderPrayerError(idx,true),false);
        }
    }

    private void renderPrayerError(int idx,boolean push){
        JSONArray a=arr("prayer_heart_errors.json");if(a.length()==0)return;
        if(idx<0||idx>=a.length())idx=0;
        markPrayerErrorSeen(idx);
        clear("prayerError",String.valueOf(idx),push);currentSection="prayerSecrets";appTop();
        JSONObject o=a.optJSONObject(idx);if(o==null)return;
        add(kicker("СИТУАЦИЯ "+(idx+1)+" ИЗ "+a.length(),C_BAD));
        header(o.optString("title"),o.optString("stage"));

        sectionCard("Внешне",o.optString("outward"),panel(),C_BLUE);
        sectionCard("Что потерялось внутри",o.optString("hidden"),dark?Color.rgb(61,43,43):C_BAD_BG,C_BAD);
        sectionCard("Почему это важно",o.optString("why"),sandSoft(),Color.rgb(145,104,42));
        sectionCard("Как распознать",o.optString("notice"),blueSoft(),C_BLUE);
        sectionCard("Что вернуть в сердце",o.optString("return_to"),sageSoft(),C_SAGE);

        LinearLayout p=card(sageSoft());
        p.addView(kicker("ОДНА ПРАКТИКА",C_SAGE));
        p.addView(text(o.optString("practice"),16,ink(),true));
        p.addView(text("Не пытайтесь исправлять все ошибки одновременно. Возьмите эту одну ситуацию в ближайший намаз.",13.2f,muted(),false));

        sectionCard("Источник",o.optString("source"),panel(),C_SAGE);

        LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);nav.setPadding(0,dp(8),0,0);
        if(idx>0){Button prev=outline("← Предыдущая");final int pi=idx-1;prev.setOnClickListener(v->renderPrayerError(pi,true));nav.addView(prev,new LinearLayout.LayoutParams(0,dp(54),1));}
        Button next=outline(idx<a.length()-1?"Следующая →":"К списку");final int ni=idx+1;
        next.setOnClickListener(v->{if(ni<a.length())renderPrayerError(ni,true);else renderPrayerErrorsHub(true);});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(54),1);lp.setMargins(idx>0?dp(8):0,0,0,0);nav.addView(next,lp);page.addView(nav);
    }

    private void addPrayerReadingNotes(JSONObject o){
        JSONArray notes=o.optJSONArray("reading_notes");
        if(notes==null||notes.length()==0)return;
        LinearLayout box=card(panel());
        for(int i=0;i<notes.length();i++){
            JSONObject note=notes.optJSONObject(i);
            if(note==null)continue;
            String title=note.optString("title");
            String body=note.optString("body");
            if(title.isEmpty()||body.isEmpty())continue;
            Button toggle=outline(title+"   ↓");
            toggle.setTextSize(sz(15f));
            toggle.setAllCaps(false);
            toggle.setSingleLine(false);
            toggle.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,i==0?0:dp(8),0,0);
            box.addView(toggle,lp);
            LinearLayout holder=newSurface(blueSoft(),17,13,1);
            holder.setVisibility(View.GONE);
            addParagraphs(holder,body,14.4f);
            box.addView(holder);
            toggle.setOnClickListener(v->toggleInline(holder,toggle,title+"   ↓",title+"   ↑"));
        }
    }

    private void addPrayerWordMap(JSONObject o){
        JSONArray words=o.optJSONArray("word_map");
        if(words==null||words.length()==0)return;

        LinearLayout box=card(lavSoft());
        box.addView(kicker("ПОЛНЫЙ РАЗБОР СЛОВ",Color.rgb(112,96,134)));
        box.addView(text("Нажмите на слово или фразу, чтобы открыть буквальный смысл, подробное объяснение, учебный пример и применение. Повторное нажатие скрывает разбор.",13.4f,muted(),false));

        String lastGroup="";
        for(int i=0;i<words.length();i++){
            JSONObject w=words.optJSONObject(i);if(w==null)continue;

            String group=w.optString("group");
            if(!group.isEmpty()&&!group.equals(lastGroup)){
                TextView groupTitle=text(group.toUpperCase(Locale.ROOT),12.2f,C_SAGE,true);
                groupTitle.setLetterSpacing(.055f);
                LinearLayout.LayoutParams glp=new LinearLayout.LayoutParams(-1,-2);
                glp.setMargins(0,lastGroup.isEmpty()?dp(12):dp(20),0,dp(6));
                box.addView(groupTitle,glp);
                lastGroup=group;
            }

            String phrase=w.optString("phrase");
            Button toggle=outline(phrase+"   ↓");
            toggle.setTextSize(sz(15f));
            toggle.setAllCaps(false);
            toggle.setSingleLine(false);
            toggle.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);

            LinearLayout detail=newSurface(dark?Color.rgb(44,40,49):Color.rgb(249,247,251),18,14,1);
            detail.setVisibility(View.GONE);

            String arabic=w.optString("arabic");
            if(!arabic.isEmpty()){
                TextView ar=text(arabic,24f,ink(),true);
                ar.setTypeface(Typeface.create("serif",Typeface.BOLD));
                ar.setGravity(Gravity.CENTER_HORIZONTAL);
                ar.setTextDirection(View.TEXT_DIRECTION_RTL);
                LinearLayout.LayoutParams alp=new LinearLayout.LayoutParams(-1,-2);
                alp.setMargins(0,0,0,dp(8));
                detail.addView(ar,alp);
            }

            detail.addView(kicker("БУКВАЛЬНЫЙ СМЫСЛ",Color.rgb(112,96,134)));
            detail.addView(text(w.optString("meaning"),14.8f,ink(),true));

            String deeper=w.optString("detail");
            if(!deeper.isEmpty()){
                TextView t1=text("Подробнее",13,C_BLUE,true);t1.setPadding(0,dp(10),0,dp(2));detail.addView(t1);
                detail.addView(text(deeper,14.4f,ink(),false));
            }

            String example=w.optString("example");
            if(!example.isEmpty()){
                TextView t2=text("Реальный пример · учебное объяснение",13,Color.rgb(145,104,42),true);t2.setPadding(0,dp(10),0,dp(2));detail.addView(t2);
                detail.addView(text(example,14.4f,ink(),false));
            }

            String application=w.optString("application");
            if(!application.isEmpty()){
                TextView t3=text("Как применять этот смысл в молитве",13,C_SAGE,true);t3.setPadding(0,dp(10),0,dp(2));detail.addView(t3);
                detail.addView(text(application,14.4f,ink(),false));
            }

            String heart=w.optString("heart");
            if(!heart.isEmpty()){
                TextView t4=text("Что должно быть в сердце",13,Color.rgb(112,96,134),true);t4.setPadding(0,dp(10),0,dp(2));detail.addView(t4);
                detail.addView(text(heart,14.4f,ink(),false));
            }

            toggle.setMinHeight(dp(58));
            box.addView(toggle,new LinearLayout.LayoutParams(-1,-2));
            LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(-1,-2);
            dlp.setMargins(0,dp(5),0,dp(9));
            box.addView(detail,dlp);
            toggle.setOnClickListener(v->toggleInline(detail,toggle,phrase+"   ↓",phrase+"   ↑"));
        }
    }


    private void addPrayerMeaningDetails(JSONObject o){
        LinearLayout box=card(panel());
        box.addView(kicker("СМЫСЛ И СОСТОЯНИЕ СЕРДЦА",Color.rgb(145,104,42)));
        Button toggle=outline("Раскрыть смысл   ↓");box.addView(toggle,new LinearLayout.LayoutParams(-1,dp(54)));
        LinearLayout holder=newSurface(sandSoft(),18,14,1);holder.setVisibility(View.GONE);
        holder.addView(text("Внутренний смысл",13,Color.rgb(145,104,42),true));addParagraphs(holder,o.optString("meaning"),14.5f);
        holder.addView(text("Состояние сердца",13,C_SAGE,true));addParagraphs(holder,o.optString("heart"),14.5f);
        holder.addView(text("К чему это призывает",13,Color.rgb(112,96,134),true));addParagraphs(holder,o.optString("calls_to"),14.5f);
        holder.addView(text("О чём размышлять",13,C_BLUE,true));addParagraphs(holder,o.optString("reflect"),14.5f);
        box.addView(holder);
        toggle.setOnClickListener(v->toggleInline(holder,toggle,"Раскрыть смысл   ↓","Скрыть смысл   ↑"));
    }

    private void addPrayerMistake(JSONObject o){
        String mistake=o.optString("mistake");if(mistake.isEmpty())return;
        LinearLayout box=card(dark?Color.rgb(61,43,43):C_BAD_BG);
        box.addView(kicker("ТИПИЧНАЯ ПОТЕРЯ СМЫСЛА",C_BAD));
        Button toggle=outline("Показать ошибку   ↓");box.addView(toggle,new LinearLayout.LayoutParams(-1,dp(52)));
        LinearLayout holder=newSurface(panel(),17,13,1);holder.setVisibility(View.GONE);addParagraphs(holder,mistake,14.3f);box.addView(holder);
        toggle.setOnClickListener(v->toggleInline(holder,toggle,"Показать ошибку   ↓","Скрыть ошибку   ↑"));
    }

    private void addPrayerSources(JSONObject o){
        LinearLayout box=card(panel());
        box.addView(kicker("ИСТОЧНИКИ И ОПОРА",C_SAGE));
        Button toggle=outline("Открыть источники   ↓");box.addView(toggle,new LinearLayout.LayoutParams(-1,dp(52)));
        LinearLayout holder=newSurface(blueSoft(),17,13,1);holder.setVisibility(View.GONE);
        holder.addView(text("Источник смыслового разбора",13,C_SAGE,true));addParagraphs(holder,o.optString("source"),13.8f);
        JSONArray ev=o.optJSONArray("evidence");
        if(ev!=null&&ev.length()>0){
            holder.addView(text("Хадисная и текстовая опора",13,C_BLUE,true));
            for(int i=0;i<ev.length();i++)holder.addView(text("• "+ev.optString(i),13.8f,ink(),false));
        }
        holder.addView(text("Учебные примеры",13,Color.rgb(145,104,42),true));
        holder.addView(text("Примеры в пословном разборе составлены внутри курса для объяснения смысла. Они не являются цитатами Ибн аль-Каййима или хадисами.",13.3f,muted(),false));
        box.addView(holder);
        toggle.setOnClickListener(v->toggleInline(holder,toggle,"Открыть источники   ↓","Скрыть источники   ↑"));
    }


    private void renderPrayerSecretLesson(int idx,boolean push){
        JSONArray data=arr("prayer_secrets.json");
        if(data.length()==0)return;
        if(idx<0||idx>=data.length())idx=0;
        markPrayerSecretSeen(idx);
        clear("prayerSecretLesson",String.valueOf(idx),push);currentSection="prayerSecrets";appTop();
        JSONObject o=data.optJSONObject(idx);if(o==null)return;

        int visibleTotal=Math.max(0,data.length()-1);
        TextView step=kicker(idx==0?"СЕРДЦЕ МОЛИТВЫ":"ШАГ "+idx+" ИЗ "+visibleTotal,Color.rgb(145,104,42));add(step);
        header(o.optString("title"),o.optString("subtitle"));
        LinearLayout bar=card(panel());
        bar.addView(text("Курс «Тайны молитвы»",13,muted(),false));
        int progressValue=idx<=0?0:(visibleTotal==0?0:Math.min(100,idx*100/visibleTotal));
        bar.addView(progressBar(progressValue,Color.rgb(145,104,42)),new LinearLayout.LayoutParams(-1,dp(9)));

        sectionCard("Что происходит",o.optString("action"),blueSoft(),C_BLUE);
        String words=o.optString("words");
        if(!words.isEmpty())sectionCard("Фраза целиком",words,panel(),Color.rgb(112,96,134));
        addPrayerReadingNotes(o);
        addPrayerWordMap(o);
        addPrayerMeaningDetails(o);
        addPrayerMistake(o);
        addPrayerSources(o);

        if(o.optBoolean("open_fatiha",false)){
            Button f=action("Открыть полный разбор Аль-Фатихи",C_SAGE);
            f.setOnClickListener(v->renderMindHub(true));page.addView(f);
        }

        page.addView(contentActions("",prayerSecretShareText(o),false));

        LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);nav.setPadding(0,dp(8),0,0);
        if(idx>1){Button prev=outline("← Предыдущий");final int pi=idx-1;prev.setOnClickListener(v->renderPrayerSecretLesson(pi,true));nav.addView(prev,new LinearLayout.LayoutParams(0,dp(54),1));}
        Button next=outline(idx<data.length()-1?"Следующий →":"К содержанию");final int ni=idx+1;
        next.setOnClickListener(v->{if(ni<data.length())renderPrayerSecretLesson(ni,true);else renderPrayerSecretsHub(true);});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(54),1);lp.setMargins(idx>1?dp(8):0,0,0,0);nav.addView(next,lp);page.addView(nav);
    }

    private void renderMindHub(boolean push){
        markPrimaryLearningTrack("mind");
        clearActiveFlow();clear("mindHub","",push);currentSection="mind";appTop();
        header("Осознанное чтение Аль-Фатихи","Пять последовательных разделов: понять слова, увидеть связь аятов, распознать ошибки, проверить понимание и закрепить материал.");

        LinearLayout intro=card(sandSoft());
        intro.addView(kicker("ВАЖНОЕ ПРЕДИСЛОВИЕ",Color.rgb(145,104,42)));
        intro.addView(text("Зачем читать Аль-Фатиху осознанно",20.5f,ink(),true));
        intro.addView(text("Почему важно не только произносить слова, но понимать, признавать сердцем и действительно обращаться к Аллаху.",14,muted(),false));
        intro.setOnClickListener(v->renderIntro(true));

        if(seenMindCount()>0||!prefs.getString("mind_course_screen","").isEmpty()){
            LinearLayout resume=card(sageSoft());
            resume.addView(kicker("ПРОДОЛЖИТЬ",C_SAGE));
            resume.addView(text(mindCourseResumeLine(),18,ink(),true));
            Button b=action("Продолжить курс",C_SAGE);b.setOnClickListener(v->continueMindCourse());resume.addView(b);
        }

        courseStep("01","Разбор Аль-Фатихи","8 частей. В каждом уроке: слова, глубокий смысл, состояние сердца, обязанность, ошибка и связи с молитвой.",C_BLUE,()->renderMindLesson(0,true),false);
        courseStep("02","Как связаны аяты","7 смысловых переходов: как хвала, господство, милость, поклонение, помощь и просьба о прямом пути образуют одну последовательность.",Color.rgb(145,104,42),()->renderMindConnections(true),false);
        courseStep("03","Ошибки и применение","Ошибки осознанного чтения и жизненные ситуации собраны в одном месте без дублирования основного разбора.",Color.rgb(151,92,74),()->renderMindApplicationsHub(true),false);
        courseStep("04","Проверка понимания",modeCount("mind_quick")+" заданий разных типов: ситуации, неточности, сопоставления и самостоятельные ответы.",C_BLUE,()->openMindAssessment("mind_quick"),false);
        boolean lock=seenMindCount()<8;
        courseStep("05","Итоговый экзамен",lock?("Откроется после разбора всех 8 частей · сейчас "+seenMindCount()+"/8."):modeCount("mind_exam")+" заданий по смыслу, связям, состоянию сердца и применению.",Color.rgb(145,104,42),this::openMindExam,lock);

        Button training=outline("Тренировка чтения вне намаза");
        training.setOnClickListener(v->renderMindReadingTraining(Math.max(1,Math.min(5,prefs.getInt("mind_practice_level",1))),Math.max(0,Math.min(7,prefs.getInt("mind_practice_idx",0))),true));
        page.addView(training,new LinearLayout.LayoutParams(-1,dp(54)));
    }


    private void courseStep(String n,String title,String sub,int accent,Runnable go,boolean locked){LinearLayout c=card(panel());LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);TextView num=text(n,15,dark?blend(accent,Color.WHITE,.45f):accent,true);num.setGravity(Gravity.CENTER);num.setBackground(solidBg(dark?blend(accent,Color.BLACK,.58f):blend(accent,Color.WHITE,.82f),14,line()));row.addView(num,new LinearLayout.LayoutParams(dp(48),dp(48)));LinearLayout tx=new LinearLayout(this);tx.setOrientation(LinearLayout.VERTICAL);tx.setPadding(dp(12),0,0,0);tx.addView(text(title,18,ink(),true));tx.addView(text(sub,13.5f,muted(),false));row.addView(tx,new LinearLayout.LayoutParams(0,-2,1));c.addView(row);c.setAlpha(locked ? .68f : 1f);c.setOnClickListener(v->go.run());}
    private String[][] slowPrompts(){return new String[][]{
      {"Какую хвалу я сейчас действительно обращаю к Аллаху? Замечаю ли я Его совершенство и хотя бы одно благо, которое обычно воспринимаю как привычное?","Признать, что благо не возникло само по себе, благодарить Аллаха и не произносить хвалу как пустую привычную формулу."},
      {"Я произношу имена милости. В какой милости Аллаха я особенно нуждаюсь сейчас — в прощении, исправлении, принятии поклонения или благом исходе?","Не отчаиваться в милости Аллаха, обращаться к Нему с надеждой и искать Его милости через покаяние и поклонение."},
      {"Если бы мне пришлось отвечать за мои дела, что я хотел бы исправить уже сегодня? Как этот намаз выглядит перед Днём расчёта?","Помнить об ответственности перед Аллахом, исправлять поступки сейчас и относиться к поклонению серьёзно, а не формально."},
      {"Для Кого я сейчас стою в намазе? Есть ли в сердце что-то, что отвлекает меня от искреннего поклонения Аллаху одному?","Возвращать намерение к Аллаху, очищать поклонение от показного и не превращать намаз в одни движения."},
      {"В чём прямо сейчас я особенно нуждаюсь в помощи Аллаха — в самом намазе, в оставлении греха, в терпении, знании или стойкости?","Не полагаться только на себя: просить помощи Аллаха и признавать свою зависимость от Него даже в совершении благого."},
      {"Где именно мне сегодня нужно наставление: что узнать, что принять, что сделать, что оставить или в чём укрепиться?","Искать руководство Аллаха не только как информацию, а принимать истину, поступать по ней и просить стойкости."},
      {"Чей путь я прошу для себя? Хочу ли я только знать истину — или действительно жить так, как живут те, кого Аллах облагодетельствовал?","Соединять веру, знание и повиновение; стремиться не к собственному удобному пути, а к пути тех, кто следует истине."},
      {"Есть ли истина, которую я уже знаю, но откладываю? И нет ли у меня действий или суждений в религии без достаточного знания?","Соединять правильное знание с действием: не оставлять известную истину и не действовать в религии без руководства."}};}
    private LinearLayout practiceCard(String n,String title,String body,int tone,int accent){LinearLayout c=card(tone);LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.TOP);TextView x=text(n,14,accent,true);x.setGravity(Gravity.CENTER);x.setBackground(solidBg(panel(),13,line()));r.addView(x,new LinearLayout.LayoutParams(dp(42),dp(42)));LinearLayout t=new LinearLayout(this);t.setOrientation(LinearLayout.VERTICAL);t.setPadding(dp(11),0,0,0);t.addView(text(title,16,ink(),true));t.addView(text(body,14.5f,muted(),false));r.addView(t,new LinearLayout.LayoutParams(0,-2,1));c.addView(r);return c;}
    private void renderMindSlow(int idx,boolean push){JSONArray a=arr("mind_data.json");if(idx<0||idx>=a.length())idx=0;clear("mindSlow",String.valueOf(idx),push);currentSection="mind";appTop();JSONObject q=a.optJSONObject(idx);String[][] p=slowPrompts();header("Медленное чтение","Практика "+(idx+1)+" из "+a.length());LinearLayout ay=card(panel());ay.addView(kicker("АЯТ И ПЕРЕВОД",C_BLUE));ay.addView(text(q.optString("t"),21,ink(),true));ay.addView(text(q.optString("ru"),14.5f,muted(),false));practiceCard("1","Прочитай весь аят медленно","Прочитай аят целиком спокойно и без спешки, стараясь понимать, что ты сейчас произносишь.",panel(),C_SAGE);practiceCard("•","После аята остановись на 3–5 секунд","Ничего не произноси. Дай смыслу аята закрепиться в сознании, прежде чем переходить к следующему.",sandSoft(),Color.rgb(145,104,42));practiceCard("2","Размышляй над тем, что произнёс",p[idx][0],blueSoft(),C_BLUE);practiceCard("3","К чему меня обязывает этот смысл?",p[idx][1],sandSoft(),Color.rgb(145,104,42));practiceCard("4","Прочитай аят ещё раз","Повтори его медленно, уже удерживая смысл и практический вывод. Затем переходи к следующему аяту.",sageSoft(),C_SAGE);page.addView(contentActions("",q.optString("t")+"\n"+q.optString("ru")+"\n\n"+p[idx][0]+"\n\n"+p[idx][1],false));LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);if(idx>0){Button b=outline("← Назад");int x=idx-1;b.setOnClickListener(v->renderMindSlow(x,true));nav.addView(b,new LinearLayout.LayoutParams(0,dp(54),1));}Button n=outline(idx==a.length()-1?"Завершить":"Следующий аят →");int x=idx+1;n.setOnClickListener(v->{if(x<a.length())renderMindSlow(x,true);else renderMindHub(true);});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(54),1);if(idx>0)lp.setMargins(dp(8),0,0,0);nav.addView(n,lp);page.addView(nav);}
    private void renderMindStages(int idx,int stage,boolean push){JSONArray a=arr("mind_data.json");if(idx<0||idx>=a.length())idx=0;if(stage<1||stage>4)stage=1;clear("mindStages",idx+":"+stage,push);currentSection="mind";appTop();JSONObject q=a.optJSONObject(idx);header("Тренировка без подсказок","Этап "+stage+" из 4 · часть "+(idx+1)+" из "+a.length());LinearLayout c=card(panel());c.addView(kicker("ПРОЧИТАЙ ОСОЗНАННО",C_BLUE));c.addView(text(q.optString("t"),21,ink(),true));if(stage==1){c.addView(text(q.optString("ru"),14,muted(),false));c.addView(text(q.optString("heart"),14.5f,ink(),false));}else if(stage==2){c.addView(text(q.optString("ru"),14,muted(),false));c.addView(text("Ключ: "+q.optString("prompt"),14.5f,ink(),true));}else if(stage==3){JSONArray w=q.optJSONArray("words");StringBuilder z=new StringBuilder();for(int i=0;w!=null&&i<Math.min(2,w.length());i++){JSONArray e=w.optJSONArray(i);if(i>0)z.append(" · ");z.append(e.optString(0)).append(" — ").append(e.optString(1));}c.addView(text(z.toString(),14.5f,ink(),false));}else c.addView(text("Произнеси эту часть самостоятельно и удержи её смысл без подсказки. Затем проверь себя.",14.5f,ink(),false));page.addView(contentActions("",lessonShareText(q),false));int fi=idx,fs=stage;LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);Button prev=outline("← Назад");prev.setOnClickListener(v->{if(fi>0)renderMindStages(fi-1,fs,true);else if(fs>1)renderMindStages(a.length()-1,fs-1,true);else renderMindHub(true);});nav.addView(prev,new LinearLayout.LayoutParams(0,dp(54),1));Button next=outline(stage==4&&idx==a.length()-1?"Завершить":"Далее →");next.setOnClickListener(v->{if(fi<a.length()-1)renderMindStages(fi+1,fs,true);else if(fs<4)renderMindStages(0,fs+1,true);else renderMindHub(true);});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(54),1);lp.setMargins(dp(8),0,0,0);nav.addView(next,lp);page.addView(nav);}

    private void renderMindConnections(boolean push){
        rememberMindCourse("connections","","Как связаны аяты");
        clear("mindConnections","",push);currentSection="mind";appTop();
        header("Как связаны аяты","Архитектура Аль-Фатихи: каждый следующий смысл продолжает предыдущий и подготавливает просьбу о прямом пути.");
        String[] nodes={"Хвала","Господство Аллаха","Милость","День воздаяния","Поклонение","Просьба о помощи","Прямой путь","Описание пути и защита"};
        LinearLayout map=card(sageSoft());map.addView(kicker("АРХИТЕКТУРА СУРЫ",C_SAGE));
        for(int i=0;i<nodes.length;i++){
            LinearLayout row=newSurface(panel(),15,9,1);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
            TextView n=text(String.valueOf(i+1),12,C_SAGE,true);n.setGravity(Gravity.CENTER);n.setBackground(solidBg(sageSoft(),11,line()));row.addView(n,new LinearLayout.LayoutParams(dp(34),dp(34)));
            TextView label=text(nodes[i],14.2f,ink(),i==0||i==nodes.length-1);label.setPadding(dp(9),0,0,0);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            map.addView(row,new LinearLayout.LayoutParams(-1,dp(48)));
            if(i<nodes.length-1){TextView arrow=text("↓",15,muted(),false);arrow.setGravity(Gravity.CENTER);map.addView(arrow,new LinearLayout.LayoutParams(-1,dp(19)));}
        }
        JSONArray data=arr("mind_connections.json");
        for(int i=0;i<data.length();i++){
            JSONObject o=data.optJSONObject(i);if(o==null)continue;final int index=i;
            LinearLayout c=card(panel());c.addView(kicker("СВЯЗЬ "+(i+1)+" ИЗ "+data.length(),i%2==0?C_BLUE:C_SAGE));
            c.addView(text(o.optString("from")+"  →  "+o.optString("to"),17.5f,ink(),true));
            c.addView(text(o.optString("summary"),14.2f,muted(),false));
            Button more=outline(o.optString("question")+"   ↓");more.setTextSize(sz(13.2f));more.setAllCaps(false);more.setSingleLine(false);more.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);c.addView(more,new LinearLayout.LayoutParams(-1,dp(64)));
            LinearLayout detail=newSurface(i%2==0?blueSoft():sageSoft(),17,13,1);detail.setVisibility(View.GONE);addParagraphs(detail,o.optString("detail"),14.4f);
            detail.addView(text("Для чтения",12.5f,i%2==0?C_BLUE:C_SAGE,true));detail.addView(text(o.optString("practice"),14.2f,ink(),false));
            detail.addView(text("Источник: "+o.optString("src"),12.2f,muted(),false));
            detail.addView(contentActions("connection:"+i,o.optString("question")+"\n\n"+o.optString("detail")+"\n\n"+o.optString("practice")+"\n\nИсточник: "+o.optString("src"),true));c.addView(detail);
            more.setOnClickListener(v->{markSavedSet("mind_connections_seen",String.valueOf(index));toggleInline(detail,more,o.optString("question")+"   ↓","Скрыть разбор   ↑");});
        }
    }


    private void addIndexedNavigation(int idx,int total,String screen){
        LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);nav.setPadding(0,dp(8),0,0);
        Button prev=outline("← Предыдущая");prev.setEnabled(idx>0);prev.setAlpha(idx>0?1f:.45f);final int pi=idx-1;if(idx>0)prev.setOnClickListener(v->{if("mindMistakes".equals(screen))renderMindMistakes(pi,true);else renderMindLife(pi,true);});nav.addView(prev,new LinearLayout.LayoutParams(0,dp(52),1));
        Button next=outline(idx==total-1?"В содержание":"Следующая →");final int ni=idx+1;next.setOnClickListener(v->{if(ni>=total)renderMindHub(true);else if("mindMistakes".equals(screen))renderMindMistakes(ni,true);else renderMindLife(ni,true);});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(52),1);lp.setMargins(dp(8),0,0,0);nav.addView(next,lp);page.addView(nav);
    }

    private void renderMindApplicationsHub(boolean push){
        clearActiveFlow();clear("mindApplications","",push);currentSection="mind";appTop();
        int mistakes=modeCount("mind_mistakes"),life=modeCount("mind_life");
        header("Ошибки и применение","Два практических блока: что искажает осознанное чтение и как смыслы Аль-Фатихи работают в обычной жизни.");

        LinearLayout a=card(dark?Color.rgb(61,43,43):C_BAD_BG);
        a.addView(kicker("ОШИБКИ",C_BAD));
        a.addView(text("Ошибки осознанного чтения",20,ink(),true));
        a.addView(text(mistakes+" ситуаций · пройдено "+Math.min(mistakes,savedSetCount("mind_mistakes_answered"))+"/"+mistakes,13.8f,muted(),false));
        a.addView(text("Не просто найти неверный вариант, а понять, где язык и сердце расходятся.",14,ink(),false));
        Button ab=action("Разобрать ошибки",C_BAD);ab.setOnClickListener(v->renderMindMistakes(0,true));a.addView(ab);

        LinearLayout b=card(sageSoft());
        b.addView(kicker("ПРИМЕНЕНИЕ В ЖИЗНИ",C_SAGE));
        b.addView(text("Жизненные ситуации",20,ink(),true));
        b.addView(text(life+" ситуаций · пройдено "+Math.min(life,savedSetCount("mind_life_answered"))+"/"+life,13.8f,muted(),false));
        b.addView(text("Испытание, благо, страх, решение, помощь людей и другие случаи — какой смысл Аль-Фатихи должен менять реакцию.",14,ink(),false));
        Button bb=action("Открыть ситуации",C_SAGE);bb.setOnClickListener(v->renderMindLife(0,true));b.addView(bb);
    }

    private void renderMindMistakes(int idx,boolean push){renderMindScenario("mindMistakes","mind_mistakes.json","Ошибки осознанного чтения","Ситуация → ваш ответ → подробный разбор. Варианты намеренно близки по смыслу.","mind_mistakes",idx,push);}
    private void renderMindLife(int idx,boolean push){renderMindScenario("mindLife","mind_life.json","Жизненные ситуации","Определите, какой смысл Аль-Фатихи особенно важен и как применить его без крайностей.","mind_life",idx,push);}

    private void saveMindScenarioAnswer(String prefix,String id,boolean ok){
        HashSet<String> answered=new HashSet<>(prefs.getStringSet(prefix+"_answered",new HashSet<>()));answered.add(id);
        HashSet<String> wrong=new HashSet<>(prefs.getStringSet(prefix+"_wrong",new HashSet<>()));if(ok)wrong.remove(id);else wrong.add(id);
        prefs.edit().putStringSet(prefix+"_answered",answered).putStringSet(prefix+"_wrong",wrong).apply();
    }

    private void renderMindScenario(String screen,String file,String title,String sub,String prefix,int idx,boolean push){
        JSONArray data=arr(file);if(data.length()==0){toast("Нет данных для этого раздела");renderMindHub(push);return;}if(idx<0||idx>=data.length())idx=0;clear(screen,String.valueOf(idx),push);currentSection="mind";appTop();header(title,sub);
        if(activeFlowKind.isEmpty())rememberMindCourse("mindMistakes".equals(screen)?"mistakes":"life",String.valueOf(idx),title+" · "+(idx+1)+" из "+data.length());
        ProgressBar pb=progressBar((idx+1)*100/data.length(),C_SAGE);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(8));pp.setMargins(0,0,0,dp(8));page.addView(pb,pp);
        JSONObject q=data.optJSONObject(idx);LinearLayout situation=card(sandSoft());situation.addView(kicker("СИТУАЦИЯ "+(idx+1)+" ИЗ "+data.length(),Color.rgb(145,104,42)));situation.addView(text(q.optString("title"),19,ink(),true));addParagraphs(situation,q.optString("situation"),14.7f);
        LinearLayout qc=card(panel());qc.addView(text(q.optString("question"),19,ink(),true));JSONArray opts=q.optJSONArray("opts");ArrayList<ChoiceView> choices=new ArrayList<>();final boolean[] locked={false};final int currentIdx=idx;
        for(int i=0;i<opts.length();i++){
            ChoiceView cv=choice(i,opts.optString(i),false);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(5),0,dp(5));qc.addView(cv.root,lp);choices.add(cv);final int selected=i;
            cv.root.setOnClickListener(v->{
                if(locked[0])return;locked[0]=true;int correct=q.optInt("a",-1);boolean ok=selected==correct;
                for(ChoiceView x:choices){renderChoice(x,x.index==selected,x.index==correct,x.index==selected&&!ok);x.root.setOnClickListener(null);}saveMindScenarioAnswer(prefix,q.optString("id",String.valueOf(currentIdx)),ok);record(prefix,q,ok);
                LinearLayout result=card(ok?(dark?Color.rgb(36,60,48):C_GOOD_BG):(dark?Color.rgb(64,42,41):C_BAD_BG));result.addView(text(ok?"✓ Верно":"✕ Есть неточность",18,ok?C_GOOD:C_BAD,true));addParagraphs(result,q.optString("why"),14.7f);
                LinearLayout take=newSurface(sageSoft(),16,12,1);take.addView(kicker("ПРАКТИЧЕСКИЙ ВЫВОД",C_SAGE));take.addView(text(q.optString("takeaway"),14.5f,ink(),false));result.addView(take);
                result.addView(text("Источник: "+q.optString("src"),12.3f,muted(),false));result.addView(contentActions(prefix+":"+q.optString("id"),q.optString("situation")+"\n\n"+q.optString("why")+"\n\n"+q.optString("takeaway")+"\n\nИсточник: "+q.optString("src"),true));
                Button next=action(answerNextLabel(prefix,q,currentIdx,data.length()),C_BLUE);next.setOnClickListener(x->{if(advanceActiveFlow(prefix,q))return;if(currentIdx+1<data.length()){if("mindMistakes".equals(screen))renderMindMistakes(currentIdx+1,true);else renderMindLife(currentIdx+1,true);}else renderMindHub(true);});result.addView(next);result.post(()->scroll.smoothScrollTo(0,Math.max(0,result.getTop()-dp(16))));
            });
        }
        qc.addView(contentActions("",q.optString("situation")+"\n\n"+q.optString("question"),false));
        if(idx>0){Button prev=outline("← Предыдущая ситуация");final int pi=idx-1;prev.setOnClickListener(v->{if("mindMistakes".equals(screen))renderMindMistakes(pi,true);else renderMindLife(pi,true);});page.addView(prev,new LinearLayout.LayoutParams(-1,dp(50)));}
    }

    private String[] practiceKeys(){return new String[]{"хвала","милость","Судный день","искренность","помощь","наставление","путь облагодетельствованных","знание и действие"};}
    private String[] practiceQuestions(){return new String[]{"Кого и за что ты сейчас восхваляешь?","В какой милости Аллаха ты нуждаешься?","Как нынешнее дело связано с предстоящим расчётом?","Кому одному направлено это поклонение?","В какой помощи Аллаха ты нуждаешься?","Что тебе нужно узнать, принять, сделать или оставить?","Чьим путём ты просишь вести тебя?","Какие две причины отклонения ты просишь удалить?"};}
    private String[] practicePartLabels(){return new String[]{"1. Хвала и господство","2. Милость","3. День воздаяния","4. Поклонение","5. Помощь","6. Прямой путь","7. Путь облагодетельствованных","8. Защита от отклонения"};}

    private void renderMindReadingTraining(int level,int idx,boolean push){
        if(level<1||level>5)level=1;if(idx<0||idx>7)idx=0;final int fl=level,fi=idx;clear("mindReadingTraining",level+":"+idx,push);currentSection="mind";prefs.edit().putInt("mind_practice_level",level).putInt("mind_practice_idx",idx).apply();appTop();
        String[] names={"Полная опора","Короткая подсказка","Вопрос","Без подсказок","Вся Аль-Фатиха"};
        rememberMindCourse("training",level+":"+idx,"Тренировка чтения · уровень "+level);
        header("Тренировка чтения вне намаза","Уровень "+level+" из 5 · "+names[level-1]+". Полезные функции прежних упражнений объединены в один последовательный тренажёр.");
        LinearLayout levels=new LinearLayout(this);levels.setOrientation(LinearLayout.HORIZONTAL);for(int i=1;i<=5;i++){Button b=outline(String.valueOf(i));b.setTextSize(sz(13));if(i==level)b.setBackground(surfaceBg(sageSoft(),sageSoft(),14,C_SAGE));final int target=i;b.setOnClickListener(v->renderMindReadingTraining(target,0,true));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);if(i>1)lp.setMargins(dp(5),0,0,0);levels.addView(b,lp);}page.addView(levels);
        LinearLayout guide=card(blueSoft());guide.addView(kicker("КАК РАБОТАТЬ",C_BLUE));String guideText=level==1?"Перед чтением посмотрите основной смысл и нужное состояние сердца. Затем произнесите часть, удерживая их вместе.":level==2?"Перед чтением виден только короткий ключ. Раскройте его смысл самостоятельно.":level==3?"Ответьте сердцем на один вопрос, затем произнесите часть с этим осознанием.":level==4?"Произнесите часть и восстановите её смысл самостоятельно. Проверку откройте только после чтения.":"Прочитайте всю Аль-Фатиху последовательно без смысловых подсказок. После завершения оцените внимание.";guide.addView(text(guideText,14.5f,ink(),false));
        JSONArray data=arr("mind_data.json");
        if(level==5){
            LinearLayout whole=card(panel());whole.addView(kicker("ПОЛНОЕ ПРОХОЖДЕНИЕ",C_SAGE));
            for(int i=0;i<data.length();i++){JSONObject o=data.optJSONObject(i);TextView n=text((i+1)+". "+o.optString("t"),16,ink(),i==0);n.setPadding(0,dp(8),0,dp(8));whole.addView(n);}
            Button done=action("Я завершил чтение",C_SAGE);whole.addView(done);done.setOnClickListener(v->{markSavedSet("mind_practice_done","5:all");markDone(done,"Чтение завершено");showPracticeReflection(5);});
            return;
        }
        JSONObject o=data.optJSONObject(idx);LinearLayout task=card(panel());task.addView(kicker("ЧАСТЬ "+(idx+1)+" ИЗ 8",C_SAGE));
        if(level==1){LinearLayout support=newSurface(sageSoft(),17,13,1);support.addView(text("Основной смысл",12.5f,C_SAGE,true));support.addView(text(o.optString("meaning"),14.5f,ink(),false));support.addView(text("Состояние сердца",12.5f,C_SAGE,true));support.addView(text(o.optString("heart"),14.5f,ink(),false));task.addView(support);}
        else if(level==2){task.addView(text("Ключ: "+practiceKeys()[idx],17,C_BLUE,true));}
        else if(level==3){task.addView(text(practiceQuestions()[idx],17.5f,ink(),true));}
        else task.addView(text("Сначала восстановите смысл без подсказки.",14.5f,muted(),false));
        task.addView(text(o.optString("t"),20,ink(),true));
        if(level==4){LinearLayout check=newSurface(sandSoft(),16,12,1);check.setVisibility(View.GONE);check.addView(text(o.optString("meaning"),14.3f,ink(),false));Button reveal=outline("Проверить себя   ↓");task.addView(reveal,new LinearLayout.LayoutParams(-1,dp(50)));task.addView(check);reveal.setOnClickListener(v->toggleInline(check,reveal,"Проверить себя   ↓","Скрыть проверку   ↑"));}
        Button done=action(idx==7?"Завершить уровень":"Упражнение завершено",C_SAGE);task.addView(done);done.setOnClickListener(v->{markSavedSet("mind_practice_done",fl+":"+fi);markDone(done,"Сохранено");if(fi<7){prefs.edit().putInt("mind_practice_idx",fi+1).apply();renderMindReadingTraining(fl,fi+1,true);}else showPracticeReflection(fl);});
        if(idx>0){Button prev=outline("← Предыдущая часть");prev.setOnClickListener(v->renderMindReadingTraining(fl,fi-1,true));page.addView(prev,new LinearLayout.LayoutParams(-1,dp(50)));}
    }

    private void showPracticeReflection(int level){
        LinearLayout c=card(lavSoft());c.addView(kicker("САМОПРОВЕРКА ПОСЛЕ УПРАЖНЕНИЯ",Color.rgb(112,96,134)));c.addView(text("На какой части внимание потерялось?",14.5f,ink(),true));
        ArrayList<String> lost=new ArrayList<>();lost.add("Внимание не терялось");lost.addAll(Arrays.asList(practicePartLabels()));Spinner a=new Spinner(this);a.setAdapter(themedSpinnerAdapter(lost));a.setPopupBackgroundDrawable(solidBg(panel(),14,line()));c.addView(a);
        c.addView(text("Какой смысл удерживался лучше?",14.5f,ink(),true));ArrayList<String> parts=new ArrayList<>(Arrays.asList(practicePartLabels()));Spinner b=new Spinner(this);b.setAdapter(themedSpinnerAdapter(parts));b.setPopupBackgroundDrawable(solidBg(panel(),14,line()));c.addView(b);
        c.addView(text("Какую часть нужно повторить?",14.5f,ink(),true));ArrayList<String> repeat=new ArrayList<>();repeat.add("Повторение пока не нужно");repeat.addAll(parts);Spinner d=new Spinner(this);d.setAdapter(themedSpinnerAdapter(repeat));d.setPopupBackgroundDrawable(solidBg(panel(),14,line()));c.addView(d);
        Button save=action(level<5?"Сохранить и перейти к уровню "+(level+1):"Сохранить и завершить",C_SAGE);c.addView(save);save.setOnClickListener(v->{prefs.edit().putString("mind_practice_lost",String.valueOf(a.getSelectedItem())).putString("mind_practice_best",String.valueOf(b.getSelectedItem())).putString("mind_practice_repeat",String.valueOf(d.getSelectedItem())).putInt("mind_practice_level",Math.min(5,level+1)).putInt("mind_practice_idx",0).apply();if(level<5)renderMindReadingTraining(level+1,0,true);else renderMindHub(true);});
    }

    private void addParagraphs(LinearLayout parent,String body,float size){
        String clean=body==null?"":body.trim();
        for(String p:clean.split("\\n\\s*\\n")){
            if(p.trim().isEmpty())continue;
            TextView t=text(p.trim(),size,ink(),false);t.setPadding(0,dp(5),0,dp(8));parent.addView(t);
        }
    }

    private void renderIntro(boolean push){
        rememberMindCourse("intro","","Важное предисловие");
        clear("intro","",push);currentSection="mind";appTop();header("Важное предисловие","Почему Аль-Фатиху важно читать осознанно и что меняется, когда в чтении присутствует сердце.");
        JSONArray a=arr("mind_intro.json");
        int[] tones={sandSoft(),blueSoft(),sageSoft()};
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);
            int tone=tones[i%tones.length];
            int accent=i%3==0?Color.rgb(145,104,42):i%3==1?C_BLUE:C_SAGE;

            LinearLayout c=card(tone);

            TextView n=kicker(
                    "ВСТУПЛЕНИЕ · "+(i+1)+"/"+a.length(),
                    accent
            );
            c.addView(n,new LinearLayout.LayoutParams(-2,-2));

            // Заголовок вынесен в отдельную внутреннюю рамку,
            // чтобы он визуально не сливался с основным текстом.
            LinearLayout titleBox=newSurface(
                    dark
                            ? blend(accent,Color.BLACK,.68f)
                            : blend(accent,Color.WHITE,.88f),
                    18,14,1
            );

            TextView title=text(
                    o.optString("title"),
                    20.5f,
                    ink(),
                    true
            );
            title.setLineSpacing(dp(2),1.08f);
            titleBox.addView(title);

            LinearLayout.LayoutParams titleLp=
                    new LinearLayout.LayoutParams(-1,-2);
            titleLp.setMargins(0,dp(10),0,dp(10));
            c.addView(titleBox,titleLp);

            String body=o.optString("text").trim();
            String[] paragraphs=body.split("\\n\\s*\\n");

            for(int p=0;p<paragraphs.length;p++){
                String paragraph=paragraphs[p].trim();
                if(paragraph.isEmpty())continue;

                boolean emphasis =
                        paragraph.startsWith("Ибн аль-Каййим")
                        || paragraph.startsWith("Ибн Таймия")
                        || paragraph.startsWith("«")
                        || paragraph.startsWith("О присутствии сердца")
                        || paragraph.startsWith("Поэтому вопрос")
                        || paragraph.startsWith("Поэтому перед")
                        || paragraph.startsWith("Не цель:");

                if(emphasis){
                    LinearLayout callout=newSurface(
                            p%2==0?sageSoft():sandSoft(),
                            17,13,1
                    );

                    TextView pt=text(
                            paragraph,
                            15.3f,
                            ink(),
                            false
                    );
                    pt.setLineSpacing(dp(3),1.12f);
                    callout.addView(pt);

                    LinearLayout.LayoutParams cp=
                            new LinearLayout.LayoutParams(-1,-2);
                    cp.setMargins(0,dp(5),0,dp(7));
                    c.addView(callout,cp);
                }else{
                    TextView pt=text(
                            paragraph,
                            15.3f,
                            ink(),
                            false
                    );
                    pt.setLineSpacing(dp(3),1.12f);
                    pt.setPadding(
                            dp(5),
                            dp(7),
                            dp(5),
                            dp(10)
                    );
                    c.addView(pt);
                }
            }

            String src=o.optString("src");
            if(!src.isEmpty()){
                LinearLayout sourceBox=newSurface(panel(),14,10,1);
                TextView sourceLabel=text("Источник / основа",11.5f,C_SAGE,true);
                sourceBox.addView(sourceLabel);
                sourceBox.addView(text(src,12.6f,muted(),false));
                LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,-2);
                slp.setMargins(0,dp(5),0,0);
                c.addView(sourceBox,slp);
            }
        }
        page.addView(contentActions("intro",introShareText(),true));
        Button b=action("Начать урок",C_SAGE);b.setOnClickListener(v->renderMindLesson(0,true));page.addView(b);
    }

    private void showLegacyLessonPicker(int currentIdx){
        JSONArray data=arr("mind_data.json");

        final Dialog d=new Dialog(this);

        LinearLayout shell=newSurface(
                dark?Color.rgb(34,41,37):panel(),
                28,16,8
        );

        LinearLayout top=new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title=text(
                "Перейти к части",
                21,
                ink(),
                true
        );
        top.addView(
                title,
                new LinearLayout.LayoutParams(0,-2,1)
        );

        Button close=outline("×");
        close.setTextSize(sz(23));
        close.setMinWidth(0);
        close.setMinimumWidth(0);
        top.addView(
                close,
                new LinearLayout.LayoutParams(dp(48),dp(48))
        );

        shell.addView(top);

        TextView sub=text(
                "Выберите одну из 8 смысловых частей Аль-Фатихи",
                13.2f,
                muted(),
                false
        );
        sub.setPadding(0,dp(2),0,dp(8));
        shell.addView(sub);

        ScrollView sc=new ScrollView(this);
        sc.setFillViewport(false);
        sc.setClipToPadding(false);

        LinearLayout list=new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0,dp(4),0,dp(4));

        for(int i=0;i<data.length();i++){
            JSONObject item=data.optJSONObject(i);
            if(item==null)continue;

            final int target=i;
            boolean active=i==currentIdx;

            int fill=active
                    ? sageSoft()
                    : (i%2==0?panel():blueSoft());

            LinearLayout row=newSurface(
                    fill,
                    19,
                    12,
                    active?4:1
            );

            row.setBackground(
                    surfaceBg(
                            fill,
                            dark?fill:blend(fill,Color.WHITE,.14f),
                            19,
                            active?C_SAGE:line()
                    )
            );

            LinearLayout inside=new LinearLayout(this);
            inside.setOrientation(LinearLayout.HORIZONTAL);
            inside.setGravity(Gravity.CENTER_VERTICAL);

            TextView num=text(
                    String.valueOf(i+1),
                    15,
                    active?Color.WHITE:(i%2==0?C_SAGE:C_BLUE),
                    true
            );
            num.setGravity(Gravity.CENTER);
            num.setBackground(
                    solidBg(
                            active
                                    ? C_SAGE
                                    : dark
                                        ? Color.rgb(46,53,49)
                                        : blend(fill,Color.WHITE,.25f),
                            14,
                            active?C_SAGE:line()
                    )
            );

            inside.addView(
                    num,
                    new LinearLayout.LayoutParams(dp(48),dp(48))
            );

            LinearLayout tx=new LinearLayout(this);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(12),0,0,0);

            tx.addView(
                    text(
                            item.optString("t"),
                            16,
                            ink(),
                            true
                    )
            );

            String ru=item.optString("ru");
            if(!ru.isEmpty()){
                tx.addView(
                        text(
                                ru,
                                12.8f,
                                muted(),
                                false
                        )
                );
            }

            if(active){
                TextView current=text(
                        "Текущая часть",
                        11.5f,
                        C_SAGE,
                        true
                );
                current.setPadding(0,dp(2),0,0);
                tx.addView(current);
            }

            inside.addView(
                    tx,
                    new LinearLayout.LayoutParams(0,-2,1)
            );

            row.addView(inside);

            row.setOnClickListener(v->{
                d.dismiss();
                renderMindLesson(target,true);
            });

            LinearLayout.LayoutParams rp=
                    new LinearLayout.LayoutParams(-1,-2);
            rp.setMargins(0,dp(5),0,dp(5));
            list.addView(row,rp);
        }

        sc.addView(
                list,
                new ScrollView.LayoutParams(-1,-2)
        );

        shell.addView(
                sc,
                new LinearLayout.LayoutParams(-1,0,1)
        );

        Button cancel=outline("Отмена");
        cancel.setOnClickListener(v->d.dismiss());

        LinearLayout.LayoutParams cp=
                new LinearLayout.LayoutParams(-1,dp(50));
        cp.setMargins(0,dp(8),0,0);
        shell.addView(cancel,cp);

        close.setOnClickListener(v->d.dismiss());

        d.setContentView(shell);
        d.show();

        Window w=d.getWindow();
        if(w!=null){
            w.setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            int sw=getResources()
                    .getDisplayMetrics()
                    .widthPixels;

            int sh=getResources()
                    .getDisplayMetrics()
                    .heightPixels;

            w.setLayout(
                    (int)(sw*.92f),
                    (int)(sh*.78f)
            );
        }
    }

    private void showLessonPicker(int currentIdx){
        JSONArray data=arr("mind_data.json");final Dialog d=new Dialog(this);
        LinearLayout shell=newSurface(dark?Color.rgb(34,41,37):panel(),25,11,7);
        LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text("Перейти к части",19.5f,ink(),true),new LinearLayout.LayoutParams(0,-2,1));
        Button close=outline("×");close.setTextSize(sz(19));close.setMinWidth(0);close.setMinimumWidth(0);top.addView(close,new LinearLayout.LayoutParams(dp(36),dp(36)));shell.addView(top);
        TextView sub=text("Все 8 смысловых частей",11.8f,muted(),false);sub.setPadding(0,0,0,dp(4));shell.addView(sub);
        for(int i=0;i<data.length();i++){
            JSONObject item=data.optJSONObject(i);if(item==null)continue;final int target=i;boolean active=i==currentIdx;
            int fill=dark?Color.rgb(40,47,43):Color.rgb(253,251,246);LinearLayout row=newSurface(fill,14,6,1);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(surfaceBg(fill,dark?fill:Color.rgb(250,248,242),14,active?C_SAGE:line()));
            TextView num=text(String.valueOf(i+1),12.5f,active?C_SAGE:muted(),true);num.setGravity(Gravity.CENTER);num.setBackground(solidBg(active?sageSoft():fill,10,active?C_SAGE:line()));row.addView(num,new LinearLayout.LayoutParams(dp(32),dp(32)));
            LinearLayout tx=new LinearLayout(this);tx.setOrientation(LinearLayout.VERTICAL);tx.setPadding(dp(8),0,0,0);
            TextView t=text(item.optString("t"),13.2f,ink(),true);t.setSingleLine(true);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setPadding(0,0,0,0);tx.addView(t);
            TextView ru=text(item.optString("ru"),10.8f,muted(),false);ru.setSingleLine(true);ru.setEllipsize(android.text.TextUtils.TruncateAt.END);ru.setPadding(0,0,0,0);tx.addView(ru);row.addView(tx,new LinearLayout.LayoutParams(0,-2,1));
            row.setOnClickListener(v->{d.dismiss();renderMindLesson(target,true);});LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(47));rp.setMargins(0,dp(1),0,dp(1));shell.addView(row,rp);
        }
        Button cancel=outline("Отмена");cancel.setTextSize(sz(12.2f));cancel.setOnClickListener(v->d.dismiss());LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(38));cp.setMargins(0,dp(3),0,0);shell.addView(cancel,cp);close.setOnClickListener(v->d.dismiss());
        d.setContentView(shell);d.show();Window w=d.getWindow();if(w!=null){w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));int sw=getResources().getDisplayMetrics().widthPixels,sh=getResources().getDisplayMetrics().heightPixels;w.setLayout((int)(sw*.94f),Math.min((int)(sh*.94f),dp(540)));}
    }

    private void renderMindLesson(int idx,boolean push){
        JSONArray data=arr("mind_data.json");if(idx<0||idx>=data.length())idx=0;
        prefs.edit().putInt("mind_last_idx",idx).apply();
        rememberMindCourse("lesson",String.valueOf(idx),"часть "+(idx+1)+" из 8");
        clear("mindLesson",String.valueOf(idx),push);currentSection="mind";appTop();
        HashSet<String> seen=new HashSet<>(prefs.getStringSet("mind_seen",new HashSet<>()));seen.add(String.valueOf(idx));prefs.edit().putStringSet("mind_seen",seen).apply();
        Button part=outline("Часть "+(idx+1)+" из "+data.length()+"   ▾");final int ci=idx;part.setOnClickListener(v->showLessonPicker(ci));page.addView(part,new LinearLayout.LayoutParams(-1,dp(48)));
        JSONObject o=data.optJSONObject(idx);header(o.optString("t"),o.optString("ru"));
        JSONArray deep=arr("mind_deep_data.json"),qd=arr("mind_qayyim_deep.json");

        LinearLayout words=card(sageSoft());words.addView(kicker("СЛОВА И СМЫСЛ",C_SAGE));JSONArray wa=o.optJSONArray("words");
        if(wa!=null)for(int i=0;i<wa.length();i++){JSONArray w=wa.optJSONArray(i);LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.HORIZONTAL);line.setGravity(Gravity.TOP);TextView dot=text("•",16,C_SAGE,true);line.addView(dot);LinearLayout wt=new LinearLayout(this);wt.setOrientation(LinearLayout.VERTICAL);wt.setPadding(dp(8),0,0,dp(5));wt.addView(text(w.optString(0),15,ink(),true));wt.addView(text(w.optString(1),14,muted(),false));line.addView(wt,new LinearLayout.LayoutParams(0,-2,1));words.addView(line);}

        if(qd.length()>idx){JSONObject qo=qd.optJSONObject(idx);if(qo!=null){
            LinearLayout box=card(sandSoft());box.addView(kicker("ГЛУБОКИЙ СМЫСЛ · ИБН АЛЬ-КАЙЙИМ",Color.rgb(145,104,42)));box.addView(text(o.optString("meaning"),14.7f,ink(),false));Button toggle=outline("Раскрыть подробный разбор   ↓");box.addView(toggle,new LinearLayout.LayoutParams(-1,dp(52)));
            LinearLayout holder=newSurface(panel(),18,14,1);holder.setVisibility(View.GONE);
            holder.addView(text("Слова и смысл разбора",13,Color.rgb(145,104,42),true));addParagraphs(holder,qo.optString("words"),14.5f);
            holder.addView(text("Подробнее",13,Color.rgb(145,104,42),true));addParagraphs(holder,qo.optString("detail"),14.5f);
            JSONArray bens=qo.optJSONArray("benefits");if(bens!=null){holder.addView(text("Пользы для осознанного чтения",13,Color.rgb(145,104,42),true));for(int k=0;k<bens.length();k++)holder.addView(text("• "+bens.optString(k),14.5f,ink(),false));}
            holder.addView(text("Источник: "+qo.optString("src"),12.5f,muted(),false));holder.addView(contentActions("qayyim:"+idx,qayyimShareText(qo),true));box.addView(holder);
            toggle.setOnClickListener(v->toggleInline(holder,toggle,"Раскрыть подробный разбор   ↓","Скрыть подробный разбор   ↑"));
        }}

        sectionCard("Что я признаю перед Аллахом",o.optString("recognition"),blueSoft(),C_BLUE);
        addMindHeartInline(idx);
        sectionCard("К чему это обязывает",o.optString("obligation"),panel(),Color.rgb(112,96,134));
        sectionCard("Как читать этот аят осознанно",o.optString("prompt"),sandSoft(),Color.rgb(158,120,52));
        sectionCard("Типичная ошибка",o.optString("mistake"),dark?Color.rgb(61,43,43):C_BAD_BG,C_BAD);
        addMindPrayerLinks(idx);

        if(deep.length()>idx){JSONArray d=deep.optJSONArray(idx);if(d!=null){
            LinearLayout box=card(panel());Button toggle=outline("Дополнительный разбор и опора на источники   ↓");toggle.setTextSize(sz(13.2f));box.addView(toggle,new LinearLayout.LayoutParams(-1,dp(54)));
            LinearLayout holder=newSurface(dark?Color.rgb(40,47,43):Color.rgb(248,246,240),18,14,1);holder.setVisibility(View.GONE);addDeep(holder,d);holder.addView(contentActions("deep:"+idx,deepShareText("Дополнительный разбор",d),true));box.addView(holder);
            toggle.setOnClickListener(v->toggleInline(holder,toggle,"Дополнительный разбор и опора на источники   ↓","Скрыть дополнительный разбор   ↑"));
        }}
        sectionCard("Источники основного смысла",o.optString("src"),panel(),C_SAGE);

        page.addView(contentActions("lesson:"+idx,lessonShareText(o),true));
        Button train=outline("Тренировать чтение этой части вне намаза");
        final int trainingIdx=idx;train.setOnClickListener(v->renderMindReadingTraining(1,trainingIdx,true));page.addView(train,new LinearLayout.LayoutParams(-1,dp(54)));

        LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);nav.setPadding(0,dp(8),0,0);
        if(idx>0){Button prev=outline("← Предыдущий");final int pi=idx-1;prev.setOnClickListener(v->renderMindLesson(pi,true));nav.addView(prev,new LinearLayout.LayoutParams(0,dp(54),1));}
        Button next=outline(idx<data.length()-1?"Следующий →":"К содержанию");final int ni=idx+1;next.setOnClickListener(v->{if(ni<data.length())renderMindLesson(ni,true);else renderMindHub(true);});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(54),1);lp.setMargins(idx>0?dp(8):0,0,0,0);nav.addView(next,lp);page.addView(nav);
    }

    private void addMindHeartInline(int idx){
        JSONArray a=arr("mind_heart.json");if(idx<0||idx>=a.length())return;
        JSONObject o=a.optJSONObject(idx);if(o==null)return;
        LinearLayout box=card(sageSoft());
        box.addView(kicker("ЧТО ДОЛЖНО ПРОИСХОДИТЬ С СЕРДЦЕМ",C_SAGE));
        box.addView(text("Учебная самопроверка на основе смысла урока; это не дословная цитата учёного.",12.5f,muted(),false));
        Button toggle=outline("Открыть самопроверку сердца   ↓");box.addView(toggle,new LinearLayout.LayoutParams(-1,dp(54)));
        LinearLayout holder=newSurface(panel(),18,14,1);holder.setVisibility(View.GONE);
        String[] heads={"Что я узнаю об Аллахе","Что я признаю","Состояние сердца","Чего надеюсь или прошу","Что противоречит моим словам"};
        String[] fields={"know","admit","heart","hope","contradiction"};
        for(int i=0;i<fields.length;i++){holder.addView(text(heads[i],13,C_SAGE,true));addParagraphs(holder,o.optString(fields[i]),14.3f);}
        box.addView(holder);
        toggle.setOnClickListener(v->toggleInline(holder,toggle,"Открыть самопроверку сердца   ↓","Скрыть самопроверку сердца   ↑"));
    }

    private void addMindPrayerLinks(int idx){
        String[][] links={
            {"Рабб в Аль-Фатихе → «Раббий» в руку‘ и суджуде","ruku"},
            {"Милость Аллаха → салям, рахма и мольба","taslim"},
            {"День воздаяния → последняя мольба перед салямом","salawat_dua"},
            {"«Тебе одному поклоняемся» → руку‘ как смирение","ruku"},
            {"«Тебя одного просим о помощи» → просьба между суджудами","between_sujud"},
            {"«Веди нас прямым путём» → «Амин» как настоящая просьба","amin_transition"},
            {"Путь облагодетельствованных → следование Посланнику ﷺ в молитве","tashahhud"},
            {"Знание и действие → выйти из молитвы с её плодом","taslim"}
        };
        if(idx<0||idx>=links.length)return;
        int pi=prayerIndexById(links[idx][1]);if(pi<0)return;
        LinearLayout box=card(lavSoft());box.addView(kicker("СВЯЗЬ С «ТАЙНАМИ МОЛИТВЫ»",Color.rgb(112,96,134)));
        box.addView(text(links[idx][0],14.6f,ink(),false));
        Button open=outline("Открыть связанный разбор →");open.setOnClickListener(v->renderPrayerSecretLesson(pi,true));box.addView(open,new LinearLayout.LayoutParams(-1,dp(52)));
    }

    private int prayerIndexById(String id){
        JSONArray a=arr("prayer_secrets.json");
        for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null&&id.equals(o.optString("id")))return i;}
        return -1;
    }

    private void cancelInlineCollapseScroll(){
        if(inlineCollapseScrollAnimator==null)return;
        ValueAnimator pending=inlineCollapseScrollAnimator;
        inlineCollapseScrollAnimator=null;
        pending.cancel();
    }

    private void toggleInline(View holder,Button b,String closed,String open){
        boolean show=holder.getVisibility()!=View.VISIBLE;
        // All disclosure panels (Hadith Qudsi, prayer, glossary, lesson and quiz)
        // pass through here. Avoid an abrupt ScrollView clamp when long content
        // disappears below the user's current reading position.
        cancelInlineCollapseScroll();
        holder.animate().cancel();

        if(show){
            holder.setAlpha(0f);
            holder.setScaleY(.985f);
            holder.setTranslationY(-dp(4));
            holder.setVisibility(View.VISIBLE);
            if(morphAnimationsEnabled()){
                holder.animate()
                        .alpha(1f)
                        .scaleY(1f)
                        .translationY(0f)
                        .setDuration(motionIsFull()?155:105)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
            }else{
                holder.setAlpha(1f);
                holder.setScaleY(1f);
                holder.setTranslationY(0f);
            }
        }else{
            final Screen closingScreen=current;
            b.setEnabled(false);
            final Runnable completeCollapse=()->{
                if(current!=closingScreen || !holder.isAttachedToWindow()){
                    b.setEnabled(true);
                    return;
                }
                final Runnable hide=()->{
                    if(current==closingScreen && holder.isAttachedToWindow()){
                        holder.setVisibility(View.GONE);
                        holder.setAlpha(1f);
                        holder.setScaleY(1f);
                        holder.setTranslationY(0f);
                    }
                    b.setEnabled(true);
                };
                if(morphAnimationsEnabled()){
                    holder.animate()
                            .alpha(0f)
                            .scaleY(.985f)
                            .translationY(-dp(3))
                            .setDuration(motionIsFull()?145:90)
                            .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                            .withEndAction(hide)
                            .start();
                }else hide.run();
            };

            // Keep the heading in view, but never move down on collapse.
            // Pre-position within the *future* page height before hiding the
            // section. Otherwise Android clamps scrollY instantaneously.
            if(scroll!=null && scroll.getChildCount()>0
                    && b.isAttachedToWindow() && holder.getHeight()>0){
                int[] buttonCoords=new int[2];
                int[] scrollCoords=new int[2];
                b.getLocationOnScreen(buttonCoords);
                scroll.getLocationOnScreen(scrollCoords);
                int startY=scroll.getScrollY();
                int headingY=startY + buttonCoords[1] - scrollCoords[1];
                int removedHeight=holder.getHeight();
                ViewGroup.LayoutParams params=holder.getLayoutParams();
                if(params instanceof ViewGroup.MarginLayoutParams){
                    ViewGroup.MarginLayoutParams margins=(ViewGroup.MarginLayoutParams)params;
                    removedHeight+=margins.topMargin+margins.bottomMargin;
                }
                int targetY=InlineDisclosureScrollTarget.whenCollapsing(
                        startY,headingY,scroll.getChildAt(0).getHeight(),
                        removedHeight,scroll.getHeight()-scroll.getPaddingTop()
                                -scroll.getPaddingBottom(),dp(16));
                if(morphAnimationsEnabled() && Math.abs(startY-targetY)>dp(3)){
                    final ValueAnimator move=ValueAnimator.ofInt(startY,targetY);
                    inlineCollapseScrollAnimator=move;
                    long distance=Math.abs((long)startY-targetY);
                    long duration=180L + distance*170L/Math.max(1,scroll.getHeight());
                    move.setDuration(Math.min(510L,Math.max(210L,duration)));
                    move.setInterpolator(new android.view.animation.PathInterpolator(
                            .22f,0f,.12f,1f));
                    move.addUpdateListener(frame->{
                        if(current==closingScreen && holder.isAttachedToWindow()){
                            scroll.scrollTo(0,(Integer)frame.getAnimatedValue());
                        }
                    });
                    move.addListener(new android.animation.AnimatorListenerAdapter(){
                        boolean cancelled=false;
                        @Override public void onAnimationCancel(android.animation.Animator a){
                            cancelled=true;
                        }
                        @Override public void onAnimationEnd(android.animation.Animator a){
                            if(inlineCollapseScrollAnimator==move)
                                inlineCollapseScrollAnimator=null;
                            if(cancelled)b.setEnabled(true);
                            else completeCollapse.run();
                        }
                    });
                    move.start();
                }else{
                    // With system reduced-motion enabled, preserve the position
                    // without manufacturing animations against user preference.
                    if(targetY!=startY)scroll.scrollTo(0,targetY);
                    completeCollapse.run();
                }
            }else completeCollapse.run();
        }
        b.setText(show?open:closed);
    }

    private void addDeep(LinearLayout holder,JSONArray d){
        String[] names={"ТАФСИР","ЧТО МОЖНО ИЗВЛЕЧЬ","РАЗМЫШЛЕНИЕ ДЛЯ СЕРДЦА","ОСОЗНАННОЕ ПРИМЕНЕНИЕ","ОПОРА НА ИСТОЧНИКИ"};int[] cols={C_BLUE,Color.rgb(145,104,42),C_SAGE,C_BLUE,C_SAGE};
        for(int i=0;i<d.length()&&i<5;i++){LinearLayout c=newSurface(i==1?sandSoft():i==2?sageSoft():i==3?blueSoft():panel(),16,13,1);c.addView(kicker(names[i],cols[i]));Object x=d.opt(i);if(x instanceof JSONArray){JSONArray a=(JSONArray)x;for(int k=0;k<a.length();k++)c.addView(text("• "+a.optString(k),14.5f,ink(),false));}else addParagraphs(c,String.valueOf(x),14.5f);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(5),0,dp(5));holder.addView(c,lp);}
    }

    private void sectionCard(String title,String body,int color,int accent){
        LinearLayout c=card(color);c.addView(kicker(title.toUpperCase(Locale.ROOT),accent));addParagraphs(c,body,14.8f);
    }

    private ArrayList<ContentSearchEntry> buildSearchIndex(){
        ArrayList<ContentSearchEntry> out=new ArrayList<>();

        JSONArray mind=arr("mind_data.json");
        for(int i=0;i<mind.length();i++){
            JSONObject o=mind.optJSONObject(i);if(o==null)continue;
            String body=o.optString("ru")+" "+o.optString("meaning")+" "+o.optString("recognition")+" "+o.optString("heart")+" "+o.optString("obligation")+" "+o.optString("prompt")+" "+o.optString("mistake");
            JSONArray w=o.optJSONArray("words");if(w!=null)for(int k=0;k<w.length();k++){JSONArray x=w.optJSONArray(k);if(x!=null)body+=" "+x.optString(0)+" "+x.optString(1);}
            out.add(new ContentSearchEntry(o.optString("t"),"Аль-Фатиха · часть "+(i+1),body,"mindLesson",String.valueOf(i)));
        }

        JSONArray prayer=arr("prayer_secrets.json");
        for(int i=1;i<prayer.length();i++){
            JSONObject o=prayer.optJSONObject(i);if(o==null)continue;
            String body=o.optString("subtitle")+" "+o.optString("words")+" "+o.optString("meaning")+" "+o.optString("heart")+" "+o.optString("calls_to")+" "+o.optString("reflect")+" "+o.optString("mistake");
            JSONArray wm=o.optJSONArray("word_map");if(wm!=null)for(int k=0;k<wm.length();k++){JSONObject w=wm.optJSONObject(k);if(w!=null)body+=" "+w.optString("phrase")+" "+w.optString("meaning")+" "+w.optString("detail")+" "+w.optString("example")+" "+w.optString("application");}
            out.add(new ContentSearchEntry(o.optString("title"),"Тайны молитвы · этап "+i,body,"prayerLesson",String.valueOf(i)));
        }

        JSONArray glossary=arr("prayer_glossary.json");
        for(int i=0;i<glossary.length();i++){JSONObject o=glossary.optJSONObject(i);if(o!=null)out.add(new ContentSearchEntry(o.optString("term"),"Словарь молитвы",o.optString("meaning")+" "+o.optString("deep"),"glossary",String.valueOf(i)));}

        JSONArray mistakes=arr("mind_mistakes.json");
        for(int i=0;i<mistakes.length();i++){JSONObject o=mistakes.optJSONObject(i);if(o!=null)out.add(new ContentSearchEntry(o.optString("title"),"Ошибка осознанного чтения",o.optString("situation")+" "+o.optString("question")+" "+o.optString("why")+" "+o.optString("takeaway"),"mindMistake",String.valueOf(i)));}

        JSONArray life=arr("mind_life.json");
        for(int i=0;i<life.length();i++){JSONObject o=life.optJSONObject(i);if(o!=null)out.add(new ContentSearchEntry(o.optString("title"),"Жизненная ситуация",o.optString("situation")+" "+o.optString("question")+" "+o.optString("why")+" "+o.optString("takeaway"),"mindLife",String.valueOf(i)));}

        JSONArray pe=arr("prayer_heart_errors.json");
        for(int i=0;i<pe.length();i++){JSONObject o=pe.optJSONObject(i);if(o!=null)out.add(new ContentSearchEntry(o.optString("title"),"Ошибка сердца в молитве",o.optString("stage")+" "+o.optString("outward")+" "+o.optString("hidden")+" "+o.optString("why")+" "+o.optString("return_to"),"prayerError",String.valueOf(i)));}

        JSONArray minor=arr("minor_shirk_course.json");
        for(int i=0;i<minor.length();i++){
            JSONObject o=minor.optJSONObject(i);if(o==null)continue;
            String body=o.optString("short")+" "+o.optString("understand")+" "+o.optString("element")+" "+o.optString("boundary")+" "+o.optString("example")+" "+o.optString("deep");
            out.add(new ContentSearchEntry(o.optString("title"),"Малый ширк · курс",body,"minorShirkCourse",String.valueOf(i)));
        }

        JSONArray minorDaily=arr("minor_shirk_daily.json");
        for(int i=0;i<minorDaily.length();i++){
            JSONObject o=minorDaily.optJSONObject(i);if(o==null)continue;
            String body=o.optString("case")+" "+o.optString("verdict")+" "+o.optString("inner")+" "+o.optString("element")+" "+o.optString("boundary")+" "+o.optString("correct");
            out.add(new ContentSearchEntry(o.optString("title"),"Малый ширк · жизненная ситуация",body,"minorShirkDaily",String.valueOf(i)));
        }

        JSONArray qudsi=arr("hadith_qudsi.json");
        JSONArray qudsiNotes=arr("hadith_qudsi_notes.json");
        for(int i=0;i<qudsi.length();i++){
            JSONObject o=qudsi.optJSONObject(i);
            if(o==null)continue;
            JSONObject n=i<qudsiNotes.length()?qudsiNotes.optJSONObject(i):null;
            StringBuilder body=new StringBuilder();
            body.append(o.optString("text")).append(" ")
                    .append(o.optString("source")).append(" ")
                    .append(o.optString("grade"));
            if(n!=null){
                body.append(" ").append(n.optString("analysis"))
                        .append(" ").append(n.optString("scholars"))
                        .append(" ").append(n.optString("scholar_sources"));
                JSONArray benefits=n.optJSONArray("benefits");
                if(benefits!=null)for(int k=0;k<benefits.length();k++)body.append(" ").append(benefits.optString(k));
                JSONArray modern=n.optJSONArray("modern");
                if(modern!=null)for(int k=0;k<modern.length();k++)body.append(" ").append(modern.optString(k));
            }
            String title="Хадис № "+o.optInt("number")+" · "+o.optString("title");
            out.add(new ContentSearchEntry(
                    title,
                    "Хадисы-кудси · "+o.optString("section"),
                    body.toString(),
                    "hadithQudsi",
                    String.valueOf(i)
            ));
        }

        return out;
    }

    private void openSearchEntry(ContentSearchEntry e,String query){
        switch(e.type){
            case"mindLesson":renderMindLesson(parseInt(e.arg),true);break;
            case"prayerLesson":renderPrayerSecretLesson(parseInt(e.arg),true);break;
            case"glossary":renderPrayerGlossaryEntry(parseInt(e.arg),true);break;
            case"mindMistake":renderMindMistakes(parseInt(e.arg),true);break;
            case"mindLife":renderMindLife(parseInt(e.arg),true);break;
            case"prayerError":renderPrayerError(parseInt(e.arg),true);break;
            case"minorShirkCourse":renderMinorShirkCourse(parseInt(e.arg),true);break;
            case"minorShirkDaily":renderMinorShirkDaily(parseInt(e.arg),true);break;
            case"hadithQudsi":renderHadithQudsiDetail(parseInt(e.arg),true);break;
            case"medicineChapter":openMedicineChapter(e.arg,query);break;
            default:renderHome(true);
        }
        if(!"medicineChapter".equals(e.type))scrollToSearchMatch(query);
    }

    private TextView findTextInReader(View root,String query){
        if(root instanceof TextView){
            TextView label=(TextView)root;
            String value=label.getText().toString().toLowerCase(java.util.Locale.ROOT)
                    .replace('ё','е');
            if(value.length()>query.length()+12&&value.contains(query))return label;
        }
        if(root instanceof ViewGroup){
            ViewGroup group=(ViewGroup)root;
            for(int i=0;i<group.getChildCount();i++){
                TextView found=findTextInReader(group.getChildAt(i),query);
                if(found!=null)return found;
            }
        }
        return null;
    }

    private void scrollToSearchMatch(String query){
        final String term=query==null?"":query.toLowerCase(java.util.Locale.ROOT)
                .replace('ё','е').trim();
        if(term.isEmpty())return;
        final Screen target=current;
        page.post(()->{
            if(current!=target||scroll==null)return;
            TextView found=findTextInReader(page,term);
            if(found==null)return;
            android.graphics.Rect bounds=new android.graphics.Rect();
            found.getDrawingRect(bounds);
            page.offsetDescendantRectToMyCoords(found,bounds);
            int y=Math.max(0,bounds.top-dp(20));
            if(motionIsFull())scroll.smoothScrollTo(0,y);else scroll.scrollTo(0,y);
        });
    }

    private void renderSearch(boolean push){
        clearActiveFlow();clear("search","",push);currentSection="search";appTop();
        header("Поиск по приложению","Единый поиск по Аль-Фатихе, «Тайнам молитвы», малому ширку, хадисам-кудси и «Медицине Пророка ﷺ».");
        final ArrayList<ContentSearchEntry> index=buildSearchIndex();

        EditText input=new EditText(this);
        input.setHint("Например: Рабби, милость, суджуд…");input.setTextSize(sz(16));input.setTextColor(ink());input.setHintTextColor(muted());
        input.setSingleLine(true);input.setPadding(dp(14),0,dp(14),0);input.setBackground(surfaceBg(panel(),panel(),18,line()));
        page.addView(input,new LinearLayout.LayoutParams(-1,dp(56)));

        LinearLayout results=new LinearLayout(this);results.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,-2);rlp.setMargins(0,dp(10),0,0);page.addView(results,rlp);

        Runnable refresh=()->renderSearchMatches(results,input.getText().toString(),index);
        input.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int count,int after){}
            public void onTextChanged(CharSequence s,int st,int before,int count){refresh.run();}
            public void afterTextChanged(android.text.Editable e){}
        });
        renderSearchMatches(results,"",index);
        input.requestFocus();

        Thread medicineIndexThread=new Thread(()->{
            List<com.xalid.meditsinaproroka.nativeapp.MedicineSearchDocument> docs=
                    com.xalid.meditsinaproroka.nativeapp.MedicineSearchBridge.load(getApplicationContext());
            runOnUiThread(()->{
                if(!"search".equals(current.type))return;
                for(com.xalid.meditsinaproroka.nativeapp.MedicineSearchDocument doc:docs){
                    index.add(new ContentSearchEntry(
                            doc.getTitle(),
                            "Медицина Пророка ﷺ",
                            doc.getBody(),
                            "medicineChapter",
                            doc.getChapterId()
                    ));
                }
                refresh.run();
            });
        },"heart-search-medicine");
        medicineIndexThread.setDaemon(true);
        medicineIndexThread.start();
    }

    private CharSequence searchHighlight(String value,String query){
        String src=value==null?"":value;
        String lower=src.toLowerCase(java.util.Locale.ROOT).replace('ё','е');
        String q=query.toLowerCase(java.util.Locale.ROOT).replace('ё','е').trim();
        if(q.isEmpty())return src;
        int at=lower.indexOf(q);
        if(at<0)return src;
        android.text.SpannableString marked=new android.text.SpannableString(src);
        int end=Math.min(src.length(),at+q.length());
        marked.setSpan(new android.text.style.ForegroundColorSpan(dark?Color.rgb(164,201,180):C_SAGE),at,end,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        marked.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),at,end,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return marked;
    }

    private void renderSearchMatches(LinearLayout results,String query,ArrayList<ContentSearchEntry> index){
        results.removeAllViews();
        String q=query==null?"":query.trim();
        if(q.length()<2){
            TextView hint=text("Введите не менее двух символов. Поиск работает по заголовкам и тексту разделов.",13.5f,muted(),false);
            results.addView(hint);
            return;
        }
        int shown=0;
        for(ContentSearchEntry e:index){
            if(!e.matches(q))continue;
            LinearLayout item=newSurface(panel(),14,12,0);
            TextView title=text(e.title,15.5f,ink(),true);
            title.setText(searchHighlight(e.title,q));
            item.addView(title);
            item.addView(text(e.subtitle,12.5f,muted(),false));
            String snippet=e.snippet(q);
            if(!snippet.isEmpty()){
                TextView excerpt=text("",13.4f,ink(),false);
                excerpt.setText(searchHighlight(snippet,q));
                excerpt.setMaxLines(3);
                excerpt.setEllipsize(android.text.TextUtils.TruncateAt.END);
                item.addView(excerpt);
            }
            item.setOnClickListener(v->openSearchEntry(e,q));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,dp(4),0,dp(4));
            results.addView(item,lp);
            if(++shown>=24)break;
        }
        if(shown==0){
            TextView empty=text("Ничего не найдено. Попробуйте другую форму слова.",14,muted(),false);
            results.addView(empty);
        }
    }

    private void renderPrayerGlossary(boolean push){
        clearActiveFlow();clear("prayerGlossary","",push);currentSection="prayerSecrets";appTop();
        JSONArray a=arr("prayer_glossary.json");
        header("Словарь слов молитвы","Повторяющиеся слова собраны один раз: значение, глубокий смысл и места, где они встречаются.");
        LinearLayout sourceNote=card(blueSoft());
        sourceNote.addView(kicker("КАК УСТРОЕН СЛОВАРЬ",C_BLUE));
        sourceNote.addView(text("Словарь — краткое объединение уже проверенных уроков. Для хадисной опоры и источника Ибн аль-Каййима откройте связанный урок: там источники показаны отдельно.",13.4f,muted(),false));
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);if(o==null)continue;final int idx=i;
            LinearLayout box=card(i%3==0?sageSoft():i%3==1?blueSoft():lavSoft());
            box.addView(text(o.optString("term"),19,ink(),true));box.addView(text(o.optString("meaning"),14,muted(),false));
            Button open=outline("Подробнее   ↓");box.addView(open,new LinearLayout.LayoutParams(-1,dp(50)));
            LinearLayout detail=newSurface(panel(),16,12,1);detail.setVisibility(View.GONE);addParagraphs(detail,o.optString("deep"),14.3f);
            JSONArray where=o.optJSONArray("where");if(where!=null){detail.addView(text("Где встречается",12.8f,C_SAGE,true));for(int k=0;k<where.length();k++)detail.addView(text("• "+where.optString(k),14,ink(),false));}
            Button full=outline("Открыть отдельной страницей →");full.setOnClickListener(v->renderPrayerGlossaryEntry(idx,true));detail.addView(full,new LinearLayout.LayoutParams(-1,dp(50)));
            box.addView(detail);open.setOnClickListener(v->toggleInline(detail,open,"Подробнее   ↓","Скрыть   ↑"));
        }
    }

    private void renderPrayerGlossaryEntry(int idx,boolean push){
        JSONArray a=arr("prayer_glossary.json");if(a.length()==0)return;if(idx<0||idx>=a.length())idx=0;
        clear("prayerGlossaryEntry",String.valueOf(idx),push);currentSection="prayerSecrets";appTop();
        JSONObject o=a.optJSONObject(idx);if(o==null)return;
        header(o.optString("term"),o.optString("meaning"));
        sectionCard("Глубокий смысл",o.optString("deep"),sageSoft(),C_SAGE);
        JSONArray where=o.optJSONArray("where");if(where!=null){StringBuilder w=new StringBuilder();for(int i=0;i<where.length();i++){if(i>0)w.append("\n");w.append("• ").append(where.optString(i));}sectionCard("Где встречается",w.toString(),blueSoft(),C_BLUE);}
        JSONArray links=o.optJSONArray("links");if(links!=null){
            LinearLayout linkCard=card(lavSoft());linkCard.addView(kicker("ОТКРЫТЬ В КУРСЕ",Color.rgb(112,96,134)));
            for(int i=0;i<links.length();i++){int pi=prayerIndexById(links.optString(i));if(pi<0)continue;JSONObject p=arr("prayer_secrets.json").optJSONObject(pi);Button b=outline(p==null?links.optString(i):p.optString("title"));final int target=pi;b.setOnClickListener(v->renderPrayerSecretLesson(target,true));linkCard.addView(b,new LinearLayout.LayoutParams(-1,dp(52)));}
        }
    }

    private void renderQuizCenter(boolean push){
        clearActiveFlow();clear("quizCenter","",push);currentSection="quiz";appTop();
        header("Викторины","Выберите курс. Прогресс, ошибки, закладки и повторение сохраняются отдельно для каждого режима.");

        int fatihaTotal=modeCount("classic")+modeCount("alfatiha_medium")+modeCount("multi")+modeCount("match")+modeCount("hadith")+modeCount("free")+modeCount("expert");
        LinearLayout fatiha=card(sageSoft());
        fatiha.addView(kicker("АЛЬ-ФАТИХА",C_SAGE));
        fatiha.addView(text("Викторина по Аль-Фатихе",21,ink(),true));
        fatiha.addView(text(fatihaTotal+" заданий · базовый, средний, сложный и специальные режимы.",14,muted(),false));
        Button fb=action("Выбрать Аль-Фатиху",C_SAGE);fb.setOnClickListener(v->renderQuizHub(true));fatiha.addView(fb);
        fatiha.setOnClickListener(v->renderQuizHub(true));

        int prayerTotal=arr("prayer_check.json").length()+modeCount("prayer_medium")+modeCount("prayer_hard");
        LinearLayout prayer=card(sandSoft());
        prayer.addView(kicker("ТАЙНЫ МОЛИТВЫ",Color.rgb(145,104,42)));
        prayer.addView(text("Викторина по молитве",21,ink(),true));
        prayer.addView(text(prayerTotal+" вопросов · базовый, средний и сложный уровни.",14,muted(),false));
        Button pb=action("Выбрать Тайны молитвы",Color.rgb(145,104,42));pb.setOnClickListener(v->renderPrayerQuizHub(true));prayer.addView(pb);
        prayer.setOnClickListener(v->renderPrayerQuizHub(true));

        JSONArray shirkQuiz=arr("minor_shirk_quiz.json");
        int shirkAnswered=minorShirkSeenCount("minor_shirk_quiz_answered");
        LinearLayout shirk=card(lavSoft());
        shirk.addView(kicker("МАЛЫЙ ШИРК",Color.rgb(112,96,134)));
        shirk.addView(text("Викторина по малому ширку",21,ink(),true));
        shirk.addView(text(shirkQuiz.length()+" сложных вопросов · пройдено "+shirkAnswered+" из "+shirkQuiz.length()+".",14,muted(),false));
        shirk.addView(progressBar(shirkQuiz.length()==0?0:Math.min(100,shirkAnswered*100/shirkQuiz.length()),Color.rgb(112,96,134)),new LinearLayout.LayoutParams(-1,dp(8)));
        Button sb=action(shirkAnswered>=shirkQuiz.length()&&shirkQuiz.length()>0?"Посмотреть результат":shirkAnswered>0?"Продолжить":"Начать",Color.rgb(112,96,134));
        sb.setOnClickListener(v->continueMinorShirkQuiz());
        shirk.addView(sb);
        shirk.setOnClickListener(v->continueMinorShirkQuiz());
    }

    private void renderQuizHub(boolean push){
        clearActiveFlow();clear("quizHub","",push);currentSection="quiz";appTop();header("Викторина по Аль-Фатихе","Три уровня сложности плюс отдельные режимы: от закрепления смысла до тонких различий в тафсире и доказательствах.");
        modeCard("БАЗОВЫЙ","Классическая викторина",modeCount("classic")+" вопросов · 4 близких варианта","classic",C_BLUE,blueSoft());
        modeCard("СРЕДНИЙ","Средний уровень",modeCount("alfatiha_medium")+" вопросов · смысл, связи аятов и хадисные опоры","alfatiha_medium",C_SAGE,sageSoft());
        modeCard("2 ИЗ 5","Два правильных",modeCount("multi")+" заданий · выбрать все верные варианты","multi",C_SAGE,sageSoft());
        modeCard("СОПОСТАВЛЕНИЕ","Термин ↔ смысл",modeCount("match")+" заданий","match",Color.rgb(112,96,134),lavSoft());
        modeCard("ХАДИС → СМЫСЛ","Хадис → смысл Аль-Фатихи",modeCount("hadith")+" заданий","hadith",Color.rgb(150,111,80),sandSoft());
        modeCard("БЕЗ ВАРИАНТОВ","Самостоятельный ответ",modeCount("free")+" заданий","free",Color.rgb(91,123,109),sageSoft());
        modeCard("СЛОЖНЫЙ","Эксперт",modeCount("expert")+" сложных вопросов · близкие формулировки","expert",Color.rgb(82,104,125),blueSoft());
    }

    private int modeCount(String mode){return quizArray(mode).length();}

    private void modeCard(String kicker,String title,String sub,String mode,int color,int tone){
        LinearLayout c=card(tone);c.addView(this.kicker(kicker,C_BLUE));c.addView(text(title,20.5f,ink(),true));c.addView(text(sub,14,muted(),false));
        int saved=nextUnanswered(mode);c.addView(text(saved<0?"Все задания пройдены":"Продолжить с задания "+(saved+1),12.5f,muted(),false));Button b=action(saved<0?"Все вопросы":"Продолжить",color);b.setOnClickListener(v->continueQuiz(mode));c.addView(b);c.setOnClickListener(v->continueQuiz(mode));
    }

    private JSONArray quizArray(String mode){switch(mode){case"classic":return arr("quiz_data.json");case"alfatiha_medium":return arr("alfatiha_medium.json");case"multi":return arr("multi_data.json");case"match":return arr("match_data.json");case"hadith":return arr("hadith_data.json");case"free":return arr("free_data.json");case"expert":return arr("expert_data.json");case"prayer_medium":return arr("prayer_medium.json");case"prayer_hard":return arr("prayer_hard.json");case"mind_quick":return quickMindArray();case"mind_exam":return arr("mind_exam.json");case"mind_mistakes":return arr("mind_mistakes.json");case"mind_life":return arr("mind_life.json");default:return new JSONArray();}}

    private void renderNativeQuiz(String mode,int idx,boolean push){
        JSONArray a=quizArray(mode);

        if(a.length()==0){
            toast("Нет данных");
            return;
        }

        if(idx<0||idx>=a.length())idx=0;

        clear(
                "quiz",
                mode+":"+idx,
                push
        );

        currentSection=isMindMode(mode)?"mind":"quiz";

        SharedPreferences.Editor qe=
                prefs.edit().putInt("idx_"+mode,idx);

        if(!isMindMode(mode)){
            qe.putString("last_quiz_mode",mode)
              .putString("last_quiz_kind",mode)
              .putString("last_mode",mode);
        }

        qe.apply();

        appTop();
        JSONObject q=a.optJSONObject(idx);
        KnowledgeAnalytics.QuestionRef activeRef=knowledgeCatalog().byState(qid(mode,q));
        final boolean flowActive=isActiveFlowQuestion(activeRef);
        if("mind_quick".equals(mode)&&!flowActive)rememberMindCourse("quick","","Проверка понимания");

        LinearLayout meta=new LinearLayout(this);
        meta.setOrientation(LinearLayout.HORIZONTAL);
        meta.setGravity(Gravity.CENTER_VERTICAL);

        String lab=flowActive
                        ?flowTitle(activeFlowKind).toUpperCase(Locale.ROOT)
                        :"mind_quick".equals(mode)
                        ?"КОРОТКАЯ ПРОВЕРКА"
                        :"mind_exam".equals(mode)
                                ?"ИТОГОВЫЙ ЭКЗАМЕН"
                                :modeTitle(mode)
                                    .toUpperCase(Locale.ROOT);

        meta.addView(
                kicker(
                        lab,
                        isMindMode(mode)?C_SAGE:C_BLUE
                ),
                new LinearLayout.LayoutParams(0,-2,1)
        );

        Button jump=outline(flowActive?(activeFlowIndex+1)+" / "+activeFlow.size():(idx+1)+" / "+a.length()+"  ▾");

        final int ci=idx;

        jump.setOnClickListener(v->{if(flowActive)toast(flowTitle(activeFlowKind)+" · задание "+(activeFlowIndex+1)+" из "+activeFlow.size());else showQuestionPicker(mode,ci,a.length());});

        meta.addView(
                jump,
                new LinearLayout.LayoutParams(
                        dp(100),
                        dp(44)
                )
        );

        page.addView(meta);

        ProgressBar pb=progressBar(
                flowActive?(activeFlowIndex+1)*100/activeFlow.size():(idx+1)*100/a.length(),
                isMindMode(mode)?C_SAGE:C_BLUE
        );

        LinearLayout.LayoutParams plp=
                new LinearLayout.LayoutParams(-1,dp(8));

        plp.setMargins(
                0,
                dp(8),
                0,
                dp(9)
        );

        page.addView(pb,plp);

        if(!flowActive)addQuizQuickNavigation(mode,idx,a.length());

        String qType=mindQuestionType(q);

        if(mode.equals("match")||"match".equals(qType)){
            renderMatch(
                    q,
                    mode,
                    idx,
                    a.length()
            );
            return;
        }

        if(
                mode.equals("free")
                ||
                (
                    isMindMode(mode)
                    &&
                    "self".equals(qType)
                )
        ){
            renderFree(
                    q,
                    mode,
                    idx,
                    a.length()
            );
            return;
        }

        if(mode.equals("multi")||"multi".equals(qType)){
            renderMulti(
                    q,
                    mode,
                    idx,
                    a.length()
            );
            return;
        }

        renderMcq(
                q,
                mode,
                idx,
                a.length()
        );
    }

    private void addQuizQuickNavigation(
            String mode,
            int idx,
            int total
    ){
        LinearLayout nav=new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);

        Button first=outline("↺ С 1 вопроса");
        first.setTextSize(sz(12.2f));
        first.setSingleLine(true);

        Button prev=outline("← Предыдущий");
        prev.setTextSize(sz(11.7f));
        prev.setSingleLine(true);

        Button next=outline("Следующий →");
        next.setTextSize(sz(11.7f));
        next.setSingleLine(true);

        if(idx==0){
            first.setEnabled(false);
            prev.setEnabled(false);
            first.setAlpha(.45f);
            prev.setAlpha(.45f);
        }else{
            first.setOnClickListener(
                    v->renderNativeQuiz(
                            mode,
                            0,
                            true
                    )
            );

            final int pi=idx-1;

            prev.setOnClickListener(
                    v->renderNativeQuiz(
                            mode,
                            pi,
                            true
                    )
            );
        }

        if(idx>=total-1){
            next.setEnabled(false);
            next.setAlpha(.45f);
        }else{
            final int ni=idx+1;
            next.setOnClickListener(
                    v->renderNativeQuiz(
                            mode,
                            ni,
                            true
                    )
            );
        }

        LinearLayout.LayoutParams a=
                new LinearLayout.LayoutParams(
                        0,
                        dp(48),
                        1
                );

        LinearLayout.LayoutParams b=
                new LinearLayout.LayoutParams(
                        0,
                        dp(48),
                        1
                );

        b.setMargins(dp(6),0,0,0);

        LinearLayout.LayoutParams c=
                new LinearLayout.LayoutParams(
                        0,
                        dp(48),
                        1
                );

        c.setMargins(dp(6),0,0,0);

        nav.addView(first,a);
        nav.addView(prev,b);
        nav.addView(next,c);

        LinearLayout.LayoutParams np=
                new LinearLayout.LayoutParams(-1,-2);

        np.setMargins(
                0,
                0,
                0,
                dp(7)
        );

        page.addView(nav,np);
    }

    private void showQuestionPicker(
            String mode,
            int currentIdx,
            int totalHint
    ){
        showQuestionPicker(mode,currentIdx,totalHint,0);
    }

    private void showQuestionPicker(String mode,int currentIdx,int totalHint,int initialFilter){
        final JSONArray data=quizArray(mode);
        final int total=data.length();

        final HashSet<String> answered=
                new HashSet<>(
                        prefs.getStringSet(
                                "answered_ids",
                                new HashSet<>()
                        )
                );

        final HashSet<String> wrong=
                new HashSet<>(
                        prefs.getStringSet(
                                "wrong_ids",
                                new HashSet<>()
                        )
                );

        final HashSet<String> corrected=
                new HashSet<>(
                        prefs.getStringSet(
                                "corrected_ids",
                                new HashSet<>()
                        )
                );

        final HashSet<String> bookmarks=
                new HashSet<>(
                        prefs.getStringSet(
                                "bookmarks",
                                new HashSet<>()
                        )
                );

        int answeredCount=0;
        int wrongCount=0;
        int correctedCount=0;
        int bookmarkCount=0;

        for(int i=0;i<total;i++){
            JSONObject q=data.optJSONObject(i);
            if(q==null)continue;

            String id=qid(mode,q);

            if(answered.contains(id))
                answeredCount++;

            if(wrong.contains(id))
                wrongCount++;

            if(corrected.contains(id))
                correctedCount++;

            if(bookmarks.contains(id))
                bookmarkCount++;
        }

        int correctCount=
                Math.max(
                        0,
                        answeredCount-wrongCount
                );

        final Dialog d=new Dialog(this);

        LinearLayout shell=newSurface(
                dark?Color.rgb(34,41,37):panel(),
                28,
                14,
                8
        );

        LinearLayout head=new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        head.addView(
                text(
                        "Все вопросы",
                        22,
                        ink(),
                        true
                ),
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1
                )
        );

        Button close=outline("×");
        close.setTextSize(sz(23));
        close.setMinWidth(0);
        close.setMinimumWidth(0);

        head.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(48),
                        dp(48)
                )
        );

        shell.addView(head);

        TextView summary=text(
                "Отвечено: "+answeredCount+
                " из "+total+
                "   •   Верно: "+correctCount+
                "   •   Ошибки: "+wrongCount+
                "   •   Исправлено: "+correctedCount,
                12.8f,
                muted(),
                false
        );

        summary.setPadding(
                0,
                dp(3),
                0,
                dp(8)
        );

        shell.addView(summary);

        LinearLayout tabs=new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);

        Button all=outline(
                "Все · "+total
        );

        Button errors=outline(
                "Ошибки · "+wrongCount
        );

        Button saved=outline(
                "Закладки · "+bookmarkCount
        );

        all.setTextSize(sz(11.8f));
        errors.setTextSize(sz(11.8f));
        saved.setTextSize(sz(11.8f));

        all.setSingleLine(true);
        errors.setSingleLine(true);
        saved.setSingleLine(true);

        LinearLayout.LayoutParams t1=
                new LinearLayout.LayoutParams(
                        0,
                        dp(48),
                        1
                );

        LinearLayout.LayoutParams t2=
                new LinearLayout.LayoutParams(
                        0,
                        dp(48),
                        1
                );

        t2.setMargins(dp(6),0,0,0);

        LinearLayout.LayoutParams t3=
                new LinearLayout.LayoutParams(
                        0,
                        dp(48),
                        1
                );

        t3.setMargins(dp(6),0,0,0);

        tabs.addView(all,t1);
        tabs.addView(errors,t2);
        tabs.addView(saved,t3);

        shell.addView(tabs);

        TextView legend=text(
                "✓ верно  ·  × ошибка  ·  ↻ исправлено  ·  ☆ закладка",
                11.8f,
                muted(),
                false
        );

        legend.setPadding(
                0,
                dp(9),
                0,
                dp(5)
        );

        shell.addView(legend);

        final int[] filter={0};

        final ArrayList<Integer> visible=
                new ArrayList<>();

        for(int i=0;i<total;i++)
            visible.add(i);

        GridView grid=new GridView(this);

        grid.setNumColumns(Math.max(3,Math.min(6,(int)(getResources().getDisplayMetrics().widthPixels / (getResources().getDisplayMetrics().density * 58 * fontScale)))));
        grid.setHorizontalSpacing(dp(6));
        grid.setVerticalSpacing(dp(6));
        grid.setStretchMode(
                GridView.STRETCH_COLUMN_WIDTH
        );
        grid.setClipToPadding(false);
        grid.setPadding(
                0,
                dp(3),
                0,
                dp(4)
        );

        final BaseAdapter adapter=
                new BaseAdapter(){

            @Override
            public int getCount(){
                return visible.size();
            }

            @Override
            public Object getItem(int position){
                return visible.get(position);
            }

            @Override
            public long getItemId(int position){
                return visible.get(position);
            }

            @Override
            public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent
            ){
                TextView cell=
                        convertView instanceof TextView
                                ?(TextView)convertView
                                :text(
                                        "",
                                        13.2f,
                                        ink(),
                                        true
                                );

                int qi=visible.get(position);

                JSONObject q=
                        data.optJSONObject(qi);

                String id=
                        q==null
                                ?mode+":"+qi
                                :qid(mode,q);

                boolean isAnswered=
                        answered.contains(id);

                boolean isWrong=
                        wrong.contains(id);

                boolean isCorrected=
                        corrected.contains(id)
                        && !isWrong;

                boolean isSaved=
                        bookmarks.contains(id);

                String state="";

                if(isWrong)
                    state="×";
                else if(isCorrected)
                    state="↻";
                else if(isAnswered)
                    state="✓";

                if(isSaved)
                    state+=
                            state.isEmpty()
                                    ?"☆"
                                    :"  ☆";

                cell.setText(
                        String.valueOf(qi+1)
                        +
                        (
                            state.isEmpty()
                                    ?""
                                    :"\n"+state
                        )
                );

                cell.setGravity(Gravity.CENTER);
                cell.setLineSpacing(0,1f);

                cell.setLayoutParams(
                        new AbsListView.LayoutParams(
                                -1,
                                dp(64)
                        )
                );

                int fill=panel();
                int stroke=line();
                int txt=muted();

                if(isWrong){
                    fill=dark
                            ?Color.rgb(62,43,42)
                            :C_BAD_BG;
                    stroke=C_BAD;
                    txt=C_BAD;
                }else if(isCorrected){
                    fill=sandSoft();
                    stroke=Color.rgb(166,129,69);
                    txt=dark
                            ?Color.rgb(211,183,128)
                            :Color.rgb(139,101,45);
                }else if(isAnswered){
                    fill=sageSoft();
                    stroke=blend(
                            C_SAGE,
                            line(),
                            .42f
                    );
                    txt=C_SAGE;
                }else if(isSaved){
                    fill=lavSoft();
                    stroke=Color.rgb(126,108,144);
                    txt=dark
                            ?Color.rgb(193,181,207)
                            :Color.rgb(112,92,132);
                }

                boolean current=
                        qi==currentIdx;

                if(current)
                    stroke=C_SAGE;

                cell.setTextColor(txt);

                cell.setBackground(
                        surfaceBg(
                                fill,
                                dark
                                        ?fill
                                        :blend(
                                                fill,
                                                Color.WHITE,
                                                .15f
                                        ),
                                14,
                                stroke
                        )
                );

                cell.setElevation(0f);

                return cell;
            }
        };

        grid.setAdapter(adapter);

        Runnable rebuild=()->{
            visible.clear();

            for(int i=0;i<total;i++){
                JSONObject q=
                        data.optJSONObject(i);

                if(q==null)
                    continue;

                String id=qid(mode,q);

                if(
                    filter[0]==1
                    &&
                    !wrong.contains(id)
                )
                    continue;

                if(
                    filter[0]==2
                    &&
                    !bookmarks.contains(id)
                )
                    continue;

                visible.add(i);
            }

            adapter.notifyDataSetChanged();
        };

        all.setOnClickListener(v->{
            filter[0]=0;
            rebuild.run();

            styleOverviewTab(
                    all,
                    true,
                    C_SAGE
            );

            styleOverviewTab(
                    errors,
                    false,
                    C_BAD
            );

            styleOverviewTab(
                    saved,
                    false,
                    Color.rgb(112,96,134)
            );
        });

        errors.setOnClickListener(v->{
            filter[0]=1;
            rebuild.run();

            styleOverviewTab(
                    all,
                    false,
                    C_SAGE
            );

            styleOverviewTab(
                    errors,
                    true,
                    C_BAD
            );

            styleOverviewTab(
                    saved,
                    false,
                    Color.rgb(112,96,134)
            );
        });

        saved.setOnClickListener(v->{
            filter[0]=2;
            rebuild.run();

            styleOverviewTab(
                    all,
                    false,
                    C_SAGE
            );

            styleOverviewTab(
                    errors,
                    false,
                    C_BAD
            );

            styleOverviewTab(
                    saved,
                    true,
                    Color.rgb(112,96,134)
            );
        });

        styleOverviewTab(
                all,
                true,
                C_SAGE
        );

        styleOverviewTab(
                errors,
                false,
                C_BAD
        );

        styleOverviewTab(
                saved,
                false,
                Color.rgb(112,96,134)
        );

        shell.addView(
                grid,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1
                )
        );

        grid.setOnItemClickListener(
                (parent,view,position,id)->{
                    int target=
                            visible.get(position);

                    d.dismiss();

                    renderNativeQuiz(
                            mode,
                            target,
                            true
                    );
                }
        );

        close.setOnClickListener(
                v->d.dismiss()
        );

        if(initialFilter==1)errors.performClick();
        else if(initialFilter==2)saved.performClick();
        d.setContentView(shell);
        d.show();

        Window w=d.getWindow();

        if(w!=null){
            w.setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            int sw=getResources()
                    .getDisplayMetrics()
                    .widthPixels;

            int sh=getResources()
                    .getDisplayMetrics()
                    .heightPixels;

            w.setLayout(
                    (int)(sw*.94f),
                    (int)(sh*.82f)
            );
        }
    }

    private void styleOverviewTab(
            Button b,
            boolean active,
            int accent
    ){
        int fill=
                active
                        ?accent
                        :(
                            dark
                                    ?Color.rgb(43,50,46)
                                    :Color.rgb(250,248,243)
                        );

        b.setTextColor(
                active
                        ?Color.WHITE
                        :ink()
        );

        b.setBackground(
                surfaceBg(
                        fill,
                        active
                                ?blend(
                                        fill,
                                        Color.BLACK,
                                        .07f
                                )
                                :(
                                    dark
                                            ?Color.rgb(39,46,42)
                                            :Color.rgb(247,244,237)
                                ),
                        16,
                        active?accent:line()
                )
        );

        b.setElevation(0f);
    }

    private String modeTitle(String m){switch(m){case"classic":return"Классическая викторина";case"alfatiha_medium":return"Аль-Фатиха · средний";case"multi":return"Два правильных";case"match":return"Сопоставление";case"hadith":return"Хадис → смысл";case"free":return"Без вариантов";case"expert":return"Эксперт";case"prayer_medium":return"Тайны молитвы · средний";case"prayer_hard":return"Тайны молитвы · сложный";case"mind_quick":return"Проверка понимания";case"mind_exam":return"Итоговый экзамен";case"mind_mistakes":return"Ошибки осознанного чтения";case"mind_life":return"Жизненные ситуации";}return"Викторина";}
    private String qText(JSONObject q,String mode){if(mode.equals("hadith"))return q.optString("hadith")+"\n\n"+q.optString("question");if(isMindMode(mode))return q.optString("q");return q.optString("question");}

    private JSONArray optionsAsArray(JSONObject q,String mode){
        Object o=q.opt("options");if(o instanceof JSONArray)return(JSONArray)o;
        if(o instanceof JSONObject){JSONObject jo=(JSONObject)o;JSONArray a=new JSONArray();for(String k:new String[]{"A","B","C","D","E","F"})if(jo.has(k)){Object v=jo.opt(k);if(v instanceof JSONObject)a.put(((JSONObject)v).optString("text"));else a.put(String.valueOf(v));}return a;}
        o=q.opt("opts");return o instanceof JSONArray?(JSONArray)o:new JSONArray();
    }

    private int correctIndex(JSONObject q,String mode){Object c=q.opt("correct");if(c instanceof Number)return((Number)c).intValue();if(c!=null){String z=String.valueOf(c);if(z.length()==1&&Character.isLetter(z.charAt(0)))return Character.toUpperCase(z.charAt(0))-'A';try{return Integer.parseInt(z);}catch(Exception e){}}if(isMindMode(mode))return q.optInt("a",-1);return-1;}

    private String explanation(JSONObject q,String mode,int selected){
        if(mode.equals("classic")){JSONObject opts=q.optJSONObject("options");String key=String.valueOf((char)('A'+selected));return opts!=null&&opts.optJSONObject(key)!=null?opts.optJSONObject(key).optString("explanation"):q.optString("note");}
        JSONArray ex=q.optJSONArray("explanations");if(ex!=null&&selected>=0&&selected<ex.length())return ex.optString(selected);return q.optString("why",q.optString("note"));
    }

    private String sources(JSONObject q){Object so=q.opt("sources");if(so instanceof String&&!((String)so).isEmpty())return(String)so;JSONArray a=so instanceof JSONArray?(JSONArray)so:q.optJSONArray("sourceList");StringBuilder b=new StringBuilder();if(a!=null)for(int i=0;i<a.length();i++){Object x=a.opt(i);if(x instanceof JSONObject){JSONObject o=(JSONObject)x;b.append("• ").append(o.optString("label"));String d=o.optString("detail");if(!d.isEmpty())b.append(" — ").append(d);b.append("\n");}else b.append("• ").append(String.valueOf(x)).append("\n");}String src=q.optString("src");if(!src.isEmpty()){if(b.length()>0)b.append("\n");b.append(src);}return b.toString().trim();}

    private int choiceTone(int i){int[] p={blueSoft(),sageSoft(),sandSoft(),lavSoft()};return p[i%p.length];}

    private ChoiceView choice(int i,String label,boolean multi){
        ChoiceView cv=new ChoiceView();cv.index=i;
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.HORIZONTAL);root.setGravity(Gravity.CENTER_VERTICAL);root.setPadding(dp(12),dp(12),dp(14),dp(12));root.setElevation(0f);
        TextView marker=text(String.valueOf(i+1),15,i%2==0?C_BLUE:C_SAGE,true);marker.setGravity(Gravity.CENTER);marker.setBackground(solidBg(dark?Color.rgb(48,55,51):blend(choiceTone(i),Color.WHITE,.28f),14,line()));root.addView(marker,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView tv=text(label,15.5f,ink(),false);tv.setPadding(dp(14),0,0,0);root.addView(tv,new LinearLayout.LayoutParams(0,-2,1));
        cv.root=root;cv.marker=marker;cv.label=tv;renderChoice(cv,false,false,false);return cv;
    }

    private void renderChoice(ChoiceView cv,boolean selected,boolean correct,boolean wrong){
        cv.selected=selected;int fill=choiceTone(cv.index),stroke=line(),markFill=dark?Color.rgb(48,55,51):blend(fill,Color.WHITE,.18f),markText=cv.index%2==0?C_BLUE:C_SAGE;
        if(selected){stroke=cv.index%2==0?C_BLUE:C_SAGE;fill=dark?blend(stroke,Color.BLACK,.55f):blend(stroke,Color.WHITE,.82f);markFill=stroke;markText=Color.WHITE;}
        if(correct){stroke=C_GOOD;fill=dark?Color.rgb(37,63,50):C_GOOD_BG;markFill=C_GOOD;markText=Color.WHITE;}
        if(wrong){stroke=C_BAD;fill=dark?Color.rgb(68,42,42):C_BAD_BG;markFill=C_BAD;markText=Color.WHITE;}
        cv.root.setBackground(surfaceBg(fill,dark?fill:blend(fill,Color.WHITE,.13f),22,stroke));cv.root.setElevation(0f);
        cv.marker.setBackground(solidBg(markFill,14,selected||correct||wrong?stroke:line()));cv.marker.setTextColor(markText);cv.marker.setText(correct?"✓":wrong?"×":String.valueOf(cv.index+1));cv.label.setTypeface(tf(selected||correct));
    }

    private void renderMcq(
            JSONObject q,
            String mode,
            int idx,
            int total
    ){
        LinearLayout qc=card(panel());

        String format=q.optString("format");
        if(!format.isEmpty())qc.addView(kicker(format,C_BLUE));

        qc.addView(
                text(
                        qText(q,mode),
                        20.5f,
                        ink(),
                        false
                )
        );

        JSONArray opts=
                optionsAsArray(q,mode);

        ArrayList<ChoiceView> choices=
                new ArrayList<>();

        final int[] selected={-1};
        final boolean[] locked={false};

        final boolean autoCheck=
                true; // Single-answer questions are checked immediately.

        final Button check=
                action(
                        "Проверить",
                        C_SAGE
                );

        for(int i=0;i<opts.length();i++){
            ChoiceView cv=
                    choice(
                            i,
                            opts.optString(i),
                            false
                    );

            LinearLayout.LayoutParams lp=
                    new LinearLayout.LayoutParams(
                            -1,
                            -2
                    );

            lp.setMargins(
                    0,
                    dp(6),
                    0,
                    dp(6)
            );

            qc.addView(cv.root,lp);
            choices.add(cv);

            final int ix=i;

            cv.root.setOnClickListener(v->{
                if(locked[0])
                    return;

                selected[0]=ix;

                for(ChoiceView x:choices){
                    renderChoice(
                            x,
                            x.index==ix,
                            false,
                            false
                    );
                }

                if(autoCheck){
                    locked[0]=true;

                    finishMcqAnswer(
                            q,
                            mode,
                            idx,
                            total,
                            opts,
                            choices,
                            ix,
                            check,
                            false
                    );
                }
            });
        }

        if(!autoCheck)
            qc.addView(check);

        bookmarkButton(
                q,
                mode,
                qc
        );

        qc.addView(
                contentActions(
                        "",
                        quizQuestionShareText(
                                q,
                                mode
                        ),
                        false
                )
        );

        if(!autoCheck){
            check.setOnClickListener(v->{
                if(locked[0])
                    return;

                if(selected[0]<0){
                    toast("Выберите ответ");
                    return;
                }

                locked[0]=true;

                finishMcqAnswer(
                        q,
                        mode,
                        idx,
                        total,
                        opts,
                        choices,
                        selected[0],
                        check,
                        true
                );
            });
        }
    }

    private void finishMcqAnswer(
            JSONObject q,
            String mode,
            int idx,
            int total,
            JSONArray opts,
            ArrayList<ChoiceView> choices,
            int sel,
            Button check,
            boolean showCheckState
    ){
        int correct=
                correctIndex(
                        q,
                        mode
                );

        boolean ok=
                sel==correct;

        for(ChoiceView x:choices){
            renderChoice(
                    x,
                    x.index==sel,
                    x.index==correct,
                    x.index==sel&&!ok
            );

            x.root.setOnClickListener(null);
        }

        record(
                mode,
                q,
                ok
        );

        LinearLayout result=card(
                ok
                        ?(
                            dark
                                    ?Color.rgb(36,60,48)
                                    :C_GOOD_BG
                        )
                        :(
                            dark
                                    ?Color.rgb(64,42,41)
                                    :C_BAD_BG
                        )
        );

        result.addView(
                text(
                        ok
                                ?"✓ Верно"
                                :"✕ Неверно. Правильный ответ: "
                                    +(
                                        correct>=0
                                                ?correct+1
                                                :"—"
                                    ),
                        18,
                        ok?C_GOOD:C_BAD,
                        true
                )
        );

        String ex=
                explanation(
                        q,
                        mode,
                        sel
                );

        if(!ex.isEmpty())
            addParagraphs(
                    result,
                    ex,
                    14.8f
            );

        String src=sources(q);

        if(!src.isEmpty()){
            result.addView(
                    text(
                            "Источник: "+src,
                            12.7f,
                            muted(),
                            false
                    )
            );
        }

        addAllExplanations(
                q,
                mode,
                result,
                opts.length()
        );

        result.addView(
                contentActions(
                        "",
                        quizResultShareText(
                                q,
                                mode,
                                correct
                        ),
                        false
                )
        );

        Button next=action(answerNextLabel(mode,q,idx,total),C_BLUE);

        next.setOnClickListener(v->goAfterAnswer(mode,q,idx,total));

        result.addView(next);

        if(showCheckState)
            markDone(
                    check,
                    "Ответ проверен"
            );

        result.post(()->{
            int y=Math.max(
                    0,
                    result.getTop()-dp(18)
            );

            scroll.smoothScrollTo(
                    0,
                    y
            );
        });
    }

    private void addAllExplanations(JSONObject q,String mode,LinearLayout parent,int count){
        if(!"classic".equals(mode)&&q.optJSONArray("explanations")==null)return;
        boolean has=false;for(int i=0;i<count;i++)if(!explanation(q,mode,i).isEmpty()){has=true;break;}if(!has)return;
        Button more=outline("Почему другие варианты почти правильные?   ↓");parent.addView(more,new LinearLayout.LayoutParams(-1,dp(52)));LinearLayout h=newSurface(panel(),16,13,1);h.setVisibility(View.GONE);
        for(int i=0;i<count;i++){String e=explanation(q,mode,i);if(e.isEmpty())continue;h.addView(text((i+1)+". "+e,13.7f,ink(),false));}
        parent.addView(h);more.setOnClickListener(v->toggleInline(h,more,"Почему другие варианты почти правильные?   ↓","Скрыть разбор вариантов   ↑"));
    }

    private void renderMulti(JSONObject q,String mode,int idx,int total){
        LinearLayout qc=card(panel());String format=q.optString("format");if(!format.isEmpty())qc.addView(kicker(format,C_BLUE));qc.addView(text(qText(q,mode),20.5f,ink(),false));qc.addView(text("Выберите все верные ответы. Нажатый вариант заметно выделяется рамкой и номером.",13.5f,muted(),false));JSONArray opts=optionsAsArray(q,mode);ArrayList<ChoiceView> choices=new ArrayList<>();boolean[] selected=new boolean[opts.length()];
        for(int i=0;i<opts.length();i++){ChoiceView cv=choice(i,opts.optString(i),true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(6));qc.addView(cv.root,lp);choices.add(cv);final int ix=i;cv.root.setOnClickListener(v->{selected[ix]=!selected[ix];renderChoice(cv,selected[ix],false,false);});}
        Button check=action("Проверить выбранные ответы",C_SAGE);qc.addView(check);bookmarkButton(q,mode,qc);qc.addView(contentActions("",quizQuestionShareText(q,mode),false));
        check.setOnClickListener(v->{JSONArray cor=q.optJSONArray("correct");HashSet<Integer> cs=new HashSet<>();if(cor!=null)for(int i=0;i<cor.length();i++){Object x=cor.opt(i);if(x instanceof Number)cs.add(((Number)x).intValue());else{String z=String.valueOf(x);try{cs.add(z.length()==1&&Character.isLetter(z.charAt(0))?Character.toUpperCase(z.charAt(0))-'A':Integer.parseInt(z));}catch(Exception ignored){}}}HashSet<Integer> us=new HashSet<>();for(int i=0;i<selected.length;i++)if(selected[i])us.add(i);if(us.size()!=cs.size()){toast("Нужно выбрать "+cs.size()+" варианта");return;}boolean ok=us.equals(cs);for(ChoiceView x:choices){renderChoice(x,selected[x.index],cs.contains(x.index),selected[x.index]&&!cs.contains(x.index));x.root.setOnClickListener(null);}record(mode,q,ok);LinearLayout r=card(ok?(dark?Color.rgb(36,60,48):C_GOOD_BG):(dark?Color.rgb(64,42,41):C_BAD_BG));r.addView(text(ok?"✓ Верно":"✕ Есть неточность. Правильные: "+numbers(cs),18,ok?C_GOOD:C_BAD,true));String n=q.optString("note");if(!n.isEmpty())addParagraphs(r,n,14.5f);String src=sources(q);if(!src.isEmpty())r.addView(text("Источник: "+src,12.7f,muted(),false));r.addView(contentActions("",quizMultiResultShareText(q,mode,cs),false));Button next=action(answerNextLabel(mode,q,idx,total),C_BLUE);next.setOnClickListener(x->goAfterAnswer(mode,q,idx,total));r.addView(next);markDone(check,"Ответ проверен");});
    }

    private String numbers(Set<Integer>s){ArrayList<Integer>a=new ArrayList<>(s);Collections.sort(a);StringBuilder b=new StringBuilder();for(int x:a){if(b.length()>0)b.append(", ");b.append(x+1);}return b.toString();}

    private void renderMatch(JSONObject q,String mode,int idx,int total){
        LinearLayout qc=card(panel());qc.addView(kicker("СОПОСТАВЛЕНИЕ",C_BLUE));qc.addView(text(q.optString("title"),20,ink(),true));JSONArray left=q.optJSONArray("left"),right=q.optJSONArray("right"),ans=q.optJSONArray("answer");ArrayList<Spinner> spins=new ArrayList<>();ArrayList<String> values=new ArrayList<>();values.add("— Выберите —");for(int j=0;j<right.length();j++)values.add((j+1)+". "+right.optString(j));
        for(int i=0;i<left.length();i++){LinearLayout item=newSurface(choiceTone(i),18,12,1);item.addView(text((i+1)+". "+left.optString(i),14.5f,ink(),true));Spinner sp=new Spinner(this);ArrayAdapter<String> ad=themedSpinnerAdapter(values);sp.setAdapter(ad);sp.setPopupBackgroundDrawable(solidBg(panel(),14,line()));item.addView(sp);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(5),0,dp(5));qc.addView(item,lp);spins.add(sp);}
        Button check=action("Проверить соответствие",C_SAGE);qc.addView(check);qc.addView(contentActions("",quizQuestionShareText(q,mode),false));check.setOnClickListener(v->{boolean ok=true;for(int i=0;i<spins.size();i++){int sel=spins.get(i).getSelectedItemPosition()-1;if(sel<0){toast("Заполните все соответствия");return;}int correct=ans.optInt(i,-1);if(sel!=correct)ok=false;}record(mode,q,ok);LinearLayout r=card(ok?(dark?Color.rgb(36,60,48):C_GOOD_BG):(dark?Color.rgb(64,42,41):C_BAD_BG));r.addView(text(ok?"✓ Всё верно":"✕ Есть неточности",18,ok?C_GOOD:C_BAD,true));JSONArray ex=q.optJSONArray("explanations");if(ex!=null)for(int i=0;i<ex.length();i++)r.addView(text("• "+ex.optString(i),14,ink(),false));String src=sources(q);if(!src.isEmpty())r.addView(text("Источник: "+src,12.7f,muted(),false));r.addView(contentActions("",quizMatchResultShareText(q),false));Button next=action(answerNextLabel(mode,q,idx,total),C_BLUE);next.setOnClickListener(x->goAfterAnswer(mode,q,idx,total));r.addView(next);markDone(check,"Ответ проверен");});
    }

    private void renderFree(JSONObject q,String mode,int idx,int total){
        LinearLayout qc=card(panel());String format=q.optString("format");if(!format.isEmpty())qc.addView(kicker(format,C_BLUE));String question=isMindMode(mode)?q.optString("q"):q.optString("question");qc.addView(text(question,20.5f,ink(),false));EditText ed=new EditText(this);ed.setHint("Введите ответ своими словами");ed.setTextColor(ink());ed.setHintTextColor(muted());ed.setTextSize(sz(15));ed.setMinLines(4);ed.setGravity(Gravity.TOP);ed.setPadding(dp(14),dp(14),dp(14),dp(14));ed.setBackground(surfaceBg(dark?Color.rgb(43,50,46):Color.rgb(250,249,245),dark?Color.rgb(40,47,43):Color.rgb(247,244,237),16,line()));qc.addView(ed,new LinearLayout.LayoutParams(-1,dp(150)));qc.addView(contentActions("",quizQuestionShareText(q,mode),false));Button show=action("Показать эталон и проверить себя",C_SAGE);qc.addView(show);show.setOnClickListener(v->{hideKeyboard(ed);String model=q.optString("model");String key=q.optString("key");LinearLayout r=card(blueSoft());r.addView(kicker("ЭТАЛОН ОТВЕТА",C_BLUE));addParagraphs(r,model,14.8f);if(!key.isEmpty())r.addView(text("Ключ: "+key,13,muted(),false));String src=sources(q);if(!src.isEmpty())r.addView(text("Источник: "+src,12.5f,muted(),false));r.addView(contentActions("",freeResultShareText(q,mode),false));r.addView(text("Оцените себя:",14.5f,ink(),true));LinearLayout row=new LinearLayout(this);Button knew=outline("Знал");Button no=outline("Нужно повторить");row.addView(knew,new LinearLayout.LayoutParams(0,dp(54),1));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(54),1);lp.setMargins(dp(8),0,0,0);row.addView(no,lp);r.addView(row);knew.setOnClickListener(x->{record(mode,q,true);nextFree(mode,q,idx,total);});no.setOnClickListener(x->{record(mode,q,false);nextFree(mode,q,idx,total);});markDone(show,"Эталон показан");});
    }

    private void nextFree(String mode,JSONObject q,int idx,int total){goAfterAnswer(mode,q,idx,total);}

    private boolean isActiveFlowQuestion(KnowledgeAnalytics.QuestionRef ref){
        return ref!=null&&activeFlowIndex>=0&&activeFlowIndex<activeFlow.size()
                &&activeFlow.get(activeFlowIndex).canonicalId.equals(ref.canonicalId);
    }

    private void clearActiveFlow(){
        activeFlow.clear();activeFlowResults.clear();activeFlowKind="";activeFlowIndex=-1;
    }

    private void beginFlow(String kind,List<KnowledgeAnalytics.QuestionRef> questions){
        if(questions==null||questions.isEmpty()){toast("Подходящих заданий пока нет");return;}
        clearActiveFlow();activeFlowKind=kind;activeFlow.addAll(questions);activeFlowIndex=0;
        openQuestion(activeFlow.get(0),true);
    }

    private void openQuestion(KnowledgeAnalytics.QuestionRef ref,boolean push){
        if(ref==null)return;
        if("mind_mistakes".equals(ref.mode))renderMindMistakes(ref.index,push);
        else if("mind_life".equals(ref.mode))renderMindLife(ref.index,push);
        else renderNativeQuiz(ref.mode,ref.index,push);
    }

    private void goAfterAnswer(String mode,JSONObject q,int idx,int total){
        if(advanceActiveFlow(mode,q))return;
        if(idx+1<total)renderNativeQuiz(mode,idx+1,true);else finishMode(mode);
    }

    private String answerNextLabel(String mode,JSONObject q,int idx,int total){
        KnowledgeAnalytics.QuestionRef ref=knowledgeCatalog().byState(qid(mode,q));
        if(isActiveFlowQuestion(ref))return activeFlowIndex+1<activeFlow.size()?"Следующее задание":"Завершить";
        return idx+1<total?"Следующий вопрос":"Завершить";
    }

    private boolean advanceActiveFlow(String mode,JSONObject q){
        KnowledgeAnalytics.QuestionRef ref=knowledgeCatalog().byState(qid(mode,q));
        if(!isActiveFlowQuestion(ref))return false;
        if(activeFlowIndex+1<activeFlow.size()){
            activeFlowIndex++;openQuestion(activeFlow.get(activeFlowIndex),true);
        }else completeActiveFlow();
        return true;
    }

    private boolean examFlow(){return activeFlowKind.startsWith("exam_");}

    private String flowTitle(String kind){
        if("review_due".equals(kind))return "Интервальное повторение";
        if("review_today".equals(kind))return "Очередь повторения";
        if("review_errors".equals(kind))return "Работа над ошибками";
        if("review_adaptive".equals(kind))return "Адаптивная тренировка";
        if("exam_final".equals(kind))return "Итоговый экзамен";
        if("exam_weak".equals(kind))return "Экзамен по слабым темам";
        if("exam_repeat".equals(kind))return "Повторный экзамен";
        return "Закрепление знаний";
    }

    private void completeActiveFlow(){
        int correct=0;for(Boolean value:activeFlowResults.values())if(Boolean.TRUE.equals(value))correct++;
        int total=activeFlow.size();
        ArrayList<String> weak=weakAreasForResults(activeFlow,activeFlowResults);
        int previous=-1;
        KnowledgeAnalytics model=analytics();
        if(examFlow()){
            String examType=activeFlowKind.substring("exam_".length());
            for(KnowledgeAnalytics.ExamRecord r:model.examHistory())if(examType.equals(r.type)){previous=r.percent;break;}
            model.saveExam(examType,correct,total,weak);
        }
        prefs.edit().putString("flow_result_kind",activeFlowKind)
                .putInt("flow_result_correct",correct).putInt("flow_result_total",total)
                .putInt("flow_result_previous",previous).putString("flow_result_weak",join(weak,","))
                .putString("flow_result_areas",encodeFlowAreas(activeFlow,activeFlowResults)).apply();
        clearActiveFlow();renderFlowResult(true);
    }

    private ArrayList<String> weakAreasForResults(List<KnowledgeAnalytics.QuestionRef> refs,Map<String,Boolean> results){
        LinkedHashMap<String,int[]> stats=new LinkedHashMap<>();
        for(KnowledgeAnalytics.QuestionRef q:refs){int[] n=stats.get(q.area);if(n==null){n=new int[2];stats.put(q.area,n);}n[0]++;if(Boolean.TRUE.equals(results.get(q.canonicalId)))n[1]++;}
        ArrayList<Map.Entry<String,int[]>> entries=new ArrayList<>(stats.entrySet());
        entries.sort((a,b)->Integer.compare(a.getValue()[1]*100/Math.max(1,a.getValue()[0]),b.getValue()[1]*100/Math.max(1,b.getValue()[0])));
        ArrayList<String> out=new ArrayList<>();for(Map.Entry<String,int[]> e:entries)if(e.getValue()[1]<e.getValue()[0]&&out.size()<3)out.add(e.getKey());return out;
    }

    private String encodeFlowAreas(List<KnowledgeAnalytics.QuestionRef> refs,Map<String,Boolean> results){
        LinkedHashMap<String,int[]> stats=new LinkedHashMap<>();for(KnowledgeAnalytics.QuestionRef q:refs){int[] n=stats.get(q.area);if(n==null){n=new int[2];stats.put(q.area,n);}n[0]++;if(Boolean.TRUE.equals(results.get(q.canonicalId)))n[1]++;}StringBuilder out=new StringBuilder();for(Map.Entry<String,int[]> e:stats.entrySet()){if(out.length()>0)out.append(';');out.append(e.getKey()).append(':').append(e.getValue()[1]).append(':').append(e.getValue()[0]);}return out.toString();
    }

    private String join(Collection<String> values,String separator){StringBuilder b=new StringBuilder();for(String value:values){if(b.length()>0)b.append(separator);b.append(value);}return b.toString();}

    private void finishMode(String mode){
        KnowledgeAnalytics.AttemptResult result=analytics().finishAttempt(mode);
        prefs.edit().putString("quiz_result_mode",mode).putInt("quiz_result_correct",result.correct)
                .putInt("quiz_result_total",result.total).putInt("quiz_result_first",result.firstPercent)
                .putInt("quiz_result_previous",result.previousPercent).putBoolean("quiz_result_repeat",result.repeat).apply();
        if(isMindMode(mode))renderMindAssessmentResult(mode,true);else renderQuizResult(mode,true);
    }
    private void hideKeyboard(View v){InputMethodManager im=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(im!=null)im.hideSoftInputFromWindow(v.getWindowToken(),0);}

    private void bookmarkButton(JSONObject q,String mode,LinearLayout parent){Button b=outline(isBookmarked(mode,q)?"★ В закладках":"☆ В закладки");b.setOnClickListener(v->{toggleBookmark(mode,q);b.setText(isBookmarked(mode,q)?"★ В закладках":"☆ В закладки");});parent.addView(b,new LinearLayout.LayoutParams(-1,dp(50)));}
    private String qid(String mode,JSONObject q){String id=q.optString("num");if(id.isEmpty())id=q.optString("id");if(id.isEmpty())id=String.valueOf(q.optString("question",q.optString("q")).hashCode());return mode+":"+id;}
    private boolean isBookmarked(String m,JSONObject q){return prefs.getStringSet("bookmarks",new HashSet<>()).contains(qid(m,q));}
    private void toggleBookmark(String m,JSONObject q){HashSet<String>s=new HashSet<>(prefs.getStringSet("bookmarks",new HashSet<>()));String id=qid(m,q);if(!s.add(id))s.remove(id);prefs.edit().putStringSet("bookmarks",s).apply();}

    private void record(
            String mode,
            JSONObject q,
            boolean ok
    ){
        String id=qid(mode,q);
        KnowledgeAnalytics.QuestionRef ref=knowledgeCatalog().byState(id);
        KnowledgeAnalytics model=analytics();
        boolean canonicalWasWrong=ref!=null&&model.isWrong(ref);

        HashSet<String> answered=
                new HashSet<>(
                        prefs.getStringSet(
                                "answered_ids",
                                new HashSet<>()
                        )
                );

        HashSet<String> wrong=
                new HashSet<>(
                        prefs.getStringSet(
                                "wrong_ids",
                                new HashSet<>()
                        )
                );

        HashSet<String> corrected=
                new HashSet<>(
                        prefs.getStringSet(
                                "corrected_ids",
                                new HashSet<>()
                        )
                );

        boolean fresh=
                answered.add(id);

        boolean wasWrong=
                wrong.contains(id);

        SharedPreferences.Editor e=
                prefs.edit()
                     .putStringSet(
                             "answered_ids",
                             answered
                     );

        if(ok){
            wrong.remove(id);

            if(wasWrong)
                corrected.add(id);
        }else{
            wrong.add(id);
            corrected.remove(id);
        }

        e.putStringSet(
                "wrong_ids",
                wrong
        );

        e.putStringSet(
                "corrected_ids",
                corrected
        );

        if(fresh){
            e.putInt(
                    "answered_total",
                    prefs.getInt(
                            "answered_total",
                            0
                    )+1
            );

            e.putInt(
                    "correct_total",
                    prefs.getInt(
                            "correct_total",
                            0
                    )+(ok?1:0)
            );

            e.putInt(
                    "answered_"+mode,
                    prefs.getInt(
                            "answered_"+mode,
                            0
                    )+1
            );

            e.putInt(
                    "correct_"+mode,
                    prefs.getInt(
                            "correct_"+mode,
                            0
                    )+(ok?1:0)
            );
        }

        if(!fresh){
            int delta=ok&&wasWrong?1:!ok&&!wasWrong?-1:0;
            e.putInt("correct_total",Math.max(0,prefs.getInt("correct_total",0)+delta));
            e.putInt("correct_"+mode,Math.max(0,prefs.getInt("correct_"+mode,0)+delta));
        }
        e.apply();
        model.recordAnswer(ref,ok,canonicalWasWrong);
        if(isActiveFlowQuestion(ref))activeFlowResults.put(ref.canonicalId,ok);
        else model.trackAttempt(mode,ref,ok);
    }

    private void renderRepeatHub(boolean push){
        clearActiveFlow();clear("repeat","",push);currentSection="review";appTop();
        header("Закрепление знаний","Сначала возвращается материал, который уже пора повторить, затем ошибки и слабые темы.");
        KnowledgeAnalytics model=analytics();KnowledgeAnalytics.Summary s=model.summary();
        reviewFeature("1–3–7–14–30","Интервальное повторение",model.dueQuestions().size()+" сейчас","Повтор через 1, 3, 7, 14 и 30 дней. Очередь хранится только на устройстве.",C_SAGE,sageSoft(),()->renderReviewQueue("due",true));
        reviewFeature("ТЕКУЩИЕ ОШИБКИ","Работа над ошибками",s.wrong+" заданий","После правильного повторного ответа ошибка станет исправленной, но сохранится в истории аналитики.",C_BAD,dark?Color.rgb(61,43,43):C_BAD_BG,()->renderReviewQueue("errors",true));
        reviewFeature("ПО ВАШИМ РЕЗУЛЬТАТАМ","Адаптивная тренировка",Math.min(15,s.total)+" заданий","Сложные для вас темы появляются чаще, освоенные — реже. Порядок рассчитывается понятно и без случайного хаоса.",C_BLUE,blueSoft(),()->renderReviewQueue("adaptive",true));
        reviewFeature("МАТЕРИАЛЫ КУРСА","Сохранённые смыслы",materialSavedCount()+" сохранено","Карточки из разбора, связей аятов, состояния сердца и практических разделов.",Color.rgb(112,96,134),lavSoft(),()->renderSavedMaterials(true));
    }

    private void reviewFeature(String tag,String title,String count,String sub,int accent,int tone,Runnable open){
        LinearLayout c=card(tone);LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.addView(kicker(tag,accent),new LinearLayout.LayoutParams(-2,-2));body.addView(text(title,19,ink(),true));body.addView(text(sub,13.5f,muted(),false));row.addView(body,new LinearLayout.LayoutParams(0,-2,1));TextView n=text(count,15,accent,true);n.setGravity(Gravity.CENTER);n.setBackground(solidBg(panel(),14,line()));n.setPadding(dp(10),dp(10),dp(10),dp(10));row.addView(n);c.addView(row);c.setOnClickListener(v->open.run());
    }

    private void renderReviewToday(boolean push){
        KnowledgeAnalytics model=analytics();LinkedHashMap<String,KnowledgeAnalytics.QuestionRef> queue=new LinkedHashMap<>();
        for(KnowledgeAnalytics.QuestionRef q:model.dueQuestions())queue.put(q.canonicalId,q);
        for(KnowledgeAnalytics.QuestionRef q:model.errorQuestions())queue.put(q.canonicalId,q);
        renderQueuePage("Очередь повторения на сегодня","Сначала задания с подошедшим сроком, затем текущие ошибки.","today",new ArrayList<>(queue.values()),push);
    }

    private void renderReviewQueue(String kind,boolean push){
        KnowledgeAnalytics model=analytics();List<KnowledgeAnalytics.QuestionRef> questions;
        if("errors".equals(kind))questions=model.errorQuestions();
        else if("adaptive".equals(kind))questions=model.adaptiveQuestions(15);
        else questions=model.dueQuestions();
        String title="errors".equals(kind)?"Работа над ошибками":"adaptive".equals(kind)?"Адаптивная тренировка":"Интервальное повторение";
        String sub="errors".equals(kind)?"Только реальные текущие ошибки.":"adaptive".equals(kind)?"Приоритет получают слабые области, повторяющиеся ошибки и давно не проверявшийся материал.":"Задания, для которых наступила дата следующего закрепления.";
        renderQueuePage(title,sub,kind,questions,push);
    }

    private void renderQueuePage(String title,String sub,String kind,List<KnowledgeAnalytics.QuestionRef> questions,boolean push){
        clearActiveFlow();clear("reviewQueue",kind,push);currentSection="review";appTop();header(title,sub);
        if(questions.isEmpty()){
            LinearLayout empty=card(sageSoft());empty.addView(text("Сейчас очередь пуста",20,ink(),true));empty.addView(text("Новые задания появятся после ответов или когда подойдёт срок следующего повторения.",14,muted(),false));
            Button learn=action("Продолжить обучение",C_SAGE);learn.setOnClickListener(v->renderHome(true));empty.addView(learn);return;
        }
        LinearLayout summary=card(panel());summary.addView(kicker("СЕЙЧАС",C_SAGE));summary.addView(text(questions.size()+" заданий",24,ink(),true));
        Button start=action("Начать повторение",C_SAGE);final ArrayList<KnowledgeAnalytics.QuestionRef> flow=new ArrayList<>(questions);start.setOnClickListener(v->beginFlow("adaptive".equals(kind)?"review_adaptive":"errors".equals(kind)?"review_errors":"today".equals(kind)?"review_today":"review_due",flow));summary.addView(start);
        KnowledgeAnalytics model=analytics();int limit=Math.min(25,questions.size());
        for(int i=0;i<limit;i++){
            KnowledgeAnalytics.QuestionRef q=questions.get(i);LinearLayout c=card(i%2==0?panel():blueSoft());
            c.addView(kicker(modeTitle(q.mode)+" · "+KnowledgeAnalytics.areaTitle(q.area),i%2==0?C_SAGE:C_BLUE));
            c.addView(text(shortText(q.title,150),15.5f,ink(),true));c.addView(text(model.reason(q,kind),12.8f,muted(),false));
            c.setOnClickListener(v->openQuestion(q,true));
        }
        if(questions.size()>limit){TextView more=text("Ещё "+(questions.size()-limit)+" заданий войдут в очередь после показанных.",13,muted(),false);more.setGravity(Gravity.CENTER);add(more);}
    }

    private void renderSavedMaterials(boolean push){
        clearActiveFlow();clear("savedMaterials","",push);currentSection="review";appTop();header("Сохранённые смыслы","Материалы курса, отмеченные звёздочкой.");
        ArrayList<String> ids=new ArrayList<>(prefs.getStringSet("material_bookmarks",new HashSet<>()));Collections.sort(ids);
        if(ids.isEmpty()){LinearLayout empty=card(sageSoft());empty.addView(text("Сохранённых смыслов пока нет",20,ink(),true));empty.addView(text("В материалах курса нажмите «Сохранить», чтобы быстро возвращаться к важным разборам.",14,muted(),false));return;}
        for(String id:ids){SavedMaterialInfo info=savedMaterialInfo(id);LinearLayout c=card(panel());c.addView(kicker(info.section,C_SAGE));c.addView(text(info.title,18,ink(),true));c.addView(text(shortText(info.snippet,180),13.5f,muted(),false));LinearLayout row=new LinearLayout(this);Button open=action("Открыть",C_SAGE);open.setOnClickListener(v->openSavedMaterial(id));row.addView(open,new LinearLayout.LayoutParams(0,dp(50),1));Button remove=outline("Удалить");remove.setTextColor(muted());remove.setOnClickListener(v->{toggleMaterialSaved(id);renderSavedMaterials(false);});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(50),1);lp.setMargins(dp(7),0,0,0);row.addView(remove,lp);c.addView(row);}
    }

    private SavedMaterialInfo savedMaterialInfo(String id){
        try{
            if("intro".equals(id)){JSONObject o=arr("mind_intro.json").optJSONObject(0);return new SavedMaterialInfo(id,"Важное предисловие","ОСОЗНАННОЕ ЧТЕНИЕ",o==null?"":o.optString("text"));}
            if(id.startsWith("lesson:")){int i=Integer.parseInt(id.substring(7));JSONObject o=arr("mind_data.json").optJSONObject(i);return new SavedMaterialInfo(id,o.optString("t"),"РАЗБОР АЛЬ-ФАТИХИ",o.optString("meaning"));}
            if(id.startsWith("qayyim:")){int i=Integer.parseInt(id.substring(7));JSONObject o=arr("mind_qayyim_deep.json").optJSONObject(i);return new SavedMaterialInfo(id,"Разбор Ибн аль-Каййима · часть "+(i+1),"ГЛУБОКИЙ СМЫСЛ",o.optString("words"));}
            if(id.startsWith("deep:")){int i=Integer.parseInt(id.substring(5));JSONArray d=arr("mind_deep_data.json").optJSONArray(i);return new SavedMaterialInfo(id,"Дополнительный разбор · часть "+(i+1),"РАЗБОР АЛЬ-ФАТИХИ",d==null?"":deepShareText("",d));}
            if(id.startsWith("connection:")){int i=Integer.parseInt(id.substring(11));JSONObject o=arr("mind_connections.json").optJSONObject(i);return new SavedMaterialInfo(id,o.optString("from")+" → "+o.optString("to"),"КАК СВЯЗАНЫ АЯТЫ",o.optString("summary"));}
            if(id.startsWith("heart:")){int i=Integer.parseInt(id.substring(6));JSONObject o=arr("mind_heart.json").optJSONObject(i);return new SavedMaterialInfo(id,o.optString("title"),"СОСТОЯНИЕ СЕРДЦА",o.optString("heart"));}
            if(id.startsWith("mind_mistakes:")||id.startsWith("mind_life:")){String mode=id.startsWith("mind_mistakes:")?"mind_mistakes":"mind_life";String raw=id.substring(mode.length()+1);JSONObject o=findById(quizArray(mode),raw);return new SavedMaterialInfo(id,o==null?id:o.optString("title"),mode.equals("mind_mistakes")?"ОШИБКИ ЧТЕНИЯ":"ЖИЗНЕННЫЕ СИТУАЦИИ",o==null?"":o.optString("takeaway"));}
        }catch(Exception ignored){}
        return new SavedMaterialInfo(id,"Сохранённый материал","КУРС АЛЬ-ФАТИХИ","Материал сохранён в предыдущей версии приложения.");
    }

    private JSONObject findById(JSONArray data,String id){for(int i=0;i<data.length();i++){JSONObject o=data.optJSONObject(i);if(o!=null&&id.equals(o.optString("id")))return o;}return null;}

    private void openSavedMaterial(String id){
        try{
            if("intro".equals(id)){renderIntro(true);return;}
            if(id.startsWith("lesson:")){renderMindLesson(Integer.parseInt(id.substring(7)),true);return;}
            if(id.startsWith("qayyim:")){renderMindLesson(Integer.parseInt(id.substring(7)),true);return;}
            if(id.startsWith("deep:")){renderMindLesson(Integer.parseInt(id.substring(5)),true);return;}
            if(id.startsWith("connection:")){renderMindConnections(true);return;}
            if(id.startsWith("heart:")){renderMindLesson(Integer.parseInt(id.substring(6)),true);return;}
            if(id.startsWith("mind_mistakes:")||id.startsWith("mind_life:")){String mode=id.startsWith("mind_mistakes:")?"mind_mistakes":"mind_life";String raw=id.substring(mode.length()+1);JSONArray data=quizArray(mode);for(int i=0;i<data.length();i++){JSONObject o=data.optJSONObject(i);if(o!=null&&raw.equals(o.optString("id"))){if("mind_mistakes".equals(mode))renderMindMistakes(i,true);else renderMindLife(i,true);return;}}}
        }catch(Exception ignored){}
        toast("Материал этой версии не найден");
    }

    private static final String[] QUIZ_MODES={"classic","alfatiha_medium","multi","match","hadith","free","expert","prayer_medium","prayer_hard","mind_quick","mind_exam"};

    // The navigator shows the real modes, including scenario modes, without
    // renaming their saved state IDs or changing the canonical analytics total.
    private static final String[] NAVIGATOR_QUIZ_MODES={
            "classic","alfatiha_medium","multi","match","hadith","free","expert",
            "prayer_medium","prayer_hard","mind_quick","mind_exam",
            "mind_mistakes","mind_life"
    };

    private int nextUnanswered(String mode){
        JSONArray data=quizArray(mode);
        Set<String> answered=prefs.getStringSet("answered_ids",new HashSet<>());
        int start=Math.max(0,Math.min(prefs.getInt("idx_"+mode,0),data.length()-1));
        for(int step=0;step<data.length();step++){
            int i=(start+step)%data.length();
            if(!answered.contains(qid(mode,data.optJSONObject(i))))return i;
        }
        return -1;
    }

    private void continueQuiz(String mode){
        int next=nextUnanswered(mode);
        if(next>=0)renderNativeQuiz(mode,next,true);
        else showQuestionPicker(mode,0,quizArray(mode).length());
    }

    private void openMindAssessment(String mode){
        int next=nextUnanswered(mode);
        if(next>=0)renderNativeQuiz(mode,next,true);else renderMindAssessmentResult(mode,true);
    }

    private String mindAssessmentCategory(String mode,JSONObject q){
        String direct=q.optString("cat","");
        if("meaning".equals(direct)||"connections".equals(direct)||"heart".equals(direct)||"practice".equals(direct)||"errors".equals(direct))return direct;
        int id=q.optInt("id",0);
        if(id==5||id==8||id==22)return "connections";
        if(id==2||id==3||id==11||id==17||id==24||id==25||id==26||id==27)return "heart";
        if(id==7||id==12||id==13||id==14||id==28||id==29)return "practice";
        if(id==9||id==10||id==15||id==19||id==20||id==21||id==23||id==30)return "errors";
        return "meaning";
    }

    private String mindCategoryTitle(String category){
        if("connections".equals(category))return "Связи аятов";
        if("heart".equals(category))return "Состояние сердца";
        if("practice".equals(category))return "Практическое применение";
        if("errors".equals(category))return "Распознавание ошибок";
        return "Понимание смыслов";
    }

    private int mindAssessmentLesson(JSONObject q){
        if(q.has("lesson"))return Math.max(0,Math.min(7,q.optInt("lesson",0)));
        switch(q.optInt("id",0)){
            case 1:case 10:case 11:case 26:return 0;
            case 2:case 16:return 1;
            case 3:case 17:return 2;
            case 4:case 12:case 18:case 27:return 3;
            case 5:case 13:case 19:case 28:return 4;
            case 6:case 7:case 14:case 20:case 21:case 29:return 5;
            case 8:case 22:case 24:return 6;
            case 9:case 15:case 23:case 25:case 30:return 7;
            default:return 0;
        }
    }

    private int weakMindLesson(String mode,String category){
        int[] score=new int[8];Set<String> wrong=prefs.getStringSet("wrong_ids",new HashSet<>());JSONArray data=quizArray(mode);
        for(int i=0;i<data.length();i++){JSONObject q=data.optJSONObject(i);if(q==null||!category.equals(mindAssessmentCategory(mode,q))||!wrong.contains(qid(mode,q)))continue;score[mindAssessmentLesson(q)]++;}
        int best=0;for(int i=1;i<score.length;i++)if(score[i]>score[best])best=i;return best;
    }

    private void openWeakMindCategory(String mode,String category){
        int lesson=weakMindLesson(mode,category);
        if("connections".equals(category))renderMindConnections(true);
        else if("heart".equals(category))renderMindLesson(lesson,true);
        else if("practice".equals(category))renderMindReadingTraining(1,lesson,true);
        else if("errors".equals(category))renderMindMistakes(Math.max(0,Math.min(7,lesson)),true);
        else renderMindLesson(lesson,true);
    }

    private void renderMindAssessmentResult(String mode,boolean push){
        JSONArray data=quizArray(mode);clear("mindResult",mode,push);currentSection="mind";appTop();
        boolean exam="mind_exam".equals(mode);header(exam?"Результат итогового экзамена":"Результат проверки понимания",exam?"Диагностика показывает не только общий процент, но и темы, которые стоит повторить.":"Посмотрите, какие виды понимания уже устойчивы, а какие требуют повторения.");
        if(data.length()==0){LinearLayout empty=card(sandSoft());empty.addView(text("Данные проверки недоступны",19,ink(),true));return;}
        Set<String> answered=prefs.getStringSet("answered_ids",new HashSet<>()),wrong=prefs.getStringSet("wrong_ids",new HashSet<>());int done=0,correct=0;
        LinkedHashMap<String,int[]> stats=new LinkedHashMap<>();for(String key:new String[]{"meaning","connections","heart","practice","errors"})stats.put(key,new int[3]);
        for(int i=0;i<data.length();i++){JSONObject q=data.optJSONObject(i);if(q==null)continue;String cat=mindAssessmentCategory(mode,q);int[] n=stats.get(cat);if(n==null){n=new int[3];stats.put(cat,n);}n[0]++;String id=qid(mode,q);if(answered.contains(id)){done++;n[1]++;if(!wrong.contains(id)){correct++;n[2]++;}}}
        final int percent=data.length()==0?0:correct*100/data.length();int attemptTotal=mode.equals(prefs.getString("quiz_result_mode",""))?prefs.getInt("quiz_result_total",0):0,attemptCorrect=prefs.getInt("quiz_result_correct",0),shownTotal=attemptTotal>0?attemptTotal:data.length(),shownCorrect=attemptTotal>0?attemptCorrect:correct,shownPercent=shownTotal==0?0:shownCorrect*100/shownTotal;LinearLayout hero=card(sageSoft());TextView value=text(shownPercent+"%",46,C_SAGE,true);value.setGravity(Gravity.CENTER);hero.addView(value);TextView count=text(shownCorrect+" верно из "+shownTotal,20,ink(),true);count.setGravity(Gravity.CENTER);hero.addView(count);if(attemptTotal>0&&prefs.getBoolean("quiz_result_repeat",false)){TextView first=text("Первая завершённая попытка: "+prefs.getInt("quiz_result_first",0)+"%",13.5f,muted(),false);first.setGravity(Gravity.CENTER);hero.addView(first);}TextView note=text(done<data.length()?"Завершено "+done+" из "+data.length()+" заданий":percent>=85?"Очень хороший результат":percent>=65?"Хорошая основа — закрепите слабые темы":"Сначала повторите слабые темы, затем вернитесь к проверке",14.5f,muted(),false);note.setGravity(Gravity.CENTER);hero.addView(note);
        LinearLayout diagnostic=card(panel());diagnostic.addView(text("Диагностика по категориям",20,ink(),true));String weak="meaning";int weakPct=101;
        for(Map.Entry<String,int[]> e:stats.entrySet()){int[] n=e.getValue();if(n[0]==0)continue;int pct=n[2]*100/n[0];if(pct<weakPct){weakPct=pct;weak=e.getKey();}diagnostic.addView(text(mindCategoryTitle(e.getKey()),15,ink(),true));diagnostic.addView(text(n[2]+" верно из "+n[0]+" · "+pct+"%",12.8f,muted(),false));diagnostic.addView(progressBar(pct,"errors".equals(e.getKey())?Color.rgb(145,104,42):C_BLUE),new LinearLayout.LayoutParams(-1,dp(7)));}
        prefs.edit().putString("mind_weak_category",weak).apply();LinearLayout weakCard=card(sandSoft());weakCard.addView(kicker("СЛАБАЯ ТЕМА",Color.rgb(145,104,42)));weakCard.addView(text(mindCategoryTitle(weak)+" · "+weakPct+"%",18,ink(),true));weakCard.addView(text("Кнопка откроет именно учебный материал, связанный с категорией и частью, где сохранено больше всего ошибок.",13.5f,muted(),false));final String weakFinal=weak;Button repeat=action("Повторить слабые темы",C_SAGE);repeat.setOnClickListener(v->openWeakMindCategory(mode,weakFinal));weakCard.addView(repeat);
        addGlobalResultCard(Math.max(0,shownTotal-shownCorrect));
        if(done<data.length()){Button cont=action("Продолжить непройденные",C_BLUE);cont.setOnClickListener(v->openMindAssessment(mode));page.addView(cont);}
        Button overview=outline("Все вопросы и ошибки");overview.setOnClickListener(v->showQuestionPicker(mode,0,data.length()));page.addView(overview,new LinearLayout.LayoutParams(-1,dp(52)));
        Button home=outline("Вернуться к содержанию курса");home.setOnClickListener(v->renderMindHub(true));page.addView(home,new LinearLayout.LayoutParams(-1,dp(52)));
    }

    private void renderKnowledgeSnapshot(boolean push){
        clearActiveFlow();clear("knowledgeSnapshot","",push);currentSection="profile";appTop();
        header("Краткий профиль знаний","Общий результат объединяет точность, охват базы, исправление ошибок и экзамены.");
        KnowledgeAnalytics.Summary s=analytics().summary();
        LinearLayout hero=card(sageSoft());hero.addView(kicker("ОСВОЕНИЕ МАТЕРИАЛА",C_SAGE));hero.addView(text(s.level,28,ink(),true));hero.addView(text("Рейтинг "+s.rating+" из 100 · точность "+s.accuracy+"%",16,muted(),false));hero.addView(progressBar(s.rating,C_SAGE),new LinearLayout.LayoutParams(-1,dp(9)));
        LinearLayout facts=card(panel());facts.addView(text("Проверено разных заданий: "+s.answered+" из "+s.total,15,ink(),true));facts.addView(text("Текущих ошибок: "+s.wrong+" · исправлено: "+s.corrected,14,muted(),false));facts.addView(text("Интервальное повторение: "+s.due+" сейчас",14,muted(),false));
        LinearLayout weak=card(sandSoft());weak.addView(kicker("СЛАБАЯ ОБЛАСТЬ",Color.rgb(145,104,42)));if(s.weakArea==null)weak.addView(text("Данных пока недостаточно",18,ink(),true));else{weak.addView(text(s.weakArea.title+" · "+s.weakArea.accuracy()+"%",18,ink(),true));weak.addView(text(s.weakArea.answered+" проверено · ошибок "+s.weakArea.wrong,13.5f,muted(),false));}
        LinearLayout next=card(blueSoft());next.addView(kicker("СЛЕДУЮЩИЙ УРОВЕНЬ",C_BLUE));next.addView(text(s.nextLevel,18,ink(),true));next.addView(text(s.nextLevelHint,13.8f,muted(),false));
        Button full=action("Открыть полный профиль",C_SAGE);full.setOnClickListener(v->renderProfile(true));page.addView(full);
    }


    /** Filter against canonical KnowledgeAnalytics keys. Some quizzes reuse a
     * question in two modes; that is intentional and must not inflate progress. */
    private boolean matchesNavigatorFilter(
            KnowledgeAnalytics model,KnowledgeAnalytics.QuestionRef q,int filter){
        if(q==null)return false;
        switch(filter){
            case 1:return model.isAnswered(q);
            case 2:return !model.isAnswered(q);
            case 3:return model.isWrong(q);
            case 4:return model.isCorrected(q);
            case 5:return model.isBookmarked(q);
            default:return true;
        }
    }

    private int[] taskNavigatorCounts(KnowledgeAnalytics model,
                                     Collection<KnowledgeAnalytics.QuestionRef> questions){
        int[] counts=new int[6];counts[0]=questions.size();
        for(KnowledgeAnalytics.QuestionRef q:questions){
            if(model.isAnswered(q))counts[1]++;else counts[2]++;
            if(model.isWrong(q))counts[3]++;
            if(model.isCorrected(q))counts[4]++;
            if(model.isBookmarked(q))counts[5]++;
        }
        return counts;
    }

    private void addNavigatorFilters(int filter,int[] counts,java.util.function.IntConsumer navigate){
        String[] names={"Все","Пройдено","Не пройдено","Ошибки","Исправлено","Закладки"};
        for(int row=0;row<2;row++){
            LinearLayout tabs=new LinearLayout(this);
            tabs.setOrientation(LinearLayout.HORIZONTAL);
            for(int j=0;j<3;j++){
                int ix=row*3+j;
                Button button=outline(names[ix]+" · "+counts[ix]);
                button.setTextSize(sz(11.2f));
                styleOverviewTab(button,filter==ix,
                        ix==3?C_BAD:ix==4?Color.rgb(145,104,42):C_SAGE);
                final int target=ix;
                button.setOnClickListener(v->navigate.accept(target));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);
                if(j>0)lp.setMargins(dp(5),0,0,0);
                tabs.addView(button,lp);
            }
            LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(-1,-2);
            tlp.setMargins(0,row==0?0:dp(5),0,0);
            page.addView(tabs,tlp);
        }
    }

    /**
     * This replaces the former 555-number tile wall with a short list of
     * explicit quiz modes. A single tap opens a specific mode's named questions.
     */
    private void renderTaskNavigator(int filter,boolean push){
        if(filter<0||filter>5)filter=0;
        clearActiveFlow();
        KnowledgeAnalytics model=analytics();
        int[] counts=taskNavigatorCounts(model,knowledgeCatalog().all());
        clear("taskNavigator",String.valueOf(filter),push);
        currentSection="profile";appTop();
        header("Навигатор викторин",
                "Сначала выберите режим, затем вопрос по его краткой теме. "
                +"Общие задания разных режимов учитываются в прогрессе один раз.");
        final int selectedFilter=filter;
        addNavigatorFilters(filter,counts,f->renderTaskNavigator(f,false));

        LinearLayout summary=card(panel());
        summary.addView(text("В этом фильтре · "+counts[filter]+" из "+counts[0]
                +" уникальных заданий",15,ink(),true));
        summary.addView(text("✓ пройдено  ·  × ошибка  ·  ↻ исправлено  ·  ☆ закладка",
                12.1f,muted(),false));

        page.addView(kicker("РЕЖИМЫ ВИКТОРИН",C_SAGE));
        int shownModes=0;
        for(int i=0;i<NAVIGATOR_QUIZ_MODES.length;i++){
            String mode=NAVIGATOR_QUIZ_MODES[i];
            JSONArray data=quizArray(mode);
            if(data.length()==0)continue;
            if(i==0)page.addView(text("Аль-Фатиха",17,ink(),true));
            else if(i==7)page.addView(text("Тайны молитвы",17,ink(),true));
            else if(i==9)page.addView(text("Осознанное чтение",17,ink(),true));

            int available=0,answered=0;
            for(int j=0;j<data.length();j++){
                JSONObject question=data.optJSONObject(j);
                if(question==null)continue;
                KnowledgeAnalytics.QuestionRef ref=knowledgeCatalog().byState(qid(mode,question));
                if(ref!=null&&model.isAnswered(ref))answered++;
                if(matchesNavigatorFilter(model,ref,filter))available++;
            }
            final int matched=available;
            LinearLayout tile=newSurface(panel(),16,10,0);
            tile.setBackground(surfaceBg(panel(),
                    dark?panel():blend(panel(),Color.WHITE,.045f),16,line()));
            tile.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout top=new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout labels=new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            TextView name=text(modeTitle(mode),15.3f,ink(),true);
            name.setPadding(0,0,0,0);name.setMaxLines(2);
            labels.addView(name);
            TextView subtitle=text(matched+" в фильтре · "+data.length()
                    +" всего · пройдено "+answered,11.6f,muted(),false);
            labels.addView(subtitle);
            top.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            TextView arrow=text("›",22,matched>0?ink():muted(),false);
            arrow.setGravity(Gravity.CENTER);
            top.addView(arrow,new LinearLayout.LayoutParams(dp(32),dp(42)));
            tile.addView(top);
            tile.setMinimumHeight(dp(66));
            tile.setContentDescription(modeTitle(mode)+". "+matched+" заданий в фильтре. Открыть вопросы");
            tile.setOnClickListener(v->renderTaskModeQuestions(mode,selectedFilter,true));
            installPressMotion(tile,.985f);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,dp(6),0,0);
            page.addView(tile,lp);
            shownModes++;
        }
        if(shownModes==0)page.addView(text("Нет доступных режимов викторины.",14,muted(),false));
    }

    /**
     * The selected mode has numbered mini-cards with real question topics.
     * Only 24 cards are inflated at once to avoid long ScrollView layout work.
     */
    private void renderTaskModeQuestions(String mode,int filter,boolean push){
        if(!Arrays.asList(NAVIGATOR_QUIZ_MODES).contains(mode)){
            renderTaskNavigator(filter,false);
            return;
        }
        if(filter<0||filter>5)filter=0;
        clearActiveFlow();
        clear("taskModeQuestions",mode+":"+filter,push);
        currentSection="profile";appTop();
        KnowledgeAnalytics model=analytics();
        JSONArray data=quizArray(mode);
        final int selectedFilter=filter;
        header(modeTitle(mode),"Выберите вопрос по теме. Ответы, ошибки и закладки сохраняются.");
        Button back=outline("‹  Все режимы");
        back.setOnClickListener(v->renderTaskNavigator(selectedFilter,true));
        page.addView(back,new LinearLayout.LayoutParams(-1,dp(43)));

        int[] counts=new int[6];
        ArrayList<KnowledgeAnalytics.QuestionRef> references=new ArrayList<>();
        for(int i=0;i<data.length();i++){
            JSONObject item=data.optJSONObject(i);
            if(item==null)continue;
            KnowledgeAnalytics.QuestionRef ref=knowledgeCatalog().byState(qid(mode,item));
            if(ref!=null){
                KnowledgeAnalytics.QuestionRef entry=new KnowledgeAnalytics.QuestionRef(
                        ref.canonicalId,qid(mode,item),mode,i,
                        analyticsQuestionTitle(mode,item),ref.area,ref.errorType);
                // Preserve canonical state aliases (e.g. the same question in
                // «Проверка понимания» and «Итоговый экзамен»).
                // Navigation still targets the exact mode chosen by the user.
                entry.stateIds.clear();
                entry.stateIds.addAll(ref.stateIds);
                references.add(entry);
            }
        }
        counts=taskNavigatorCounts(model,references);
        addNavigatorFilters(filter,counts,f->renderTaskModeQuestions(mode,f,false));

        ArrayList<KnowledgeAnalytics.QuestionRef> visible=new ArrayList<>();
        for(KnowledgeAnalytics.QuestionRef q:references)
            if(matchesNavigatorFilter(model,q,filter))visible.add(q);
        LinearLayout summary=card(panel());
        summary.addView(text("Показано "+visible.size()+" из "+references.size()
                +" вопросов режима",15,ink(),true));
        summary.addView(text("Номер и краткая тема вопроса · статусы: "
                +"✓ / × / ↻ / ☆",12,muted(),false));

        if(visible.isEmpty()){
            LinearLayout empty=card(sageSoft());
            empty.addView(text("В этом режиме нет вопросов с выбранным статусом.",
                    14.5f,ink(),false));
            return;
        }
        LinearLayout holder=new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        page.addView(holder,new LinearLayout.LayoutParams(-1,-2));

        Button more=outline("Показать ещё");
        LinearLayout.LayoutParams moreLp=new LinearLayout.LayoutParams(-1,dp(45));
        moreLp.setMargins(0,dp(10),0,dp(8));
        page.addView(more,moreLp);
        final String pageKey=mode+":"+filter;
        final int restoreCount=Math.max(24,taskNavigatorVisibleCounts.getOrDefault(pageKey,24));
        final int[] next={0};
        Runnable append=()->{
            next[0]=appendTaskQuestionCards(holder,visible,mode,next[0],24,model);
            taskNavigatorVisibleCounts.put(pageKey,next[0]);
            int remaining=visible.size()-next[0];
            more.setText("Показать ещё · "+remaining);
            more.setVisibility(remaining>0?View.VISIBLE:View.GONE);
        };
        more.setOnClickListener(v->append.run());
        // This is reconstructed before restore(Screen) posts the saved scrollY.
        do { append.run(); } while(next[0]<Math.min(visible.size(),restoreCount));
    }

    private String navigatorQuestionLabel(KnowledgeAnalytics.QuestionRef q){
        // Use the actual question context. Generic prompts such as
        // «Какой смысл этот хадис раскрывает?» convey no topic on their own.
        JSONObject source=quizArray(q.mode).optJSONObject(q.index);
        if(source!=null){
            if("hadith".equals(q.mode)){
                String hadith=source.optString("hadith").replace('\n',' ').trim();
                if(!hadith.isEmpty())return shortText("Хадис: "+hadith,86);
            }
            if("match".equals(q.mode)){
                JSONArray left=source.optJSONArray("left");
                if(left!=null&&left.length()>0){
                    String first=left.optString(0);
                    String second=left.length()>1?left.optString(1):"";
                    return shortText(first+(second.isEmpty()?"":" · "+second),86);
                }
            }
            if("mind_mistakes".equals(q.mode)||"mind_life".equals(q.mode)){
                String title=source.optString("title").trim();
                if(!title.isEmpty())return shortText(title,86);
            }
        }
        String question=q.title==null?"":q.title.replace('\n',' ').trim()
                .replaceAll("\\s+"," ");
        if(question.isEmpty())return "Вопрос по теме "+KnowledgeAnalytics.areaTitle(q.area);
        return shortText(question,86);
    }

    private String taskQuestionStatus(KnowledgeAnalytics.QuestionRef q,KnowledgeAnalytics model){
        String status=model.isWrong(q)?"× Ошибка":
                model.isCorrected(q)?"↻ Исправлено":
                model.isAnswered(q)?"✓ Пройдено":"○ Не пройдено";
        return model.isBookmarked(q)?status+"  ☆":status;
    }

    private void openNavigatorQuestion(String mode,int index){
        if("mind_mistakes".equals(mode))renderMindMistakes(index,true);
        else if("mind_life".equals(mode))renderMindLife(index,true);
        else renderNativeQuiz(mode,index,true);
    }

    private int appendTaskQuestionCards(
            LinearLayout holder,List<KnowledgeAnalytics.QuestionRef> list,
            String mode,int start,int batch,KnowledgeAnalytics model){
        int end=Math.min(list.size(),start+batch);
        for(int i=start;i<end;i+=2){
            LinearLayout row=new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for(int col=0;col<2;col++){
                int at=i+col;
                if(at>=end){
                    row.addView(new Space(this),new LinearLayout.LayoutParams(0,dp(112),1));
                    continue;
                }
                KnowledgeAnalytics.QuestionRef q=list.get(at);
                boolean wrong=model.isWrong(q),answered=model.isAnswered(q);
                boolean fixed=model.isCorrected(q),saved=model.isBookmarked(q);
                int fill=wrong?(dark?Color.rgb(62,43,42):C_BAD_BG)
                        :fixed?sandSoft():answered?sageSoft():saved?lavSoft():panel();
                int stroke=wrong?C_BAD:fixed?Color.rgb(145,104,42)
                        :answered?C_SAGE:saved?Color.rgb(112,96,134):line();
                int tone=wrong?C_BAD:answered?C_SAGE:muted();
                LinearLayout card=newSurface(fill,15,10,0);
                card.setMinimumHeight(dp(112));
                card.setBackground(surfaceBg(fill,dark?fill:blend(fill,Color.WHITE,.10f),15,stroke));
                LinearLayout top=new LinearLayout(this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                TextView no=text(String.format(Locale.ROOT,"%02d",q.index+1),
                        12.3f,tone,true);
                top.addView(no,new LinearLayout.LayoutParams(0,-2,1));
                TextView state=text(wrong?"×":fixed?"↻":answered?"✓":"○",
                        15,tone,true);
                state.setGravity(Gravity.RIGHT);
                top.addView(state);
                card.addView(top);
                TextView title=text(navigatorQuestionLabel(q),12.5f,ink(),false);
                title.setMaxLines(3);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                title.setLineSpacing(dp(1),1.04f);
                title.setPadding(0,dp(3),0,0);
                card.addView(title);
                if(saved){
                    TextView star=text("☆ Закладка",10.8f,muted(),false);
                    star.setPadding(0,dp(2),0,0);
                    card.addView(star);
                }
                card.setContentDescription("Задание "+(q.index+1)+": "+q.title+". "+
                        taskQuestionStatus(q,model)+". Открыть вопрос");
                card.setOnClickListener(v->openNavigatorQuestion(mode,q.index));
                installPressMotion(card,.98f);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
                if(col>0)lp.setMargins(dp(7),0,0,0);
                row.addView(card,lp);
            }
            LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,-2);
            rlp.setMargins(0,dp(7),0,0);
            holder.addView(row,rlp);
        }
        return end;
    }

    private TextView taskCell(KnowledgeAnalytics.QuestionRef q,KnowledgeAnalytics model){
        boolean answered=model.isAnswered(q),wrong=model.isWrong(q),fixed=model.isCorrected(q),saved=model.isBookmarked(q);String state=wrong?"×":fixed?"↻":answered?"✓":"○";if(saved)state+=" ☆";
        TextView cell=text((q.index+1)+"\n"+state,12.2f,wrong?C_BAD:fixed?Color.rgb(145,104,42):answered?C_SAGE:muted(),true);cell.setGravity(Gravity.CENTER);cell.setLineSpacing(0,1f);int fill=wrong?(dark?Color.rgb(62,43,42):C_BAD_BG):fixed?sandSoft():answered?sageSoft():saved?lavSoft():panel();int stroke=wrong?C_BAD:fixed?Color.rgb(145,104,42):answered?C_SAGE:saved?Color.rgb(112,96,134):line();cell.setBackground(surfaceBg(fill,dark?fill:blend(fill,Color.WHITE,.12f),13,stroke));return cell;
    }

    private String shortText(String value,int max){if(value==null)return"";String clean=value.replace('\n',' ').trim();return clean.length()<=max?clean:clean.substring(0,Math.max(0,max-1)).trim()+"…";}

    private void repeatMistakes(){
        List<KnowledgeAnalytics.QuestionRef> wrong=analytics().errorQuestions();if(wrong.isEmpty()){toast("Ошибок для повторения нет");return;}beginFlow("review_errors",wrong);
    }

    private void renderExamCenter(boolean push){
        clearActiveFlow();clear("examCenter","",push);currentSection="exam";appTop();header("Центр экзаменов","Отдельные проверки для итоговой оценки, слабых областей и материала после исправления ошибок.");
        KnowledgeAnalytics model=analytics();List<KnowledgeAnalytics.QuestionRef> weak=model.weakExamQuestions(20),fixed=model.correctedExamQuestions(20);int last=model.lastExamPercent();
        examFeature("ПОЛНАЯ ПРОВЕРКА","Итоговый экзамен",modeCount("mind_exam")+" заданий","Осознанное чтение: смыслы, связи аятов, состояние сердца, применение и распознавание ошибок.",C_SAGE,sageSoft(),seenMindCount()>=8,this::openMindExam);
        examFeature("АДАПТИВНЫЙ СОСТАВ","Экзамен по слабым темам",weak.isEmpty()?"Недостаточно данных":weak.size()+" заданий","Формируется только из областей, где уже достаточно ответов и результат требует укрепления.",C_BLUE,blueSoft(),!weak.isEmpty(),()->beginFlow("exam_weak",weak));
        examFeature("ПОСЛЕ РАБОТЫ НАД ОШИБКАМИ","Повторный экзамен",fixed.isEmpty()?"Нет исправленных":fixed.size()+" заданий","Проверяет вопросы, которые раньше были ошибочными, но затем исправлены.",Color.rgb(145,104,42),sandSoft(),!fixed.isEmpty(),()->beginFlow("exam_repeat",fixed));
        LinearLayout history=card(lavSoft());history.addView(kicker("ИСТОРИЯ ЭКЗАМЕНОВ",Color.rgb(112,96,134)));history.addView(text(last<0?"Экзамен ещё не проходился":"Последний результат · "+last+"%",19,ink(),true));List<KnowledgeAnalytics.ExamRecord> records=model.examHistory();if(records.isEmpty())history.addView(text("Новые попытки будут сохраняться отдельно и не станут затирать предыдущие.",13.5f,muted(),false));else for(int i=0;i<Math.min(3,records.size());i++){KnowledgeAnalytics.ExamRecord r=records.get(i);history.addView(text(examTypeTitle(r.type)+" · "+r.percent+"% · "+formatDate(r.time),13.5f,ink(),false));}Button all=outline("Открыть историю");all.setOnClickListener(v->renderExamHistory(true));history.addView(all,new LinearLayout.LayoutParams(-1,dp(48)));
    }

    private void examFeature(String tag,String title,String count,String sub,int accent,int tone,boolean enabled,Runnable start){
        LinearLayout c=card(tone);c.addView(kicker(tag,accent));LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);top.setGravity(Gravity.CENTER_VERTICAL);top.addView(text(title,19,ink(),true),new LinearLayout.LayoutParams(0,-2,1));top.addView(text(count,13,enabled?accent:muted(),true));c.addView(top);c.addView(text(sub,13.5f,muted(),false));Button b=action(enabled?"Начать":"Пока недоступно",accent);b.setEnabled(enabled);b.setAlpha(enabled?1f:.48f);if(enabled)b.setOnClickListener(v->start.run());c.addView(b);if(enabled)c.setOnClickListener(v->start.run());
    }

    private void renderExamHistory(boolean push){
        clear("examHistory","",push);currentSection="exam";appTop();header("История экзаменов","Каждая завершённая попытка хранится отдельно.");List<KnowledgeAnalytics.ExamRecord> history=analytics().examHistory();
        if(history.isEmpty()){LinearLayout empty=card(sageSoft());empty.addView(text("Экзамен ещё не проходился",19,ink(),true));return;}
        for(KnowledgeAnalytics.ExamRecord r:history){LinearLayout c=card(panel());LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);top.addView(text(examTypeTitle(r.type),16,ink(),true),new LinearLayout.LayoutParams(0,-2,1));top.addView(text(r.percent+"%",19,r.percent>=70?C_SAGE:C_BAD,true));c.addView(top);c.addView(text(formatDate(r.time)+" · "+r.correct+" верно из "+r.total,13,muted(),false));if(!r.weakAreas.isEmpty()){ArrayList<String> titles=new ArrayList<>();for(String key:r.weakAreas)titles.add(KnowledgeAnalytics.areaTitle(key));c.addView(text("Слабые области: "+join(titles,", "),12.8f,muted(),false));}}
    }

    private void renderFlowResult(boolean push){
        String kind=prefs.getString("flow_result_kind","review_due");int correct=prefs.getInt("flow_result_correct",0),total=Math.max(0,prefs.getInt("flow_result_total",0)),previous=prefs.getInt("flow_result_previous",-1);int pct=total==0?0:correct*100/total;
        clear("flowResult",kind,push);currentSection=kind.startsWith("exam_")?"exam":"review";appTop();header(flowTitle(kind),"Результат текущей попытки и его место в общей системе знаний.");
        LinearLayout hero=card(sageSoft());TextView score=text(pct+"%",44,C_SAGE,true);score.setGravity(Gravity.CENTER);hero.addView(score);TextView count=text(correct+" верно из "+total,20,ink(),true);count.setGravity(Gravity.CENTER);hero.addView(count);if(previous>=0){TextView old=text("Предыдущая попытка: "+previous+"%",13.5f,muted(),false);old.setGravity(Gravity.CENTER);hero.addView(old);}
        String areas=prefs.getString("flow_result_areas","");if(!areas.isEmpty()){LinearLayout diagnostic=card(panel());diagnostic.addView(text("Диагностика попытки",19,ink(),true));for(String part:areas.split(";")){String[] p=part.split(":");if(p.length<3)continue;int good=parseInt(p[1]),all=parseInt(p[2]),value=all==0?0:good*100/all;diagnostic.addView(text(KnowledgeAnalytics.areaTitle(p[0])+" — "+value+"%",14.5f,ink(),true));diagnostic.addView(text(good+" верно из "+all,12.5f,muted(),false));diagnostic.addView(progressBar(value,C_BLUE),new LinearLayout.LayoutParams(-1,dp(6)));}}
        addGlobalResultCard(total-correct);
        if(total-correct>0){Button repeat=action("Повторить ошибки",C_SAGE);repeat.setOnClickListener(v->repeatMistakes());page.addView(repeat);}
        Button profile=outline("Открыть профиль");profile.setOnClickListener(v->renderProfile(true));page.addView(profile,new LinearLayout.LayoutParams(-1,dp(50)));Button learn=outline("Продолжить обучение");learn.setOnClickListener(v->renderHome(true));page.addView(learn,new LinearLayout.LayoutParams(-1,dp(50)));
    }

    private int parseInt(String value){try{return Integer.parseInt(value);}catch(Exception e){return 0;}}

    private void renderQuizResult(String mode,boolean push){
        int correct=prefs.getInt("quiz_result_correct",0),total=prefs.getInt("quiz_result_total",0),first=prefs.getInt("quiz_result_first",0);
        boolean repeated=prefs.getBoolean("quiz_result_repeat",false),prayerMode=isPrayerQuizMode(mode);
        int pct=total==0?0:correct*100/total;
        clear("quizResult",mode,push);currentSection="quiz";appTop();
        header("Результат · "+modeTitle(mode),"Текущая попытка учитывается в общем профиле и очереди повторения.");
        LinearLayout hero=card(prayerMode?lavSoft():blueSoft());
        TextView score=text(pct+"%",44,prayerMode?Color.rgb(112,96,134):C_BLUE,true);score.setGravity(Gravity.CENTER);hero.addView(score);
        TextView count=text(correct+" верно из "+total,20,ink(),true);count.setGravity(Gravity.CENTER);hero.addView(count);
        if(repeated){TextView old=text("Первая завершённая попытка: "+first+"%",13.5f,muted(),false);old.setGravity(Gravity.CENTER);hero.addView(old);}
        addGlobalResultCard(total-correct);
        if(total-correct>0){Button repeat=action("Повторить ошибки",C_SAGE);repeat.setOnClickListener(v->repeatMistakes());page.addView(repeat);}
        Button profile=outline("Открыть профиль");profile.setOnClickListener(v->renderProfile(true));page.addView(profile,new LinearLayout.LayoutParams(-1,dp(50)));
        Button learn=outline(prayerMode?"Вернуться к викторине по молитве":"Продолжить обучение");
        learn.setOnClickListener(v->{if(prayerMode)renderPrayerQuizHub(true);else renderQuizCenter(true);});
        page.addView(learn,new LinearLayout.LayoutParams(-1,dp(50)));
    }

    private void addGlobalResultCard(int newErrors){
        KnowledgeAnalytics.Summary s=analytics().summary();LinearLayout global=card(panel());global.addView(kicker("ОБЩИЙ ПРОФИЛЬ",C_SAGE));global.addView(text("Рейтинг знаний · "+s.rating+"/100",20,ink(),true));global.addView(text("Проверено "+s.answered+" из "+s.total+" · ещё не проверено "+Math.max(0,s.total-s.answered),13.5f,muted(),false));global.addView(text("Точность "+s.accuracy+"% · в повторение из этой попытки: "+Math.max(0,newErrors),13.5f,muted(),false));global.addView(text(s.weakArea==null?"Слабая область: данных пока мало":"Слабая область: "+s.weakArea.title+" · "+s.weakArea.accuracy()+"%",13.5f,muted(),false));
    }

    /**
     * One compact dashboard, rather than several nested cards, derived only from
     * persisted KnowledgeAnalytics data. A sparse sample never displays a false
     * precision claim; coverage and accuracy are explicitly distinguished.
     */
    private void renderProfile(boolean push){
        clearActiveFlow();
        clear("profile","",push);
        currentSection="profile";
        appTop();
        header("Прогресс","Рейтинг, охват, точность и дальнейшее повторение.");

        KnowledgeAnalytics model=analytics();
        KnowledgeAnalytics.Summary s=model.summary();
        LinearLayout summary=card(panel());
        summary.setPadding(dp(12),dp(12),dp(12),dp(12));
        LinearLayout first=new LinearLayout(this);
        first.setOrientation(LinearLayout.HORIZONTAL);
        first.setGravity(Gravity.CENTER_VERTICAL);

        first.addView(profileRing(s.rating),new LinearLayout.LayoutParams(dp(110),dp(110)));
        LinearLayout details=new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(12),0,0,0);
        details.addView(text(s.level,19,ink(),true));
        details.addView(text("Рейтинг знаний · "+s.rating+" из 100",12.5f,muted(),false));
        details.addView(text(s.answered+" проверено из "+s.total+" заданий",12.5f,muted(),false));
        profileCompactMeter(details,"Охват базы",s.coverage,C_BLUE);
        profileCompactMeter(details,"Точность ответов",s.answered>=20?s.accuracy:-1,C_SAGE);
        first.addView(details,new LinearLayout.LayoutParams(0,-2,1));
        summary.addView(first);

        LinearLayout metrics=new LinearLayout(this);
        metrics.setGravity(Gravity.CENTER_VERTICAL);
        metrics.setPadding(0,dp(8),0,dp(4));
        profileCompactMetric(metrics,"Ошибки",String.valueOf(s.wrong));
        profileCompactMetric(metrics,"Исправлено",String.valueOf(s.corrected));
        profileCompactMetric(metrics,"Повторить",String.valueOf(model.reviewNowCount()));
        summary.addView(metrics,new LinearLayout.LayoutParams(-1,-2));

        if(s.nextLevel!=null&&!s.nextLevel.isEmpty()){
            TextView next=text("Следующий уровень: "+s.nextLevel,12.5f,muted(),false);
            next.setPadding(0,dp(7),0,0);
            summary.addView(next);
        }

        LinearLayout actions=new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        Button repeat=outline("Повторить · "+model.reviewNowCount());
        repeat.setOnClickListener(v->renderRepeatHub(true));
        actions.addView(repeat,new LinearLayout.LayoutParams(0,dp(46),1));
        Button detailsButton=outline("Аналитика");
        detailsButton.setOnClickListener(v->renderDetailedAnalytics(true));
        LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(0,dp(46),1);
        dlp.setMargins(dp(8),0,0,0);
        actions.addView(detailsButton,dlp);
        page.addView(actions);
        // Accessible without scrolling through all the coverage meters.
        Button taskNavigator=outline("Разделы викторин  ·  выбрать режим");
        taskNavigator.setOnClickListener(v->renderTaskNavigator(0,true));
        LinearLayout.LayoutParams navigatorLp=new LinearLayout.LayoutParams(-1,dp(46));
        navigatorLp.setMargins(0,dp(7),0,0);
        page.addView(taskNavigator,navigatorLp);


        KnowledgeAnalytics.AreaStats weakArea=s.weakArea;
        if(weakArea!=null&&weakArea.wrong>0){
            LinearLayout weak=card(sandSoft());
            weak.addView(text("Внимание · "+weakArea.title,15.5f,ink(),true));
            weak.addView(text(weakArea.wrong+" текущих ошибок · точность "+weakArea.accuracy()+"%",12.5f,muted(),false));
            Button fix=outline("Разобрать ошибки");
            fix.setOnClickListener(v->startAreaErrors(weakArea.key));
            weak.addView(fix,new LinearLayout.LayoutParams(-1,dp(43)));
        }

        TextView sections=text("Освоение по разделам",18,ink(),true);
        sections.setPadding(0,dp(10),0,dp(4));
        page.addView(sections);
        LinearLayout areas=card(panel());
        areas.setPadding(dp(12),dp(8),dp(12),dp(10));
        for(KnowledgeAnalytics.AreaStats a:model.areaStats().values()){
            LinearLayout item=new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(0,dp(6),0,dp(7));
            int value=a.enoughData()?a.accuracy():a.coverage();
            String detail=a.enoughData()?"Точность · "+a.answered+" заданий":"Охват · "+a.answered+" из "+a.total;
            TextView label=text(a.title,14.5f,ink(),true);
            item.addView(label);
            profileCompactMeter(item,detail,value,a.enoughData()?C_SAGE:C_BLUE);
            item.setContentDescription(a.title+". "+detail+". "+value+" процентов. Открыть задания");
            item.setOnClickListener(v->continueArea(a.key));
            areas.addView(item);
        }
        if(model.areaStats().isEmpty()){
            areas.addView(text("Начните обучение, чтобы увидеть диаграмму по разделам.",13,muted(),false));
        }

        Button reset=outline("Сбросить прогресс");
        reset.setTextColor(muted());
        reset.setTextSize(sz(12.5f));
        reset.setOnClickListener(v->showResetProgressDialog());
        page.addView(reset,new LinearLayout.LayoutParams(-1,dp(42)));
    }

    private View profileRing(int rating){
        final int score=Math.max(0,Math.min(100,rating));
        View ring=new View(this){
            float drawnScore=motionIsFull()?0f:score;
            ValueAnimator animator;
            @Override protected void onAttachedToWindow(){
                super.onAttachedToWindow();
                if(motionIsFull()&&score>0){
                    animator=ValueAnimator.ofFloat(0f,score);
                    animator.setDuration(340);
                    animator.setInterpolator(new android.view.animation.DecelerateInterpolator());
                    animator.addUpdateListener(a->{drawnScore=(Float)a.getAnimatedValue();invalidate();});
                    animator.start();
                }
            }
            @Override protected void onDetachedFromWindow(){
                if(animator!=null){animator.cancel();animator=null;}
                super.onDetachedFromWindow();
            }
            @Override protected void onDraw(Canvas canvas){
                super.onDraw(canvas);
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
                float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.max(1f,Math.min(cx,cy)-dp(10));
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(8));
                p.setColor(line());
                canvas.drawCircle(cx,cy,r,p);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(dark?blend(C_SAGE,Color.WHITE,.35f):C_SAGE);
                canvas.drawArc(new RectF(cx-r,cy-r,cx+r,cy+r),-90,drawnScore*3.6f,false,p);
                p.setStyle(Paint.Style.FILL);
                p.setTextAlign(Paint.Align.CENTER);
                p.setColor(ink());
                p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
                p.setTextSize(dp(29));
                canvas.drawText(score+"",cx,cy-(p.ascent()+p.descent())/2, p);
            }
        };
        ring.setContentDescription("Рейтинг знаний: "+score+" из 100");
        return ring;
    }

    private void profileCompactMeter(LinearLayout parent,String label,int percent,int color){
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView name=text(label,11.7f,muted(),false);
        row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView value=text(percent<0?"Пока мало ответов":percent+"%",11.7f,percent<0?muted():ink(),true);
        row.addView(value);
        parent.addView(row);
        if(percent>=0){
            ProgressBar meter=progressBar(Math.min(100,Math.max(0,percent)),color);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(5));
            lp.setMargins(0,dp(4),0,dp(5));
            parent.addView(meter,lp);
        }
    }

    private void profileCompactMetric(LinearLayout parent,String label,String value){
        LinearLayout slot=new LinearLayout(this);
        slot.setOrientation(LinearLayout.VERTICAL);
        slot.setGravity(Gravity.CENTER);
        TextView n=text(value,19f,ink(),true);
        n.setGravity(Gravity.CENTER);
        slot.addView(n);
        TextView caption=text(label,11.3f,muted(),false);
        caption.setGravity(Gravity.CENTER);
        slot.addView(caption);
        parent.addView(slot,new LinearLayout.LayoutParams(0,-2,1));
    }

    private void profileMetricRow(LinearLayout parent,String a,String av,String b,String bv){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.addView(metricBox(a,av),new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(8),0,0,0);row.addView(metricBox(b,bv),lp);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.setMargins(0,dp(4),0,dp(4));parent.addView(row,rp);
    }

    private LinearLayout metricBox(String label,String value){LinearLayout c=newSurface(panel(),15,10,1);c.addView(text(value,19,ink(),true));c.addView(text(label,11.8f,muted(),false));return c;}

    private void addAreaCard(KnowledgeAnalytics.AreaStats area,boolean buttons){
        LinearLayout c=card(panel());LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);top.setGravity(Gravity.CENTER_VERTICAL);top.addView(text(area.title,17.5f,ink(),true),new LinearLayout.LayoutParams(0,-2,1));top.addView(text(area.enoughData()?area.accuracy()+"%":"Данных пока мало",area.enoughData()?17:12.5f,area.enoughData()?C_SAGE:muted(),true));c.addView(top);c.addView(text(area.description,13.2f,muted(),false));c.addView(text("Проверено "+area.answered+" из "+area.total+" · ошибок "+area.wrong,12.8f,muted(),false));c.addView(progressBar(area.enoughData()?area.accuracy():area.coverage(),area.enoughData()?C_SAGE:C_BLUE),new LinearLayout.LayoutParams(-1,dp(7)));if(buttons){LinearLayout row=new LinearLayout(this);Button cont=outline("Продолжить тему");cont.setOnClickListener(v->continueArea(area.key));row.addView(cont,new LinearLayout.LayoutParams(0,dp(48),1));Button repeat=outline("Повторить ошибки"+(area.wrong>0?" · "+area.wrong:""));repeat.setEnabled(area.wrong>0);repeat.setAlpha(area.wrong>0?1f:.45f);repeat.setOnClickListener(v->startAreaErrors(area.key));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(dp(7),0,0,0);row.addView(repeat,lp);c.addView(row);}}

    private void continueArea(String area){KnowledgeAnalytics.QuestionRef q=analytics().firstToContinue(area);if(q==null)toast("В этой области пока нет заданий");else openQuestion(q,true);}
    private void startAreaErrors(String area){List<KnowledgeAnalytics.QuestionRef> list=analytics().questionsForArea(area,true);if(list.isEmpty())toast("Текущих ошибок в этой области нет");else beginFlow("review_errors",list);}

    private void renderDetailedAnalytics(boolean push){
        clearActiveFlow();clear("analytics","",push);currentSection="profile";appTop();header("Подробная аналитика","Только фактические ответы и сохранённые попытки — без вымышленных процентов.");KnowledgeAnalytics model=analytics();KnowledgeAnalytics.Summary s=model.summary();
        LinearLayout total=card(sageSoft());total.addView(text("Всего отвечено: "+s.answered,18,ink(),true));total.addView(text("Общая точность: "+s.accuracy+"% · рейтинг знаний: "+s.rating+"/100",14,muted(),false));total.addView(text("Отслеживаемых областей: "+model.areaStats().size()+" · на повторение: "+model.reviewNowCount(),14,muted(),false));total.addView(text("Текущих ошибок: "+s.wrong+" · исправленных: "+s.corrected,14,muted(),false));
        LinearLayout formula=card(blueSoft());formula.addView(text("Как считается рейтинг",19,ink(),true));formula.addView(text("45% — точность с доверием к выборке · 35% — охват всей актуальной базы · 10% — исправление прежних ошибок · 10% — среднее последних пяти экзаменов.",13.5f,muted(),false));formula.addView(text("Вес точности и исправлений достигает полного значения после 50 разных заданий, поэтому один удачный ответ не создаёт высокий рейтинг.",13.2f,muted(),false));
        LinearLayout areas=card(panel());areas.addView(text("Результаты по областям",20,ink(),true));for(KnowledgeAnalytics.AreaStats a:model.areaStats().values()){areas.addView(text(a.title+" — "+(a.enoughData()?a.accuracy()+"%":"данных пока мало"),15,ink(),true));areas.addView(text("Проверено "+a.answered+" из "+a.total+" · ошибок "+a.wrong,12.5f,muted(),false));areas.addView(progressBar(a.enoughData()?a.accuracy():a.coverage(),a.enoughData()?C_SAGE:C_BLUE),new LinearLayout.LayoutParams(-1,dp(6)));}
        LinearLayout exams=card(blueSoft());exams.addView(text("Результаты экзаменов",20,ink(),true));List<KnowledgeAnalytics.ExamRecord> history=model.examHistory();if(history.isEmpty()){int legacy=model.lastExamPercent();exams.addView(text(legacy<0?"Экзамен ещё не проходился.":"Сохранён результат прежнего итогового экзамена: "+legacy+"%. Дата старой попытки недоступна, поэтому история задним числом не создаётся.",13.5f,muted(),false));}else for(int i=0;i<Math.min(6,history.size());i++){KnowledgeAnalytics.ExamRecord r=history.get(i);exams.addView(text(examTypeTitle(r.type)+" · "+r.percent+"%",15,ink(),true));exams.addView(text(formatDate(r.time)+" · "+r.correct+" верно из "+r.total,12.5f,muted(),false));}
        LinearLayout trend=card(lavSoft());trend.addView(text("Динамика улучшения",20,ink(),true));Integer delta=model.recentImprovement();if(delta==null)trend.addView(text("Данных пока недостаточно: нужно не менее 20 новых ответов для сравнения двух последовательных отрезков.",13.5f,muted(),false));else trend.addView(text((delta>0?"Точность последних 10 ответов выше на "+delta+" п.п.":delta<0?"Точность последних 10 ответов ниже на "+Math.abs(delta)+" п.п.":"Последние два отрезка по 10 ответов дали одинаковую точность."),14.5f,ink(),true));
    }

    private String examTypeTitle(String type){if("weak".equals(type))return"Экзамен по слабым темам";if("repeat".equals(type))return"Повторный экзамен";return"Итоговый экзамен";}
    private String formatDate(long time){return new SimpleDateFormat("dd.MM.yyyy",Locale.getDefault()).format(new Date(time));}

    private void showResetProgressDialog(){
        final Dialog d=new Dialog(this);LinearLayout shell=newSurface(dark?Color.rgb(34,41,37):panel(),24,16,7);shell.addView(text("Сбросить прогресс?",21,ink(),true));shell.addView(text("Ответы, ошибки, интервальная очередь и история экзаменов будут удалены. Закладки, сохранённые смыслы, открытые уроки и настройки останутся.",14,muted(),false));Button reset=action("Сбросить",C_BAD);Button cancel=outline("Отмена");shell.addView(reset,new LinearLayout.LayoutParams(-1,dp(50)));shell.addView(cancel,new LinearLayout.LayoutParams(-1,dp(46)));cancel.setOnClickListener(v->d.dismiss());reset.setOnClickListener(v->{SharedPreferences.Editor e=prefs.edit();for(String key:new HashSet<>(prefs.getAll().keySet())){if(key.equals("answered_ids")||key.equals("wrong_ids")||key.equals("corrected_ids")||key.equals("answered_total")||key.equals("correct_total")||key.equals("last_quiz_mode")||key.equals("last_mode")||key.equals("mind_mistakes_answered")||key.equals("mind_mistakes_wrong")||key.equals("mind_life_answered")||key.equals("mind_life_wrong")||key.equals("analytics_scenario_migration_v1")||key.startsWith("idx_")||key.startsWith("answered_")||key.startsWith("correct_")||key.startsWith("ka_")||key.startsWith("review_")||key.startsWith("attempt_")||key.startsWith("first_attempt_")||key.startsWith("last_attempt_")||key.startsWith("exam_")||key.startsWith("quiz_result_")||key.startsWith("flow_result_"))e.remove(key);}e.apply();d.dismiss();renderProfile(false);});d.setContentView(shell);d.show();Window w=d.getWindow();if(w!=null){w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*.9f),-2);}
    }

    private void settingsHeading(String title){
        TextView label=text(title,16.5f,ink(),true);
        label.setPadding(0,dp(12),0,dp(6));
        add(label);
    }

    private TextView settingsOption(String label,boolean selected,Runnable action){
        TextView option=text((selected?"✓  ":"   ")+label,14.5f,selected?(dark?Color.rgb(164,201,180):C_SAGE):ink(),selected);
        option.setGravity(Gravity.CENTER_VERTICAL);
        option.setPadding(dp(12),0,dp(12),0);
        option.setMinHeight(dp(46));
        option.setBackground(solidBg(selected?sageSoft():panel(),14,0));
        option.setOnClickListener(v->action.run());
        return option;
    }

    private void renderSettings(boolean push){
        clear("settings","",push);
        currentSection="settings";
        appTop();
        header("Настройки","Текст, оформление и анимации");

        settingsHeading("Размер текста");
        LinearLayout sizes=new LinearLayout(this);
        float[] scales={.9f,1f,1.15f,1.28f};
        String[] scaleNames={"S","M","L","XL"};
        for(int i=0;i<scales.length;i++){
            final float scale=scales[i];
            TextView choice=settingsOption(scaleNames[i],Math.abs(fontScale-scale)<.02f,()->{
                fontScale=scale;
                prefs.edit().putFloat("fontScale",scale).apply();
                renderSettings(false);
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);
            if(i>0)lp.setMargins(dp(6),0,0,0);
            sizes.addView(choice,lp);
        }
        page.addView(sizes);

        settingsHeading("Стиль текста");
        String[][] modes={{"modern","Современный"},{"classic","Классический"},{"compact","Компактный"}};
        for(String[] mode:modes){
            TextView item=settingsOption(mode[1],fontMode.equals(mode[0]),()->{
                fontMode=mode[0];
                prefs.edit().putString("fontMode",fontMode).apply();
                renderSettings(false);
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(46));
            lp.setMargins(0,0,0,dp(4));
            page.addView(item,lp);
        }

        settingsHeading("Межстрочный интервал чтения");
        LinearLayout spacing=new LinearLayout(this);
        float[] intervals={1.09f,1.25f,1.40f};
        String[] names={"Обычный","Средний","Широкий"};
        for(int i=0;i<intervals.length;i++){
            final float interval=intervals[i];
            TextView option=settingsOption(names[i],Math.abs(readingLineSpacing-interval)<.02f,()->{
                readingLineSpacing=interval;
                prefs.edit().putFloat("reader_line_spacing",interval).apply();
                renderSettings(false);
            });
            option.setTextSize(sz(12.6f));
            option.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);
            if(i>0)lp.setMargins(dp(6),0,0,0);
            spacing.addView(option,lp);
        }
        page.addView(spacing);

        settingsHeading("Анимации");
        String[][] motionOptions={{"full","Полные"},{"minimal","Минимальные"},{"off","Отключены"}};
        for(String[] opt:motionOptions){
            TextView choice=settingsOption(opt[1],motionMode.equals(opt[0]),()->{
                motionMode=opt[0];
                prefs.edit().putString("motion_mode",motionMode).apply();
                renderSettings(false);
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(46));
            lp.setMargins(0,0,0,dp(4));
            page.addView(choice,lp);
        }
        add(text("Системное отключение анимаций Android также соблюдается.",12.5f,muted(),false));

        settingsHeading("Оформление");
        String[][] themeOptions={
                {"system","Авто · как в системе"},
                {"light","Светлая тема"},
                {"dark","Тёмная тема"}
        };
        for(String[] option:themeOptions){
            TextView choice=settingsOption(option[1],themeMode.equals(option[0]),()->{
                chooseThemeMode(option[0]);
                buildShell();
                renderSettings(false);
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(46));
            lp.setMargins(0,0,0,dp(4));
            page.addView(choice,lp);
        }

        if(isReadingRoute(prefs.getString("last_reader_route",""))){
            settingsHeading("Чтение");
            TextView resume=settingsOption("Вернуться к последнему чтению",false,this::resumeLastReader);
            page.addView(resume,new LinearLayout.LayoutParams(-1,dp(48)));
            add(text("Восстанавливает раздел и сохранённую позицию прокрутки.",12.5f,muted(),false));
        }
    }

    private void renderMenu(boolean push){
        showSectionsDialog();
    }

    // Compact rows are used only in the navigation catalog. Keep courses'
    // original cards and reader typography unchanged.
    private void personalReadingShortcut(String title,String subtitle,Runnable click){
        LinearLayout item=newSurface(panel(),16,10,0);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(dp(12),dp(8),dp(8),dp(8));
        item.setBackground(surfaceBg(panel(),
                dark?panel():blend(panel(),Color.WHITE,.055f),16,0));
        LinearLayout texts=new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(Gravity.CENTER_VERTICAL);
        TextView name=text(title,15.3f,ink(),true);
        name.setMinLines(1);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(name);
        TextView sub=text(subtitle,12.2f,muted(),false);
        sub.setMaxLines(2);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams subLp=new LinearLayout.LayoutParams(-1,-2);
        subLp.setMargins(0,dp(2),0,0);
        texts.addView(sub,subLp);
        item.addView(texts,new LinearLayout.LayoutParams(0,-2,1));
        TextView arrow=text("›",22,C_SAGE,false);
        arrow.setGravity(Gravity.CENTER);
        item.addView(arrow,new LinearLayout.LayoutParams(dp(28),dp(36)));
        item.setMinimumHeight(dp(62));
        item.setContentDescription(title+". "+subtitle);
        item.setOnClickListener(v->click.run());
        installPressMotion(item,.985f);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(5),0,0);
        page.addView(item,lp);
    }

    /**
     * The Home navigation tab focuses on learning actions, not duplicate
     * course tiles. Courses remain accessible from the main dashboard.
     * Saved items remain within their original course flows.
     */
    private void renderPersonalReadingHub(boolean push){
        clearActiveFlow();
        clear("personalReadingHub","",push);
        currentSection="home";
        appTop();
        header("Навигация",
                "Тренажёры, задания, упражнения, повторение и поиск по материалам. "
                +"Курсы и книги доступны на главном экране.");

        page.addView(kicker("ТРЕНАЖЁР И ЗАДАНИЯ",C_SAGE));
        personalReadingShortcut("Тренажёр викторин",
                "Режимы и вопросы по конкретным темам",
                ()->renderTaskNavigator(0,true));
        personalReadingShortcut("Все викторины",
                "Аль-Фатиха, Тайны молитвы, малый ширк",
                ()->renderQuizCenter(true));
        personalReadingShortcut("Экзамены",
                "Итоговые проверки понимания",
                ()->renderExamCenter(true));
        personalReadingShortcut("Повторение",
                "Ошибки и задания для закрепления",
                ()->renderRepeatHub(true));

        page.addView(kicker("ПРАКТИЧЕСКИЕ РАЗДЕЛЫ",C_SAGE));
        personalReadingShortcut("Тренировка чтения",
                "Пошаговые задания по Аль-Фатихе",
                ()->renderMindReadingTraining(1,0,true));
        personalReadingShortcut("Практические ситуации",
                "Применение изученного в повседневной жизни",
                ()->renderMindApplicationsHub(true));
        personalReadingShortcut("Связи аятов",
                "Как смыслы Аль-Фатихи связаны друг с другом",
                ()->renderMindConnections(true));
        personalReadingShortcut("Словарь молитвы",
                "Слова молитвы, значения и разъяснения",
                ()->renderPrayerGlossary(true));
        personalReadingShortcut("Ошибки в молитве",
                "Разбор ошибок и правильного понимания",
                ()->renderPrayerErrorsHub(true));
        personalReadingShortcut("Малый ширк · жизненные ситуации",
                "Практические примеры и разбор",
                ()->renderMinorShirkDailyList(true));
        personalReadingShortcut("Малый ширк · словарь",
                "Понятия и их объяснения",
                ()->renderMinorShirkGlossary(true));

        page.addView(kicker("ПОИСК И ПРОГРЕСС",C_BLUE));
        personalReadingShortcut("Поиск по материалам",
                "Найти нужную тему и открыть её сразу",
                ()->renderSearch(true));
        personalReadingShortcut("Прогресс и аналитика",
                "Результаты заданий, экзаменов и динамика",
                ()->renderProfile(true));
    }

    private void openContents(){
        String type=current==null?"":current.type;
        if("analytics".equals(type)||"profile".equals(type)
                ||"knowledgeSnapshot".equals(type)){
            renderTaskNavigator(0,true);
            return;
        }
        if("taskNavigator".equals(type)){
            if(scroll!=null)scroll.smoothScrollTo(0,0);
            return;
        }
        if("taskModeQuestions".equals(type)){
            String[] navArgs=current.arg.split(":");
            int activeFilter=navArgs.length>1?parseInt(navArgs[1]):0;
            renderTaskNavigator(activeFilter,true);
            return;
        }
        if("home".equals(type) || "personalReadingHub".equals(type)){
            if("personalReadingHub".equals(type)){
                if(scroll!=null)scroll.smoothScrollTo(0,0);
            }else renderPersonalReadingHub(true);
            return;
        }

        // Return to the contents/list of the section currently being read.
        if(type.startsWith("hadithQudsi") || "hadithQudsi".equals(currentSection)){
            if("hadithQudsiHub".equals(type)){
                if(scroll!=null)scroll.smoothScrollTo(0,0);
            }else{
                renderHadithQudsiHub(true);
            }
            return;
        }

        if(type.startsWith("minorShirk")){
            if("minorShirkCourse".equals(type)){
                renderMinorShirkCourseList(true);
            }else if("minorShirkDaily".equals(type) || "minorShirkTrainer".equals(type)){
                renderMinorShirkDailyList(true);
            }else if("minorShirkCourseList".equals(type) || "minorShirkDailyList".equals(type) || "minorShirkHub".equals(type)){
                if(scroll!=null)scroll.smoothScrollTo(0,0);
            }else{
                renderMinorShirkHub(true);
            }
            return;
        }

        if(type.startsWith("prayer")){
            if("prayerSecretsHub".equals(type)){
                if(scroll!=null)scroll.smoothScrollTo(0,0);
            }else if("prayerQuizHub".equals(type) || "prayerCheck".equals(type) || "prayerCheckResult".equals(type)){
                renderPrayerQuizHub(true);
            }else{
                renderPrayerSecretsHub(true);
            }
            return;
        }

        if(type.startsWith("mind") || "intro".equals(type)){
            if("mindHub".equals(type)){
                if(scroll!=null)scroll.smoothScrollTo(0,0);
            }else{
                renderMindHub(true);
            }
            return;
        }

        if("quizCenter".equals(type) || "quizHub".equals(type) || "quiz".equals(type) || "quizResult".equals(type)){
            renderQuizCenter(true);
            return;
        }

        showContentsDialog();
    }

    private LinearLayout dialogSheet(String title,String subtitle,int iconRes){
        LinearLayout shell=newSurface(
                dark?Color.rgb(34,41,37):panel(),
                22,
                12,
                5
        );

        View handle=new View(this);
        handle.setBackground(solidBg(
                dark?Color.rgb(86,94,89):Color.rgb(205,198,187),
                99,
                0
        ));
        LinearLayout.LayoutParams handleLp=
                new LinearLayout.LayoutParams(dp(34),dp(4));
        handleLp.gravity=Gravity.CENTER_HORIZONTAL;
        handleLp.setMargins(0,0,0,dp(10));
        shell.addView(handle,handleLp);

        LinearLayout head=new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon=new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(dark?Color.rgb(176,195,185):Color.rgb(82,112,97));
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setPadding(dp(9),dp(9),dp(9),dp(9));
        icon.setBackground(surfaceBg(
                dark?Color.rgb(45,55,50):Color.rgb(239,243,239),
                dark?Color.rgb(42,51,47):Color.rgb(246,245,240),
                13,
                dark?Color.rgb(62,72,67):Color.rgb(227,222,213)
        ));
        head.addView(icon,new LinearLayout.LayoutParams(dp(42),dp(42)));

        LinearLayout titles=new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setGravity(Gravity.CENTER_VERTICAL);
        titles.setPadding(dp(10),0,dp(4),0);

        TextView h=text(title,20.5f,ink(),true);
        h.setPadding(0,0,0,0);
        titles.addView(h,new LinearLayout.LayoutParams(-1,-2));

        TextView sub=text(subtitle,11.2f,muted(),false);
        sub.setPadding(0,dp(2),0,0);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titles.addView(sub,new LinearLayout.LayoutParams(-1,-2));

        head.addView(titles,new LinearLayout.LayoutParams(0,dp(46),1));

        Button close=outline("×");
        close.setTextSize(sz(18));
        close.setMinWidth(0);
        close.setMinimumWidth(0);
        close.setPadding(0,0,0,0);
        head.addView(close,new LinearLayout.LayoutParams(dp(38),dp(38)));
        close.setTag("dialog-close");

        shell.addView(head,new LinearLayout.LayoutParams(-1,dp(48)));

        View divider=new View(this);
        divider.setBackgroundColor(line());
        LinearLayout.LayoutParams dividerLp=
                new LinearLayout.LayoutParams(-1,dp(1));
        dividerLp.setMargins(0,dp(8),0,dp(10));
        shell.addView(divider,dividerLp);

        return shell;
    }

    private Button dialogCloseButton(LinearLayout shell){
        LinearLayout head=(LinearLayout)shell.getChildAt(1);
        return (Button)head.getChildAt(head.getChildCount()-1);
    }

    private LinearLayout sectionDialogCard(
            int iconRes,
            boolean artwork,
            String title,
            String sub,
            String detail,
            int accent){

        LinearLayout c=homeSurface(
                dark?Color.rgb(39,46,42):Color.rgb(251,248,242),
                18,
                10,
                1
        );
        c.setGravity(Gravity.TOP);

        LinearLayout top=new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon=new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setScaleType(
                artwork
                        ?ImageView.ScaleType.FIT_CENTER
                        :ImageView.ScaleType.CENTER_INSIDE
        );
        if(!artwork){
            icon.setColorFilter(accent);
            icon.setPadding(dp(9),dp(9),dp(9),dp(9));
        }else{
            icon.setPadding(dp(1),dp(1),dp(1),dp(1));
        }
        icon.setBackground(surfaceBg(
                dark?Color.rgb(47,55,51):blend(accent,Color.WHITE,.88f),
                dark?Color.rgb(44,52,48):blend(accent,Color.WHITE,.93f),
                12,
                dark?Color.rgb(63,72,68):blend(accent,Color.WHITE,.72f)
        ));
        top.addView(icon,new LinearLayout.LayoutParams(dp(40),dp(40)));

        top.addView(new Space(this),new LinearLayout.LayoutParams(0,1,1));

        TextView arrow=text("›",20,muted(),false);
        arrow.setGravity(Gravity.CENTER);
        arrow.setPadding(0,0,0,0);
        top.addView(arrow,new LinearLayout.LayoutParams(dp(26),dp(36)));

        c.addView(top,new LinearLayout.LayoutParams(-1,dp(40)));

        TextView titleView=text(title,15.1f,ink(),true);
        titleView.setPadding(0,dp(6),0,0);
        titleView.setMaxLines(2);
        titleView.setEllipsize(null);
        c.addView(titleView,new LinearLayout.LayoutParams(-1,-2));

        TextView subView=text(sub,11.0f,muted(),false);
        subView.setPadding(0,dp(2),0,0);
        subView.setMaxLines(2);
        subView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.addView(subView,new LinearLayout.LayoutParams(-1,-2));

        TextView detailView=text(detail,10.8f,accent,true);
        detailView.setPadding(0,dp(3),0,0);
        detailView.setSingleLine(true);
        detailView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.addView(detailView,new LinearLayout.LayoutParams(-1,-2));
        installPressMotion(c,.975f);
        return c;
    }

    private void showContentsDialog(){
        final Dialog d=new Dialog(this);
        d.setOnDismissListener(ignored->{
            if(morphNavIndex==1 && "home".equals(current.type))
                animateMorphNavTo(0,true);
        });
        LinearLayout shell=dialogSheet(
                "Содержание",
                "Все основные разделы в одном месте",
                R.drawable.ic_nav_contents
        );
        Button close=dialogCloseButton(shell);

        LinearLayout row1=new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout a=sectionDialogCard(
                R.drawable.home_book_mockup,
                true,
                "Аль-Фатиха",
                "Осознанное чтение",
                "Продолжить курс",
                C_SAGE
        );
        a.setOnClickListener(v->morphOpenDialogCard(a,d,()->{renderMindHub(true);}));
        row1.addView(a,new LinearLayout.LayoutParams(0,dp(132),1));

        LinearLayout b=sectionDialogCard(
                R.drawable.home_mihrab_mockup,
                true,
                "Тайны молитвы",
                "Слова и состояния сердца",
                "Открыть раздел",
                Color.rgb(132,108,74)
        );
        b.setOnClickListener(v->morphOpenDialogCard(b,d,()->{renderPrayerSecretsHub(true);}));
        LinearLayout.LayoutParams bLp=
                new LinearLayout.LayoutParams(0,dp(132),1);
        bLp.setMargins(dp(7),0,0,0);
        row1.addView(b,bLp);
        shell.addView(row1);

        LinearLayout row2=new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout c=sectionDialogCard(
                R.drawable.home_minor_shirk_exact,
                true,
                "Малый ширк",
                "Защита единобожия",
                "Курс и ситуации",
                dark?Color.rgb(137,153,145):Color.rgb(103,126,115)
        );
        c.setOnClickListener(v->morphOpenDialogCard(c,d,()->{renderMinorShirkHub(true);}));
        row2.addView(c,new LinearLayout.LayoutParams(0,dp(132),1));

        LinearLayout az=sectionDialogCard(
                R.drawable.home_azkar_mockup,
                true,
                "Азкары",
                "Утро и вечер",
                "ат-Тарифи",
                dark?Color.rgb(144,165,177):Color.rgb(102,128,143)
        );
        az.setOnClickListener(v->{d.dismiss();openAzkar();});
        LinearLayout.LayoutParams azLp=
                new LinearLayout.LayoutParams(0,dp(132),1);
        azLp.setMargins(dp(7),0,0,0);
        row2.addView(az,azLp);
        LinearLayout.LayoutParams r2p=
                new LinearLayout.LayoutParams(-1,-2);
        r2p.setMargins(0,dp(7),0,0);
        shell.addView(row2,r2p);

        LinearLayout row3=new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout q=sectionDialogCard(
                R.drawable.home_quiz_mockup,
                true,
                "Викторины",
                "Проверка понимания",
                "Все режимы",
                dark?Color.rgb(157,143,171):Color.rgb(112,96,134)
        );
        q.setOnClickListener(v->morphOpenDialogCard(q,d,()->{renderQuizCenter(true);}));
        row3.addView(q,new LinearLayout.LayoutParams(0,dp(132),1));

        LinearLayout m=sectionDialogCard(
                R.drawable.home_resume_mockup,
                true,
                "Хадисы-кудси",
                "44 достоверных хадиса",
                "Сахих и хасан",
                dark?Color.rgb(144,165,177):Color.rgb(102,128,143)
        );
        m.setOnClickListener(v->morphOpenDialogCard(m,d,()->{renderHadithQudsiHub(true);}));
        LinearLayout.LayoutParams mLp=
                new LinearLayout.LayoutParams(0,dp(132),1);
        mLp.setMargins(dp(7),0,0,0);
        row3.addView(m,mLp);
        LinearLayout.LayoutParams r3p=
                new LinearLayout.LayoutParams(-1,-2);
        r3p.setMargins(0,dp(7),0,0);
        shell.addView(row3,r3p);

        close.setOnClickListener(v->d.dismiss());
        d.setContentView(shell);
        d.show();
        Window w=d.getWindow();
        if(w!=null){
            w.setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(
                            Color.TRANSPARENT
                    )
            );
            w.setDimAmount(.34f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp=w.getAttributes();
            lp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;
            lp.width=(int)(
                    getResources().getDisplayMetrics().widthPixels*.96f
            );
            lp.height=WindowManager.LayoutParams.WRAP_CONTENT;
            lp.y=dp(8);
            w.setAttributes(lp);
        }
    }

    private void showSectionsDialog(){
        final Dialog d=new Dialog(this);
        d.setOnDismissListener(ignored->{
            // A modal tab is transient; restore the actual page on dismissal.
            if(morphNavIndex==3)
                animateMorphNavTo(morphNavDestination(current.type),true);
        });
        KnowledgeAnalytics model=analytics();

        LinearLayout shell=dialogSheet(
                "Инструменты",
                "Поиск, повторение и сохранённые материалы",
                R.drawable.ic_nav_menu
        );
        Button close=dialogCloseButton(shell);

        LinearLayout row1=new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout search=sectionDialogCard(
                R.drawable.ic_tool_search_modern,
                false,
                "Поиск",
                "По всему приложению",
                "Слова и смыслы",
                dark?Color.rgb(157,143,171):Color.rgb(112,96,134)
        );
        search.setOnClickListener(v->morphOpenDialogCard(search,d,()->{renderSearch(true);}));
        row1.addView(search,new LinearLayout.LayoutParams(0,dp(132),1));

        LinearLayout repeat=sectionDialogCard(
                R.drawable.ic_tool_repeat_modern,
                false,
                "Повторение",
                "Ошибки и закрепление",
                model.reviewNowCount()+" сейчас",
                dark?Color.rgb(137,153,145):Color.rgb(103,126,115)
        );
        repeat.setOnClickListener(v->morphOpenDialogCard(repeat,d,()->{renderRepeatHub(true);}));
        LinearLayout.LayoutParams r1b=
                new LinearLayout.LayoutParams(0,dp(132),1);
        r1b.setMargins(dp(7),0,0,0);
        row1.addView(repeat,r1b);
        shell.addView(row1);

        LinearLayout row2=new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout bookmarks=sectionDialogCard(
                R.drawable.ic_tool_bookmark_modern,
                false,
                "Закладки",
                "Отмеченные вопросы",
                "Быстрый доступ",
                dark?Color.rgb(174,147,103):Color.rgb(145,104,42)
        );
        bookmarks.setOnClickListener(v->morphOpenDialogCard(bookmarks,d,()->{renderTaskNavigator(5,true);}));
        row2.addView(
                bookmarks,
                new LinearLayout.LayoutParams(0,dp(132),1)
        );

        LinearLayout historyCard=sectionDialogCard(
                R.drawable.ic_tool_history_modern,
                false,
                "История",
                "Экзамены и попытки",
                "Сохранённые результаты",
                dark?Color.rgb(144,165,177):Color.rgb(102,128,143)
        );
        historyCard.setOnClickListener(v->morphOpenDialogCard(historyCard,d,()->{renderExamHistory(true);}));
        LinearLayout.LayoutParams r2b=
                new LinearLayout.LayoutParams(0,dp(132),1);
        r2b.setMargins(dp(7),0,0,0);
        row2.addView(historyCard,r2b);
        LinearLayout.LayoutParams r2p=
                new LinearLayout.LayoutParams(-1,-2);
        r2p.setMargins(0,dp(7),0,0);
        shell.addView(row2,r2p);

        LinearLayout row3=new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout exam=sectionDialogCard(
                R.drawable.ic_tool_exam_modern,
                false,
                "Экзамен",
                "Итоговые проверки",
                model.lastExamPercent()<0
                        ?"Ещё не проходился"
                        :"Последний "+model.lastExamPercent()+"%",
                dark?Color.rgb(144,165,177):Color.rgb(102,128,143)
        );
        exam.setOnClickListener(v->morphOpenDialogCard(exam,d,()->{renderExamCenter(true);}));
        row3.addView(exam,new LinearLayout.LayoutParams(0,dp(132),1));

        LinearLayout saved=sectionDialogCard(
                R.drawable.ic_tool_saved_modern,
                false,
                "Сохранённое",
                "Важные смыслы",
                "Материалы курса",
                dark?Color.rgb(157,143,171):Color.rgb(112,96,134)
        );
        saved.setOnClickListener(v->morphOpenDialogCard(saved,d,()->{renderSavedMaterials(true);}));
        LinearLayout.LayoutParams r3b=
                new LinearLayout.LayoutParams(0,dp(132),1);
        r3b.setMargins(dp(7),0,0,0);
        row3.addView(saved,r3b);
        LinearLayout.LayoutParams r3p=
                new LinearLayout.LayoutParams(-1,-2);
        r3p.setMargins(0,dp(7),0,0);
        shell.addView(row3,r3p);


        Button medicineEntry=outline("Медицина Пророка ﷺ  ·  Книга Ибн аль-Каййима");
        // This action closes a Dialog and opens another Activity immediately.
        // Do not leave an animated detached Button competing with that window
        // handoff. Keep press animation on all non-transition buttons.
        medicineEntry.setOnTouchListener(null);
        medicineEntry.setOnClickListener(v->{
            // Do not animate the host navigation behind the Medicine Activity
            // launch: this transition is already handled by ActivityOptions.
            d.setOnDismissListener(null);
            d.dismiss();
            openMedicine();
        });
        LinearLayout.LayoutParams medicineEntryLp=
                new LinearLayout.LayoutParams(-1,dp(54));
        medicineEntryLp.setMargins(0,dp(8),0,0);
        shell.addView(medicineEntry,medicineEntryLp);

        close.setOnClickListener(v->d.dismiss());
        d.setContentView(shell);
        d.show();
        Window w=d.getWindow();
        if(w!=null){
            w.setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(
                            Color.TRANSPARENT
                    )
            );
            w.setDimAmount(.34f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp=w.getAttributes();
            lp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;
            lp.width=(int)(
                    getResources().getDisplayMetrics().widthPixels*.96f
            );
            lp.height=WindowManager.LayoutParams.WRAP_CONTENT;
            lp.y=dp(8);
            w.setAttributes(lp);
        }
    }


    private void openSection(){if(currentSection.equals("mind"))renderMindHub(true);else if(currentSection.equals("prayerSecrets"))renderPrayerSecretsHub(true);else if(currentSection.equals("minorShirk"))renderMinorShirkHub(true);else if(currentSection.equals("medicine"))openMedicine();else if(currentSection.equals("quiz"))renderQuizCenter(true);else if(currentSection.equals("review"))renderRepeatHub(true);else if(currentSection.equals("exam"))renderExamCenter(true);else if(currentSection.equals("profile")||currentSection.equals("settings"))renderProfile(true);else if(currentSection.equals("search"))renderSearch(true);else renderHome(true);}
    private void goBack(){
        if(!history.isEmpty()){
            Screen s=history.pop();
            restore(s);
            current.scrollY=s.scrollY;
            scroll.post(()->scroll.scrollTo(0,s.scrollY));
        }else renderHome(false);
    }

    private void restore(Screen s){switch(s.type){case"home":renderHome(false);break;case"personalReadingHub":renderPersonalReadingHub(false);break;case"heartCourseHub":renderHeartCourseHub(false);break;case"minorShirkHub":renderMinorShirkHub(false);break;case"hadithQudsiHub":renderHadithQudsiHub(false);break;case"hadithQudsiDetail":renderHadithQudsiDetail(Integer.parseInt(s.arg),false);break;case"minorShirkIntro":renderMinorShirkIntro(false);break;case"minorShirkGlossary":renderMinorShirkGlossary(false);break;case"minorShirkTrainer":renderMinorShirkTrainer(Integer.parseInt(s.arg),false);break;case"minorShirkSearch":renderMinorShirkSearch(false);break;case"minorShirkSaved":renderMinorShirkSaved(false);break;case"minorShirkCollection":renderMinorShirkCollection(s.arg,false);break;case"minorShirkCourseList":renderMinorShirkCourseList(false);break;case"minorShirkCourse":renderMinorShirkCourse(Integer.parseInt(s.arg),false);break;case"minorShirkDailyList":renderMinorShirkDailyList(false);break;case"minorShirkDaily":renderMinorShirkDaily(Integer.parseInt(s.arg),false);break;case"minorShirkQuiz":renderMinorShirkQuiz(Integer.parseInt(s.arg),false);break;case"minorShirkQuizResult":renderMinorShirkQuizResult(false);break;case"mindHub":renderMindHub(false);break;case"prayerSecretsHub":renderPrayerSecretsHub(false);break;case"prayerQuizHub":renderPrayerQuizHub(false);break;case"prayerIntro":renderPrayerIntro(false);break;case"prayerErrorsHub":renderPrayerErrorsHub(false);break;case"prayerError":renderPrayerError(Integer.parseInt(s.arg),false);break;case"prayerCheck":renderPrayerCheck(Integer.parseInt(s.arg),false);break;case"prayerCheckResult":renderPrayerCheckResult(false);break;case"prayerSecretLesson":renderPrayerSecretLesson(Integer.parseInt(s.arg),false);break;case"intro":renderIntro(false);break;case"mindLesson":renderMindLesson(Integer.parseInt(s.arg),false);break;case"mindConnections":renderMindConnections(false);break;case"mindHeart":renderMindLesson(Integer.parseInt(s.arg),false);break;case"mindApplications":renderMindApplicationsHub(false);break;case"mindMistakes":renderMindMistakes(Integer.parseInt(s.arg),false);break;case"mindLife":renderMindLife(Integer.parseInt(s.arg),false);break;case"mindReadingTraining":String[]p=s.arg.split(":");renderMindReadingTraining(Integer.parseInt(p[0]),Integer.parseInt(p[1]),false);break;case"search":renderSearch(false);break;case"prayerGlossary":renderPrayerGlossary(false);break;case"prayerGlossaryEntry":renderPrayerGlossaryEntry(Integer.parseInt(s.arg),false);break;case"mindResult":renderMindAssessmentResult(s.arg,false);break;case"mindSlow":renderMindSlow(Integer.parseInt(s.arg),false);break;case"mindStages":String[]m=s.arg.split(":");renderMindStages(Integer.parseInt(m[0]),Integer.parseInt(m[1]),false);break;case"quizCenter":renderQuizCenter(false);break;case"quizHub":renderQuizHub(false);break;case"quiz":String[]q=s.arg.split(":");renderNativeQuiz(q[0],Integer.parseInt(q[1]),false);break;case"quizResult":renderQuizResult(s.arg,false);break;case"repeat":renderRepeatHub(false);break;case"reviewQueue":if("today".equals(s.arg))renderReviewToday(false);else renderReviewQueue(s.arg,false);break;case"savedMaterials":renderSavedMaterials(false);break;case"examCenter":renderExamCenter(false);break;case"examHistory":renderExamHistory(false);break;case"flowResult":renderFlowResult(false);break;case"knowledgeSnapshot":renderKnowledgeSnapshot(false);break;case"taskNavigator":renderTaskNavigator(parseInt(s.arg),false);break;case"taskModeQuestions":String[] qm=s.arg.split(":");renderTaskModeQuestions(qm[0],qm.length>1?parseInt(qm[1]):0,false);break;case"analytics":renderDetailedAnalytics(false);break;case"profile":renderProfile(false);break;case"settings":renderSettings(false);break;case"menu":showSectionsDialog();break;default:renderHome(false);}}

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed(){goBack();}

    private JSONArray arr(String name){
        if(cache.containsKey(name))return cache.get(name);
        try(InputStream in=getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[]buf=new byte[8192];int n;while((n=in.read(buf))>0)out.write(buf,0,n);JSONArray a=new JSONArray(out.toString("UTF-8"));cache.put(name,a);return a;
        }catch(Exception e){e.printStackTrace();return new JSONArray();}
    }

    private JSONObject obj(String name){
        try(InputStream in=getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[]buf=new byte[8192];
            int n;
            while((n=in.read(buf))>0)out.write(buf,0,n);
            return new JSONObject(out.toString("UTF-8"));
        }catch(Exception e){
            e.printStackTrace();
            return new JSONObject();
        }
    }

    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
