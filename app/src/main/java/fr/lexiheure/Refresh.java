package fr.lexiheure;
import android.app.*;import android.content.*;import android.os.Build;import java.io.*;import java.util.*;import org.json.*;
public class Refresh extends BroadcastReceiver {
 static final String CHANNEL="lexi_silent";
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("lexi",0);}
 static long hour(){return System.currentTimeMillis()/3600000L;}
 static String[] word(Context c,long h){ArrayList<String> words=new ArrayList<>();try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getAssets().open("words.txt"),java.nio.charset.StandardCharsets.UTF_8))){String s;while((s=r.readLine())!=null)if(s.contains("|"))words.add(s);}catch(IOException e){}if(words.isEmpty())return new String[]{"Dilection","Affection profonde."};return words.get((int)Math.floorMod(h-prefs(c).getLong("start",h),(long)words.size())).split("\\|",2);}
 static JSONArray history(Context c){try{return new JSONArray(prefs(c).getString("history","[]"));}catch(Exception e){return new JSONArray();}}
 static Set<String> favorites(Context c){return new HashSet<>(prefs(c).getStringSet("favorites",Collections.emptySet()));}
 static void favorite(Context c,String w){Set<String> s=favorites(c);if(!s.add(w))s.remove(w);prefs(c).edit().putStringSet("favorites",s).apply();}
 static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,1,new Intent(c,Refresh.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static synchronized void update(Context c){
 SharedPreferences p=prefs(c);NotificationManager nm=c.getSystemService(NotificationManager.class);AlarmManager am=c.getSystemService(AlarmManager.class);
 if(!p.getBoolean("enabled",false)){am.cancel(alarm(c));return;}
 long now=hour();NotificationChannel ch=new NotificationChannel(CHANNEL,"Mot de l’heure",NotificationManager.IMPORTANCE_LOW);ch.setSound(null,null);ch.enableVibration(false);ch.setShowBadge(false);ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);nm.createNotificationChannel(ch);
 if(!p.contains("lastHour"))nm.cancel(1);
 if(nm.areNotificationsEnabled()&&nm.getNotificationChannel(CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE){
 long last=p.getLong("lastHour",now-1);JSONArray a=history(c);
 for(long h=last+1;h<=now;h++){String[] w=word(c,h);try{JSONObject item=new JSONObject();item.put("hour",h);item.put("word",w[0]);item.put("definition",w[1]);a.put(item);}catch(JSONException e){continue;}
 p.edit().putString("history",a.toString()).putLong("lastHour",h).commit();
 Intent i=new Intent(c,MainActivity.class);PendingIntent open=PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.book).setContentTitle(w[0]).setContentText(w[1]).setStyle(new Notification.BigTextStyle().bigText(w[1])).setVisibility(Notification.VISIBILITY_PUBLIC).setOnlyAlertOnce(true).setAutoCancel(true).setOngoing(false).setWhen(h*3600000L).setShowWhen(true).setContentIntent(open).build();
 nm.notify("hour-"+h,2,n);
 }}
 long next=(now+1)*3600000L;
 try{if(Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms())am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,alarm(c));else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,alarm(c));}catch(SecurityException e){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,alarm(c));}
 }
 public void onReceive(Context c,Intent i){update(c);}
}