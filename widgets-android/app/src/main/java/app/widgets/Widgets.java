package app.widgets;
import android.app.ActivityManager;
import android.content.*;
import android.graphics.*;
import android.os.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Widgets {
  interface V { String get(Context c); }
  static class W { final String name; final V v; W(String n, V v){name=n;this.v=v;} }
  static final List<W> ALL = new ArrayList<>();
  static final Locale RU = new Locale("ru");
  static void add(String n, V v){ ALL.add(new W(n,v)); }
  static String fmt(String p, String zone){
    SimpleDateFormat f = new SimpleDateFormat(p, RU);
    if(zone!=null) f.setTimeZone(TimeZone.getTimeZone(zone));
    return f.format(new Date());
  }
  static void date(String n, String p){ add(n, c->fmt(p,null)); }
  static void city(String n, String z){ add(n, c->fmt("HH:mm",z)); }
  static Calendar now(){ return Calendar.getInstance(); }
  static String pct(double a, double b){ return Math.round(100*a/b)+"%"; }
  static double dayPart(){ Calendar k=now(); return (k.get(11)*60+k.get(12))/1440.0; }
  static int weekDay(){ return (now().get(Calendar.DAY_OF_WEEK)+5)%7; }
  static String until(int month, int day){
    Calendar a=now(); a.set(11,12); Calendar b=(Calendar)a.clone(); b.set(a.get(1),month,day);
    if(b.before(a)) b.add(Calendar.YEAR,1);
    return Math.round((b.getTimeInMillis()-a.getTimeInMillis())/86400000.0)+" дн.";
  }
  static Intent bat(Context c){ return c.getApplicationContext().registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); }
  static StatFs disk(){ return new StatFs(Environment.getDataDirectory().getPath()); }
  static ActivityManager.MemoryInfo ram(Context c){
    ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();
    ((ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(m); return m;
  }
  static String gb(long b){ return String.format(RU,"%.1f ГБ",b/1e9); }
  static double moon(){ double d=(System.currentTimeMillis()-947182440000L)/86400000.0; return d%29.530588853; }

  static {
    date("Часы","HH:mm"); date("Часы 12 ч","h:mm a"); date("Часы и дата","HH:mm\nd MMMM");
    date("Число","d"); date("День недели","EEEE"); date("Месяц","LLLL"); date("Год","yyyy");
    date("Дата","d MMMM"); date("Дата цифрами","dd.MM.yyyy"); date("Календарь","EE\nd MMM");
    date("Номер недели","w"); date("День года","D");
    city("Москва","Europe/Moscow"); city("Лондон","Europe/London"); city("Берлин","Europe/Berlin");
    city("Нью-Йорк","America/New_York"); city("Лос-Анджелес","America/Los_Angeles"); city("Дубай","Asia/Dubai");
    city("Пекин","Asia/Shanghai"); city("Токио","Asia/Tokyo"); city("Сидней","Australia/Sydney"); city("UTC","UTC"); city("Париж","Europe/Paris");
    add("Прошло дня", c->pct(dayPart(),1));
    add("Прошло недели", c->pct(weekDay()+dayPart(),7));
    add("Прошло месяца", c->pct(now().get(5)-1+dayPart(),now().getActualMaximum(5)));
    add("Прошло года", c->pct(now().get(6)-1+dayPart(),now().getActualMaximum(6)));
    add("До Нового года", c->until(0,1));
    add("До весны", c->until(2,1)); add("До лета", c->until(5,1));
    add("До осени", c->until(8,1)); add("До зимы", c->until(11,1));
    add("До выходных", c->weekDay()>4?"Выходной!":(5-weekDay())+" дн.");
    add("Дней до конца месяца", c->""+(now().getActualMaximum(5)-now().get(5)));
    add("Часов до полуночи", c->""+(23-now().get(11)));
    add("Заряд батареи", c->{Intent i=bat(c); return pct(i.getIntExtra("level",0),i.getIntExtra("scale",100));});
    add("Зарядка", c->bat(c).getIntExtra("plugged",0)!=0?"Заряжается":"От батареи");
    add("Температура батареи", c->bat(c).getIntExtra("temperature",0)/10+"°C");
    add("Напряжение", c->String.format(RU,"%.2f В",bat(c).getIntExtra("voltage",0)/1000.0));
    add("Свободно места", c->gb(disk().getAvailableBytes()));
    add("Занято памяти", c->pct(disk().getTotalBytes()-disk().getAvailableBytes(),disk().getTotalBytes()));
    add("Свободно ОЗУ", c->gb(ram(c).availMem));
    add("Занято ОЗУ", c->pct(ram(c).totalMem-ram(c).availMem,ram(c).totalMem));
    add("Время работы", c->{long m=SystemClock.elapsedRealtime()/60000; return m/60+" ч "+m%60+" мин";});
    add("Модель телефона", c->Build.MODEL);
    add("Версия Android", c->Build.VERSION.RELEASE);
    add("Приветствие", c->{int h=now().get(11); return h<5?"Доброй ночи":h<12?"Доброе утро":h<18?"Добрый день":"Добрый вечер";});
    add("Фаза луны", c->{String[] p={"Новолуние","Растущий серп","Первая четверть","Растущая луна","Полнолуние","Убывающая луна","Последняя четверть","Старый серп"}; return p[(int)(moon()/29.530588853*8+.5)%8];});
    add("Лунный день", c->""+((int)moon()+1));
    add("Заметка", c->"");
  }

  /** Формат: тип|цвет1|цвет2|цветТекста|радиус|размер|подпись */
  static Bitmap draw(Context c, String design){
    String[] s=design.split("\\|",7);
    W w=ALL.get(Integer.parseInt(s[0]));
    String val=w.v.get(c), label=s[6].isEmpty()?w.name:s[6];
    if(val.isEmpty()){ val=label; label=""; }
    int color=Integer.parseInt(s[3]);
    Bitmap b=Bitmap.createBitmap(600,300,Bitmap.Config.ARGB_8888);
    Canvas k=new Canvas(b); Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setShader(new LinearGradient(0,0,600,300,Integer.parseInt(s[1]),Integer.parseInt(s[2]),Shader.TileMode.CLAMP));
    float r=Integer.parseInt(s[4]);
    k.drawRoundRect(0,0,600,300,r,r,p);
    p.setShader(null); p.setColor(color);
    p.setTypeface(Typeface.create("sans-serif-medium",0)); p.setTextSize(32);
    while(p.measureText(label)>520 && p.getTextSize()>16) p.setTextSize(p.getTextSize()-2);
    k.drawText(label,40,62,p);
    String[] lines=val.split("\n");
    float size=Integer.parseInt(s[5])/(float)lines.length+(lines.length>1?20:0);
    p.setTypeface(Typeface.create("sans-serif-light",0)); p.setTextSize(size);
    for(String l:lines) while(p.measureText(l)>520 && p.getTextSize()>16) p.setTextSize(p.getTextSize()-2);
    float y=170-(lines.length-1)*p.getTextSize()/2+p.getTextSize()*.35f;
    for(String l:lines){ k.drawText(l,40,y,p); y+=p.getTextSize()*1.15f; }
    if(val.endsWith("%")){
      float f=Math.min(1,Integer.parseInt(val.replace("%",""))/100f);
      p.setAlpha(60); k.drawRoundRect(40,252,560,266,7,7,p);
      p.setAlpha(255); k.drawRoundRect(40,252,40+520*f,266,7,7,p);
    }
    return b;
  }
}
