package app.widgets;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

public class Provider extends AppWidgetProvider {
  static SharedPreferences prefs(Context c){ return c.getSharedPreferences("w",0); }
  static final String DEF="0|-10988806|-6202148|-1|48|130|";

  @Override public void onReceive(Context c, Intent i){
    String a=i.getAction();
    if("pinned".equals(a)){
      int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,0);
      if(id!=0) prefs(c).edit().putString("w"+id,i.getStringExtra("design")).apply();
      refresh(c);
    } else if("tick".equals(a)) refresh(c);
    else super.onReceive(c,i);
  }
  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids){ refresh(c); }
  @Override public void onDeleted(Context c, int[] ids){ for(int id:ids) prefs(c).edit().remove("w"+id).apply(); }

  static void refresh(Context c){
    AppWidgetManager m=AppWidgetManager.getInstance(c);
    int[] ids=m.getAppWidgetIds(new ComponentName(c,Provider.class));
    for(int id:ids){
      String d=prefs(c).getString("w"+id,null);
      if(d==null){ d=prefs(c).getString("last",DEF); prefs(c).edit().putString("w"+id,d).apply(); }
      RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
      v.setImageViewBitmap(R.id.img,Widgets.draw(c,d));
      Intent open=new Intent(c,MainActivity.class).putExtra("id",id);
      v.setOnClickPendingIntent(R.id.img,PendingIntent.getActivity(c,id,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
      m.updateAppWidget(id,v);
    }
    AlarmManager al=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
    PendingIntent t=PendingIntent.getBroadcast(c,0,new Intent(c,Provider.class).setAction("tick"),PendingIntent.FLAG_IMMUTABLE);
    if(ids.length==0){ al.cancel(t); return; }
    long next=(System.currentTimeMillis()/60000+1)*60000;
    try { al.setExact(AlarmManager.RTC,next,t); } catch(SecurityException e){ al.set(AlarmManager.RTC,next,t); }
  }
}
