package io.github.azylah.wechatdraft;

import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public final class MainActivity extends Activity {
    private SharedPreferences pref;
    private int bg, paper, ink, muted, accent, wash, field, primary, onPrimary;
    private ScrollView scroll;
    private LinearLayout root;
    private EditText chat, idea, reply;
    private Button pending, send, generate;
    private TextView status, source, notice, route;
    private Spinner tone, length;
    private Inbox.Item selected;
    private int generation;
    private boolean loading, settings;
    private final Runnable refresh=this::refresh;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private String val(EditText v){return v.getText().toString().trim();}
    private void say(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private GradientDrawable shape(int color,int r){
        GradientDrawable d=new GradientDrawable(); d.setColor(color);d.setCornerRadius(dp(r));return d;
    }
    private <T extends View> T add(LinearLayout box,T v,int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(top);
        if(box.getOrientation()==LinearLayout.HORIZONTAL){
            lp.width=0; lp.weight=1;
            if(box.getChildCount()>0)lp.leftMargin=dp(8);
        }
        box.addView(v,lp);return v;
    }
    private LinearLayout row(LinearLayout box,int top){
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);return add(box,r,top);
    }
    private LinearLayout card(){
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18),dp(17),dp(18),dp(18));c.setBackground(shape(paper,23));
        return add(root,c,14);
    }
    private TextView label(LinearLayout box,String s,int size,int color,int top){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setLineSpacing(dp(2),1.05f);
        if(size>=17)v.setTypeface(Typeface.DEFAULT_BOLD);
        return add(box,v,top);
    }
    private Button button(LinearLayout box,String s,boolean strong,int top,Runnable run){
        Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(15);
        b.setMinHeight(dp(49));b.setMinimumHeight(dp(49));b.setMinWidth(0);
        b.setTextColor(strong?onPrimary:accent);b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setStateListAnimator(null);b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x26008070),
                shape(strong?primary:wash,16),null));
        b.setPadding(dp(9),dp(9),dp(9),dp(9));b.setFilterTouchesWhenObscured(true);
        b.setOnClickListener(v->run.run());return add(box,b,top);
    }
    private EditText edit(LinearLayout box,String hint,int lines,int max){
        EditText e=new EditText(this);e.setHint(hint);e.setTextSize(16);e.setTextColor(ink);
        e.setHintTextColor(muted);e.setBackground(shape(field,14));
        e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setGravity(Gravity.START|Gravity.TOP);e.setMinLines(lines);e.setMaxLines(10);
        e.setPadding(dp(13),dp(13),dp(13),dp(13));
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        e.setSaveEnabled(false);e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        return add(box,e,10);
    }
    private Spinner spinner(LinearLayout box,String[] names,int pos,int top){
        Spinner sp=new Spinner(this,Spinner.MODE_DIALOG);
        sp.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,names){
            @Override public View getView(int i,View old,ViewGroup parent){
                TextView t=new TextView(MainActivity.this);t.setText(names[i]+"   ⌄");t.setTextColor(ink);
                t.setTextSize(15);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));return t;
            }
        });
        sp.setBackground(shape(field,14));sp.setSelection(pos);return add(box,sp,top);
    }
    private void prompt(String title,String text,String yes,Runnable action){
        AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setMessage(text)
            .setNegativeButton("取消",null).setPositiveButton(yes,(dlg,w)->action.run()).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.show();d.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    @Override protected void onCreate(Bundle state){
        boolean dark=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        setTheme(dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        bg=dark?0xff101a19:0xfff0f5f2; paper=dark?0xff1b2927:Color.WHITE;
        ink=dark?0xffeff9f6:0xff132e2a; muted=dark?0xffa5bbb5:0xff566c67;
        field=dark?0xff12211f:0xfff3f7f5;wash=dark?0xff203e37:0xffdff3e9;
        accent=dark?0xff9de7c5:0xff006354;primary=dark?0xff98ecc9:0xff006858;
        onPrimary=dark?0xff062d24:Color.WHITE;
        pref=Vault.prefs(this);
        scroll=new ScrollView(this);scroll.setBackgroundColor(bg);scroll.setFillViewport(true);
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            scroll.setOnApplyWindowInsetsListener((v,in)->{
                Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);return in;
            });
        }
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(16),dp(16),dp(32));
        root.setFocusableInTouchMode(true);scroll.addView(root);setContentView(scroll);
        home();review(getIntent());
    }
    private void home(){
        LinearLayout head=row(root,0);
        TextView title=label(head,"轻回",29,ink,0);
        Drawable icon=getDrawable(R.drawable.mark);icon.setBounds(0,0,dp(38),dp(38));
        title.setCompoundDrawables(icon,null,null,null);title.setCompoundDrawablePadding(dp(10));
        Button config=button(head,"设置",false,0,this::configure);
        ((LinearLayout.LayoutParams)config.getLayoutParams()).weight=0.5f;
        status=label(root,"",13,muted,10);
        status.setOnClickListener(v->configure());
        pending=button(root,"",false,12,()->choose(Inbox.latest));
        LinearLayout editor=card();
        LinearLayout line=row(editor,0);
        source=label(line,"收到的消息",18,ink,0);
        Button clear=button(line,"清空",false,0,this::clear);
        ((LinearLayout.LayoutParams)clear.getLayoutParams()).weight=0.42f;
        chat=edit(editor,"粘贴聊天记录，或从微信通知导入",3,8000);
        idea=edit(editor,"你想说什么？（可选）",1,2000);
        LinearLayout options=row(editor,10);
        tone=spinner(options,Writer.TONES,pref.getInt("tone",0),0);
        length=spinner(options,Writer.LENGTHS,pref.getInt("length",1),0);
        generate=button(editor,"✦   起草回复",true,14,this::generate);
        notice=label(editor,"",13,muted,10);
        LinearLayout result=card();
        label(result,"审核草稿",18,ink,0);
        reply=edit(result,"生成后可在这里修改，也能直接手写",3,8000);
        route=label(result,"",13,muted,10);
        send=button(result,"核对并发送",true,12,this::send);
        LinearLayout copyRow=row(result,10);
        button(copyRow,"复制",false,0,()->copy(false));
        button(copyRow,"复制并打开微信",false,0,()->copy(true));
        label(root,"轻回   /   1.0.0 Beta     ·     发送前请核对收件人",12,muted,18).setGravity(Gravity.CENTER);
        chat.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int i,int count,int after){}
            public void onTextChanged(CharSequence s,int i,int before,int count){}
            public void afterTextChanged(Editable s){
                if(selected!=null&&!s.toString().equals(selected.body)){ selected=null;refresh(); }
            }
        });
        refresh();
    }
    private void refresh(){
        boolean enabled=pref.getBoolean("listen",false);
        String mode=enabled?(Inbox.live==null?"等待通知授权或连接":pref.getBoolean("auto",false)?"白名单自动起草":"通知已连接"):"手动粘贴";
        String api=pref.contains("token")?pref.getString("provider","OpenAI"):"点击配置 API";
        status.setText(mode+"     /     "+api+"     ·     人工审核");
        Inbox.Item m=Inbox.latest;
        pending.setVisibility(m==null || m==selected?View.GONE:View.VISIBLE);
        if(m!=null)pending.setText(m.busy?"正在起草…":"查看新消息  ·  "+m.name+"   ›");
        source.setText(selected==null?"收到的消息":"来自 "+selected.name);
        boolean ok=Inbox.canReply(selected);
        send.setVisibility(ok?View.VISIBLE:View.GONE);
        route.setText(ok?"此通知支持快捷回复，发送前需再次确认。":selected==null?
            "复制后请在微信里选择聊天对象并发送。":"当前通知已变化或不支持快捷回复，请复制后手动发送。");
        if(!loading)generate.setText(pref.contains("token")?"✦   起草回复":"配置模型并开始");
        notice.setText("生成会把上方内容发送给 "+pref.getString("provider","OpenAI")+"，可能产生费用。请先移除敏感信息。");
    }
    private void clear(){
        if(selected!=null && selected==Inbox.latest)Inbox.reset();
        selected=null;generation++;busy(false);
        chat.setText("");idea.setText("");reply.setText("");root.requestFocus();
        refresh();scroll.smoothScrollTo(0,0);
    }
    private void review(Intent it){
        if(!Inbox.ACTION.equals(it.getAction()))return;
        Inbox.Item m=Inbox.latest;
        if(m!=null && m.id.equals(it.getStringExtra("id")))choose(m);
        else say("这条通知已更新或失效。");
        setIntent(new Intent());
    }
    @Override protected void onNewIntent(Intent it){super.onNewIntent(it);review(it);}
    @Override protected void onResume(){super.onResume();Inbox.observer=refresh;refresh();}
    @Override protected void onPause(){if(Inbox.observer==refresh)Inbox.observer=null;super.onPause();}
    private void choose(Inbox.Item m){
        if(m==null||m!=Inbox.latest)return;
        if(m.busy){say("正在起草，完成后会提示你。");return;}
        if(m==selected)return;
        Runnable open=()->{
            if(m!=Inbox.latest){say("通知已更新，请重新选择。");return;}
            clear();selected=m;m.claimed=true;
            if(Inbox.live!=null)Inbox.live.silence();
            chat.setText(m.body);reply.setText(m.draft);refresh();
            if(!m.note.isEmpty())say(m.note);
            if(!m.draft.isEmpty())bottom();
        };
        if(loading||!val(chat).isEmpty()||!val(idea).isEmpty()||!val(reply).isEmpty())
            prompt("切换到 "+m.name+"？","当前编辑的内容将被替换。","切换",open);
        else open.run();
    }
    private void busy(boolean on){
        loading=on;
        chat.setEnabled(!on);idea.setEnabled(!on);reply.setEnabled(!on);
        generate.setEnabled(!on);send.setEnabled(!on);
        generate.setText(on?"正在起草…":"✦   起草回复");
    }
    private void bottom(){
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);
        root.postDelayed(()->scroll.smoothScrollTo(0,root.getHeight()),230);
    }
    private void generate(){
        if(!pref.contains("token")){configure();return;}
        if(val(chat).isEmpty()){say("先粘贴一条消息。");return;}
        int t=tone.getSelectedItemPosition(),l=length.getSelectedItemPosition();
        pref.edit().putInt("tone",t).putInt("length",l).apply();
        int seq=++generation;busy(true);
        Writer.request(this,val(chat),val(idea),t,l,(text,problem)->{
            if(seq!=generation || isFinishing() || isDestroyed())return;
            busy(false);refresh();
            if(problem!=null){say(problem);notice.setText(problem+" 上次的草稿未替换。");return;}
            reply.setText(text);bottom();
        });
    }
    private void copy(boolean launch){
        if(loading || val(reply).isEmpty()){say("请先完成草稿。");return;}
        ClipData data=ClipData.newPlainText("草稿",val(reply));
        PersistableBundle extra=new PersistableBundle();
        extra.putBoolean("android.content.extra.IS_SENSITIVE",true);data.getDescription().setExtras(extra);
        getSystemService(android.content.ClipboardManager.class).setPrimaryClip(data);
        if(launch){
            Intent i=getPackageManager().getLaunchIntentForPackage(Rules.WX);
            if(i!=null){try{startActivity(i);return;}catch(RuntimeException ignored){}}
            say("已复制，请手动打开微信。");
        }else say("已复制到手机剪贴板。");
    }
    private void send(){
        final Inbox.Item m=selected;
        String text=val(reply);
        if(text.isEmpty()){say("草稿为空。");return;}
        if(!Inbox.canReply(m)){refresh();say("通知已失效，请改用复制。");return;}
        prompt("发送给「"+m.name+"」？","收到的消息\n"+m.body+"\n\n即将发送\n"+text,
            "确认发送",()->{
                if(selected==m && text.equals(val(reply)) && Inbox.submit(m,text)){
                    clear();say("已提交给微信，请在会话中确认送达。");
                }else {refresh();say("未能提交，请复制后手动发送。");}
            });
    }
    private void external(Intent intent){
        try{startActivity(intent);}catch(RuntimeException e){say("请在系统设置中搜索对应权限。");}
    }
    private void configure(){
        if(settings)return;
        settings=true;
        ScrollView pane=new ScrollView(this);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20),dp(6),dp(20),dp(18));pane.addView(box);
        String current=pref.getString("provider","OpenAI");
        label(box,"模型服务",17,ink,10);
        Spinner service=spinner(box,Writer.PROVIDERS,current.equals("DeepSeek")?1:0,8);
        EditText model=edit(box,"账户可用的模型名称",1,120);
        model.setSingleLine();model.setText(pref.getString("model",""));
        EditText key=edit(box,pref.contains("token")?"已保存 · 留空不变":"粘贴 API 密钥",1,1024);
        key.setSingleLine();key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        label(box,"仅在本机加密保存。切换服务时请更新模型和密钥。",13,muted,8);
        label(box,"微信通知",17,ink,20);
        Switch listen=toggle(box,"接收指定通知","listen");
        EditText names=edit(box,"微信通知的完整标题，每行一个",2,600);
        names.setText(pref.getString("names",""));
        label(box,"只匹配同名通知，无法区分重名好友与群聊。使用独特备注，避免填群名。",13,muted,8);
        Switch auto=toggle(box,"解锁时自动起草","auto");
        Switch overlay=toggle(box,"悬浮显示草稿预览","overlay");
        label(box,"自动起草会把匹配的通知正文发给模型服务并消耗额度。悬浮预览可能被旁人看到。两项都可关闭。",13,muted,8);
        label(box,"系统权限",17,ink,20);
        label(box,"通知使用权可让应用接收各应用通知。轻回只处理微信。手动粘贴无需授权。",13,muted,6);
        button(box,"通知使用权   ›",false,10,()->external(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        button(box,"允许轻回发出提醒   ›",false,8,()->{
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},1);
            else external(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
        });
        button(box,"显示在其他应用上层   ›",false,8,()->external(
            new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
        AlertDialog dlg=new AlertDialog.Builder(this).setTitle("设置").setView(pane)
            .setNegativeButton("取消",null).setPositiveButton("保存",null).create();
        if(pref.contains("token"))button(box,"移除本机密钥",false,14,()->prompt("移除已保存的密钥？",
            "同时关闭自动起草。服务商账户中的密钥不受影响。","移除",()->{
                pref.edit().remove("token").putBoolean("auto",false).apply();
                Inbox.reset();dlg.dismiss();refresh();
            }));
        dlg.setOnDismissListener(d->{settings=false;key.setText("");});
        dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dlg.show();
        Button save=dlg.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setFilterTouchesWhenObscured(true);
        save.setOnClickListener(v->{
            String provider=Writer.PROVIDERS[service.getSelectedItemPosition()];
            String raw=val(key), name=val(model), people=val(names);
            boolean monitoring=listen.isChecked(), automatic=monitoring && auto.isChecked();
            if(monitoring && people.replaceAll("[,，\\s]","").isEmpty()){say("请填写至少一个微信通知标题。");return;}
            if(!provider.equals(current) && raw.isEmpty() && pref.contains("token")){say("切换服务需要重新输入密钥。");return;}
            if((!raw.isEmpty() || pref.contains("token") || automatic) && name.isEmpty()){say("请填写模型名称。");return;}
            if(automatic && raw.isEmpty() && !pref.contains("token")){say("自动起草需要 API 密钥。");return;}
            Runnable apply=()->{
                SharedPreferences.Editor e=pref.edit();
                if(!raw.isEmpty()){
                    try{e.putString("token",Vault.seal(raw,provider));}
                    catch(Exception ex){say("密钥加密失败，未保存。");return;}
                }
                e.putString("provider",provider).putString("model",name).putString("names",people)
                    .putBoolean("listen",monitoring).putBoolean("auto",automatic)
                    .putBoolean("overlay",monitoring && overlay.isChecked()).apply();
                generation++;busy(false);
                Inbox.reset();refresh();dlg.dismiss();
                if(monitoring && Inbox.live==null)say("设置已保存，请确认已授予通知使用权。");
                else if(monitoring && overlay.isChecked() && !Settings.canDrawOverlays(this))say("设置已保存，悬浮预览还需要系统授权。");
                else say("设置已保存。");
            };
            if(automatic)prompt("允许自动起草？","解锁时，标题匹配的微信通知正文将自动发送给 "+provider+
                    "，可能包含私人信息并产生费用。仅选择你有权分享的对话。每次发送回复仍需你确认。","同意并保存",apply);
            else apply.run();
        });
    }
    private Switch toggle(LinearLayout box,String name,String k){
        Switch s=new Switch(this);s.setText(name);s.setMinHeight(dp(48));s.setTextSize(15);
        s.setTextColor(ink);s.setChecked(pref.getBoolean(k,false));return add(box,s,4);
    }
}
