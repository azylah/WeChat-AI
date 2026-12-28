package io.github.azylah.wechatdraft;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.service.notification.*;
import android.view.*;
import android.widget.*;
import java.util.UUID;

/** One pending notification, held in memory only. All transitions run on the main thread. */
public final class Inbox extends NotificationListenerService {
    static final String CHANNEL="review", ACTION="io.github.azylah.wechatdraft.REVIEW";
    static final int ID=71;
    static Inbox live;
    static Runnable observer;
    static Item latest;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private View banner;
    private long previousAuto=-60000;
    private final BroadcastReceiver lockReceiver=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){ hide(); }
    };
    static final class Item {
        final String key, name, body, id=UUID.randomUUID().toString();
        final long post, created=SystemClock.elapsedRealtime();
        String draft="", note="";
        boolean busy, claimed;
        Item(StatusBarNotification s) {
            key=s.getKey(); name=field(s,Notification.EXTRA_TITLE);
            body=field(s,Notification.EXTRA_TEXT); post=s.getPostTime();
        }
    }
    static String field(StatusBarNotification s,String k) {
        CharSequence val=s.getNotification().extras.getCharSequence(k);
        return val==null?"":val.toString().trim();
    }
    static boolean unlocked(Context c) {
        return !c.getSystemService(KeyguardManager.class).isDeviceLocked()
            && !c.getSystemService(KeyguardManager.class).isKeyguardLocked()
            && c.getSystemService(PowerManager.class).isInteractive();
    }
    @Override public void onCreate(){
        super.onCreate();
        NotificationChannel nc=new NotificationChannel(CHANNEL,"待审核的回复",NotificationManager.IMPORTANCE_DEFAULT);
        nc.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        getSystemService(NotificationManager.class).createNotificationChannel(nc);
        IntentFilter f=new IntentFilter(Intent.ACTION_SCREEN_OFF);
        if(Build.VERSION.SDK_INT>=33) registerReceiver(lockReceiver,f,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(lockReceiver,f);
    }
    @Override public void onListenerConnected(){live=this; update();}
    @Override public void onListenerDisconnected(){if(live==this){reset();live=null;update();}}
    @Override public void onDestroy(){
        if(live==this){reset();live=null;update();}
        unregisterReceiver(lockReceiver);
        hide(); handler.removeCallbacksAndMessages(null); super.onDestroy();
    }
    static void update(){ if(observer!=null) observer.run(); }
    static void reset(){
        latest=null;
        if(live!=null){live.handler.removeCallbacksAndMessages(null);live.silence();}
        update();
    }
    void silence(){
        hide();
        getSystemService(NotificationManager.class).cancel(ID);
    }
    @Override public void onNotificationRemoved(StatusBarNotification s) {
        if(latest!=null && latest.key.equals(s.getKey()) && s.getPostTime()>=latest.post) reset();
    }
    private boolean allowed(StatusBarNotification s){
        SharedPreferences p=Vault.prefs(this);
        return p.getBoolean("listen",false) && android.os.Process.myUserHandle().equals(s.getUser())
            && Rules.accepts(s.getPackageName(), (s.getNotification().flags & Notification.FLAG_GROUP_SUMMARY)!=0,
                     field(s,Notification.EXTRA_TITLE),field(s,Notification.EXTRA_TEXT),p.getString("names",""));
    }
    @Override public void onNotificationPosted(StatusBarNotification s){
        if(live!=this || !Rules.WX.equals(s.getPackageName()))return;
        if(!allowed(s)){
            if(latest!=null && latest.key.equals(s.getKey()))reset();
            return;
        }
        Item m=new Item(s);
        if(latest!=null && latest.key.equals(m.key) && latest.name.equals(m.name)
                && latest.body.equals(m.body) && latest.post==m.post) return;
        boolean repeat=latest!=null && latest.key.equals(m.key) && latest.name.equals(m.name) && latest.body.equals(m.body);
        handler.removeCallbacksAndMessages(null); silence(); latest=m;
        handler.postDelayed(()->{ if(latest==m)reset(); },Rules.TTL);
        SharedPreferences p=Vault.prefs(this);
        long now=SystemClock.elapsedRealtime();
        if(!repeat && p.getBoolean("auto",false) && unlocked(this) && Rules.autoEligible(m.body)
                && now-previousAuto>=15000 && m.body.length()<=2000){
            previousAuto=now; m.busy=true;
            Writer.request(this,m.body,"",p.getInt("tone",0),p.getInt("length",1),(text,error)->{
                if(latest!=m || m.claimed)return;
                m.busy=false;
                if(error==null) m.draft=text; else m.note=error;
                announce(m);
            });
            update();
        } else announce(m);
    }
    Intent review(Item m){
        return new Intent(this,MainActivity.class).setAction(ACTION).putExtra("id",m.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }
    private void announce(Item m){
        update();
        String label=m.draft.isEmpty()?"新消息可起草":"草稿待审核";
        PendingIntent pi=PendingIntent.getActivity(this,ID,review(m),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle("轻回 · "+label).setContentText("点按查看并编辑，未经确认不会发送")
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi)
            .setAutoCancel(true).setTimeoutAfter(Rules.TTL).build();
        NotificationManager nm=getSystemService(NotificationManager.class);
        try{if(nm.areNotificationsEnabled())nm.notify(ID,n);}catch(SecurityException ignored){}
        if(!unlocked(this)||!Vault.prefs(this).getBoolean("overlay",false)||!Settings.canDrawOverlays(this))return;
        hide();
        LinearLayout bar=new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setPadding(dp(18),dp(14),dp(18),dp(14));
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xff064f46);bg.setCornerRadius(dp(22));
        bar.setBackground(bg);bar.setElevation(dp(8));
        TextView title=new TextView(this);
        title.setText("轻回   /   "+label+"      ·      点按审核  ›");
        title.setTextSize(14);title.setTextColor(0xffd1fb91);bar.addView(title);
        TextView line=new TextView(this);line.setText(m.draft.isEmpty()?m.name:m.draft);
        line.setMaxLines(2);line.setTextSize(16);line.setTextColor(Color.WHITE);
        line.setPadding(0,dp(4),0,0);bar.addView(line);
        bar.setOnClickListener(v->{
            hide();
            if(latest==m && unlocked(this)){
                try {startActivity(review(m));}
                catch(RuntimeException ex){Toast.makeText(this,"请从轻回主页打开待审核消息",Toast.LENGTH_SHORT).show();}
            }
        });
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(
            Math.min(dp(360),getResources().getDisplayMetrics().widthPixels-dp(32)),
            WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_SECURE,
            PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.y=dp(52);
        try{
            getSystemService(WindowManager.class).addView(bar,lp);banner=bar;
            handler.postDelayed(()->{if(banner==bar)hide();},8000);
        }catch(RuntimeException ignored){}
    }
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void hide(){
        if(banner!=null){
            try{getSystemService(WindowManager.class).removeView(banner);}catch(RuntimeException ignored){}
            banner=null;
        }
    }
    private static final class Route {
        final PendingIntent intent;
        final RemoteInput input;
        Route(PendingIntent p,RemoteInput r){intent=p;input=r;}
    }
    private static Route find(Item m){
        if(live==null || m==null || m!=latest || !unlocked(live))return null;
        try{
            StatusBarNotification[] active=live.getActiveNotifications(new String[]{m.key});
            if(active==null || active.length!=1)return null;
            StatusBarNotification s=active[0];
            if(!live.allowed(s)||!s.getKey().equals(m.key)||!Rules.matches(m.name,m.body,m.post,
                 field(s,Notification.EXTRA_TITLE),field(s,Notification.EXTRA_TEXT),s.getPostTime(),
                 SystemClock.elapsedRealtime()-m.created))return null;
            Notification.Action[] actions=s.getNotification().actions;
            if(actions==null)return null;
            Route found=null;
            for(Notification.Action a:actions){
                if(a==null || a.actionIntent==null || !Rules.WX.equals(a.actionIntent.getCreatorPackage()))continue;
                if(Build.VERSION.SDK_INT>=31 && a.actionIntent.isImmutable())continue;
                if(a.getSemanticAction()!=Notification.Action.SEMANTIC_ACTION_REPLY &&
                   !"回复".contentEquals(String.valueOf(a.title)) && !"reply".equalsIgnoreCase(String.valueOf(a.title))) continue;
                RemoteInput[] inputs=a.getRemoteInputs();
                if(inputs==null || inputs.length!=1 || !inputs[0].getAllowFreeFormInput())continue;
                if(found!=null)return null;
                found=new Route(a.actionIntent,inputs[0]);
            }
            return found;
        }catch(RuntimeException ex){return null;}
    }
    static boolean canReply(Item m){return find(m)!=null;}
    static boolean submit(Item m,String text){
        Route route=find(m);
        if(route==null || text.trim().isEmpty())return false;
        Intent fill=new Intent();
        Bundle b=new Bundle();b.putCharSequence(route.input.getResultKey(),text);
        RemoteInput.addResultsToIntent(new RemoteInput[]{route.input},fill,b);
        RemoteInput.setResultsSource(fill,RemoteInput.SOURCE_FREE_FORM_INPUT);
        try{
            route.intent.send(live,0,fill);
            reset();return true;
        }catch(PendingIntent.CanceledException | RuntimeException ex){return false;}
    }
}
