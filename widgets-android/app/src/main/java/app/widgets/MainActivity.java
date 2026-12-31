package app.widgets;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.IntConsumer;

public class MainActivity extends Activity {
  static final int[][] THEMES={{0x5854FA,0xA15C9C},{0x0F766E,0x34D399},{0xEA580C,0xFBBF24},{0xBE123C,0xFB7185},
    {0x1D4ED8,0x38BDF8},{0x111827,0x374151},{0x6D28D9,0xEC4899},{0x14532D,0x65A30D}};
  int type, c1, c2, text=-1, radius=48, size=130, widgetId;
  String caption="";
  ImageView preview;

  @Override public void onCreate(Bundle b){ super.onCreate(b); open(getIntent()); }
  @Override public void onNewIntent(Intent i){ super.onNewIntent(i); open(i); }
  void open(Intent i){
    widgetId=i.getIntExtra("id",0);
    if(widgetId!=0){ load(Provider.prefs(this).getString("w"+widgetId,Provider.DEF)); editor(); } else library(false);
  }
  String design(){ return type+"|"+c1+"|"+c2+"|"+text+"|"+radius+"|"+size+"|"+caption; }
  void load(String d){
    String[] s=d.split("\\|",7);
    type=Integer.parseInt(s[0]); c1=Integer.parseInt(s[1]); c2=Integer.parseInt(s[2]); text=Integer.parseInt(s[3]);
    radius=Integer.parseInt(s[4]); size=Integer.parseInt(s[5]); caption=s[6];
  }
  int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
  LinearLayout column(){
    LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(dp(16),dp(16),dp(16),dp(32)); return l;
  }
  void show(View v){ ScrollView s=new ScrollView(this); s.addView(v); s.setFitsSystemWindows(true); setContentView(s); }
  Button button(LinearLayout l, String t, Runnable r){
    Button b=new Button(this); b.setText(t); b.setAllCaps(false); b.setOnClickListener(x->r.run()); l.addView(b); return b;
  }
  ImageView card(LinearLayout l, String d){
    ImageView v=new ImageView(this); v.setImageBitmap(Widgets.draw(this,d)); v.setAdjustViewBounds(true);
    v.setPadding(0,dp(6),0,dp(6)); l.addView(v,new LinearLayout.LayoutParams(-1,-2)); return v;
  }
  Set<String> saved(){ return new HashSet<>(Provider.prefs(this).getStringSet("saved",new HashSet<>())); }

  boolean inEditor;
  void library(boolean mine){
    inEditor=false; widgetId=0;
    LinearLayout l=column();
    button(l, mine?"Открыть библиотеку (50)":"Открыть мои виджеты", ()->library(!mine));
    if(mine){
      for(String d:saved()){
        card(l,d).setOnClickListener(v->{ load(d); editor(); });
        button(l,"Удалить",()->{ Set<String> s=saved(); s.remove(d); Provider.prefs(this).edit().putStringSet("saved",s).apply(); library(true); });
      }
    } else for(int i=0;i<Widgets.ALL.size();i++){
      int n=i; int[] t=THEMES[i%THEMES.length];
      String d=i+"|"+(0xFF000000|t[0])+"|"+(0xFF000000|t[1])+"|-1|48|130|";
      card(l,d).setOnClickListener(v->{ load(d); type=n; editor(); });
    }
    show(l);
  }
  void redraw(){ preview.setImageBitmap(Widgets.draw(this,design())); }
  void slider(LinearLayout l, String name, int max, int value, IntConsumer set){
    TextView t=new TextView(this); t.setText(name); l.addView(t);
    SeekBar s=new SeekBar(this); s.setMax(max); s.setProgress(value); l.addView(s);
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar x,int p,boolean user){ if(user){ set.accept(p); redraw(); } }
      public void onStartTrackingTouch(SeekBar x){} public void onStopTrackingTouch(SeekBar x){}
    });
  }
  int hue(int color){ float[] h=new float[3]; Color.colorToHSV(color,h); return (int)h[0]; }
  void editor(){
    inEditor=true;
    LinearLayout l=column();
    preview=card(l,design());
    LinearLayout row=new LinearLayout(this);
    for(int[] t:THEMES){
      View v=new View(this);
      GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF000000|t[0],0xFF000000|t[1]});
      g.setShape(GradientDrawable.OVAL); v.setBackground(g);
      v.setOnClickListener(x->{ c1=0xFF000000|t[0]; c2=0xFF000000|t[1]; redraw(); });
      LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(36),1); p.setMargins(dp(3),dp(8),dp(3),dp(8));
      row.addView(v,p);
    }
    l.addView(row);
    slider(l,"Свой цвет: начало",359,hue(c1),p->c1=Color.HSVToColor(new float[]{p,.75f,.75f}));
    slider(l,"Свой цвет: конец",359,hue(c2),p->c2=Color.HSVToColor(new float[]{p,.6f,.9f}));
    slider(l,"Скругление",100,radius,p->radius=p);
    slider(l,"Размер текста",120,size-60,p->size=p+60);
    button(l,"Цвет текста: белый / тёмный",()->{ text=text==-1?0xFF111827:-1; redraw(); });
    EditText e=new EditText(this); e.setHint("Своя подпись или текст заметки"); e.setSingleLine(); e.setText(caption); l.addView(e);
    e.addTextChangedListener(new TextWatcher(){
      public void beforeTextChanged(CharSequence s,int a,int b,int c){}
      public void onTextChanged(CharSequence s,int a,int b,int c){ caption=s.toString(); redraw(); }
      public void afterTextChanged(Editable s){}
    });
    if(widgetId!=0) button(l,"Применить к виджету",()->{
      Provider.prefs(this).edit().putString("w"+widgetId,design()).apply(); Provider.refresh(this); finish(); });
    button(l,"Сохранить в мои",()->{
      Set<String> s=saved(); s.add(design()); Provider.prefs(this).edit().putStringSet("saved",s).apply(); toast("Сохранено"); });
    button(l,"Добавить на экран",()->{
      AppWidgetManager m=AppWidgetManager.getInstance(this);
      Provider.prefs(this).edit().putString("last",design()).apply();
      if(!m.isRequestPinAppWidgetSupported()){ toast("Добавьте «Мои виджеты» через меню виджетов телефона"); return; }
      Intent done=new Intent(this,Provider.class).setAction("pinned").putExtra("design",design());
      m.requestPinAppWidget(new ComponentName(this,Provider.class),null,
        PendingIntent.getBroadcast(this,(int)System.currentTimeMillis(),done,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE));
    });
    button(l,"Назад",()->library(false));
    show(l);
  }
  void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
  @Override public void onBackPressed(){ if(inEditor) library(false); else super.onBackPressed(); }
}
