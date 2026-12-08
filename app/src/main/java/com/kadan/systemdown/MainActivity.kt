package com.kadan.systemdown

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Locale

class MainActivity: Activity() {
    private var engine=GameEngine()
    private var player="Operator"
    private var callsignDraft = ""
    private var menuName: EditText? = null
    private var pendingRepair = -1
    private var tickDue = 0L
    private var delayLeft = 1000L
    private var latestFeedback = "Tap a failing device to investigate."
    private var latestFeedbackColor = MUTED
    private var playing=false
    private var paused=false
    private var foreground=false
    private var dialog:AlertDialog?=null
    private var activeDialog=false
    private val handler=Handler(Looper.getMainLooper())
    private lateinit var scoreView:TextView
    private lateinit var timeView:TextView
    private lateinit var healthView:TextView
    private lateinit var levelView:TextView
    private lateinit var ticketTitle:TextView
    private lateinit var healthBar:ProgressBar
    private lateinit var list:LinearLayout
    private lateinit var map:NetworkView
    private lateinit var pauseButton:Button
    private lateinit var feedback:TextView
    private var lastTicketIds:List<Int> = emptyList()
    private val ticketLabels=mutableMapOf<Int,TextView>()
    private val clock=object:Runnable{override fun run(){if(!foreground || !playing || paused || activeDialog)return;tickDue=0;delayLeft=1000;engine.tick();refresh();if(engine.ended)finishGame() else schedule()}}
    override fun onCreate(state:Bundle?){super.onCreate(state);if(state!=null){
        callsignDraft=state.getString("callsignDraft","")
        pendingRepair=state.getInt("pendingRepair",-1)
        delayLeft=state.getLong("delayLeft",1000)
        latestFeedback=state.getString("feedback",latestFeedback)
        latestFeedbackColor=state.getInt("feedbackColor",MUTED)
        player=state.getString("player","Operator");playing=state.getBoolean("playing");paused=state.getBoolean("paused");engine.seconds=state.getInt("seconds",90);engine.health=state.getInt("health",100);engine.score=state.getInt("score");engine.fixed=state.getInt("fixed");engine.missed=state.getInt("missed");engine.errors=state.getInt("errors");engine.streak=state.getInt("streak");engine.spawned=state.getInt("spawned");engine.cheatUsed=state.getBoolean("cheat");val a=state.getIntArray("tickets")?:intArrayOf();for(i in a.indices step 2){if(i+1<a.size)engine.tickets.add(Ticket(a[i],a[i+1]))}}
        if(playing) gameScreen() else menu()
    }
    override fun onResume(){super.onResume();foreground=true;if(playing){map.running=!paused;map.invalidate();if(pendingRepair>=0) openTicket(pendingRepair);schedule()}}
    override fun onPause(){foreground=false;stopClock();if(::map.isInitialized)map.running=false;super.onPause()}
    override fun onDestroy(){handler.removeCallbacksAndMessages(null);dialog?.dismiss();super.onDestroy()}
    override fun onSaveInstanceState(b:Bundle){
        b.putString("callsignDraft",menuName?.text?.toString() ?: callsignDraft)
        b.putInt("pendingRepair",pendingRepair)
        b.putLong("delayLeft",if(tickDue>0) (tickDue-android.os.SystemClock.uptimeMillis()).coerceAtLeast(0) else delayLeft)
        b.putString("feedback",latestFeedback)
        b.putInt("feedbackColor",latestFeedbackColor)
        b.putString("player",player);b.putBoolean("playing",playing);b.putBoolean("paused",paused);b.putInt("seconds",engine.seconds);b.putInt("health",engine.health);b.putInt("score",engine.score);b.putInt("fixed",engine.fixed);b.putInt("missed",engine.missed);b.putInt("errors",engine.errors);b.putInt("streak",engine.streak);b.putInt("spawned",engine.spawned);b.putBoolean("cheat",engine.cheatUsed);b.putIntArray("tickets",engine.tickets.flatMap{listOf(it.device,it.remaining)}.toIntArray());super.onSaveInstanceState(b)}
    private fun stopClock() {
        if (tickDue > 0) delayLeft = (tickDue - android.os.SystemClock.uptimeMillis()).coerceAtLeast(0)
        tickDue = 0
        handler.removeCallbacks(clock)
    }
    private fun schedule() {
        stopClock()
        if (foreground && playing && !paused && !activeDialog && !engine.ended) {
            tickDue = android.os.SystemClock.uptimeMillis() + delayLeft
            handler.postAtTime(clock, tickDue)
        }
    }
    private fun startShift() {
        (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(window.decorView.windowToken, 0)
        menuName = null
        engine=GameEngine()
        engine.start()
        playing=true
        paused=false
        pendingRepair=-1
        delayLeft=1000
        latestFeedback="Tap a failing device to investigate."
        latestFeedbackColor=MUTED
        gameScreen()
        schedule()
    }
    @Deprecated("Uses the platform activity result callback")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode==41) {
            if(resultCode==RESULT_OK) startShift() else menu()
        }
    }
    private fun menu(){playing=false;handler.removeCallbacks(clock);if(::map.isInitialized)map.running=false;val body=column();space(body,30);body.addView(text("NETWORK OPERATIONS  /  01",12f,CYAN,true));space(body,20);val logo=text("SYSTEM\nDOWN",48f,WHITE,true);body.addView(logo);body.addView(text("CRITICAL RESPONSE",19f,RED,true));space(body,20);body.addView(text("Your network. Your responsibility.",20f,WHITE,true));space(body,8);body.addView(text("Survive a 90-second shift. Diagnose failures, prioritize critical tickets and keep system health at 70% or higher.",16f,MUTED));space(body,24);body.addView(text("OPERATOR CALLSIGN",12f,CYAN,true));val name=EditText(this).apply{hint="Enter your name";setSingleLine();setTextColor(WHITE);setHintTextColor(MUTED);setText(callsignDraft);inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS;filters=arrayOf(android.text.InputFilter.LengthFilter(24))};menuName=name;body.addView(name);space(body,12);body.addView(button("Start shift  →"){callsignDraft=name.text.toString().trim();player=callsignDraft.ifBlank{"Operator"};startShift()});space(body,12);val best=getSharedPreferences("scores",MODE_PRIVATE).getInt("best",0);body.addView(text("PERSONAL BEST  •  $best PTS",14f,CYAN,true));space(body,24);body.addView(text("FIELD MANUAL",13f,CYAN,true));space(body,8);body.addView(text("• Tap a red device or a support ticket.\n• Choose the appropriate repair.\n• Faster repairs and streaks earn bonus points.\n• Missed deadlines damage system health.\n• Three waves increase the pressure.",15f,MUTED));mount(body);logo.alpha=0f;logo.translationY=dp(18).toFloat();AnimatorSet().apply{playTogether(ObjectAnimator.ofFloat(logo,View.ALPHA,0f,1f),ObjectAnimator.ofFloat(logo,View.TRANSLATION_Y,dp(18).toFloat(),0f));duration=600;start()}}
    private fun gameScreen(){val body=column();val top=row();val title=text("SYSTEM DOWN",23f,WHITE,true);title.setOnLongClickListener{if(engine.cheat()){flash("ADMIN OVERRIDE • Health restored",CYAN);refresh()}else flash("Override already used",MUTED);true};top.addView(title,LinearLayout.LayoutParams(0,-2,1f));pauseButton=button(if(paused)"Resume" else "Pause"){paused=!paused;pauseButton.text=if(paused)"Resume" else "Pause";map.running=!paused;map.invalidate();refresh();schedule()};top.addView(pauseButton);body.addView(top);space(body,5);levelView=text("",12f,CYAN,true);body.addView(levelView);space(body,12)
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val dashboard = if (landscape) column() else body
        val ticketPanel = if (landscape) column() else body
        if (landscape) {
            val panels = row().apply { gravity = Gravity.TOP }
            fun pane(content: LinearLayout) = ScrollView(this).apply {
                isVerticalScrollBarEnabled = false
                addView(content, FrameLayout.LayoutParams(-1,-2))
            }
            panels.addView(pane(dashboard), LinearLayout.LayoutParams(0, -1, 1f))
            panels.addView(pane(ticketPanel), LinearLayout.LayoutParams(0, -1, 1f).apply {
                marginStart = dp(16)
            })
            body.addView(panels, LinearLayout.LayoutParams(-1, 0, 1f))
        }

        val stats=row();val s=column().apply{background=shape(PANEL,0);setPadding(dp(12),dp(10),dp(12),dp(10))};s.addView(text("SCORE",11f,MUTED,true));scoreView=text("0",27f,CYAN,true);s.addView(scoreView);stats.addView(s,LinearLayout.LayoutParams(0,-2,1f));val t=column().apply{background=shape(PANEL,0);setPadding(dp(12),dp(10),dp(12),dp(10))};t.addView(text("TIME LEFT",11f,MUTED,true));timeView=text("01:30",27f,WHITE,true);t.addView(timeView);stats.addView(t,LinearLayout.LayoutParams(0,-2,1f).apply{leftMargin=dp(8)});dashboard.addView(stats);space(dashboard,12)
        healthView=text("",14f,WHITE,true);dashboard.addView(healthView);healthBar=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;progressTintList=android.content.res.ColorStateList.valueOf(CYAN)};dashboard.addView(healthBar,LinearLayout.LayoutParams(-1,dp(12)));space(dashboard,12);map=NetworkView(this,engine){id->if(!paused)openTicket(id)};map.running=!paused;dashboard.addView(map,LinearLayout.LayoutParams(-1,dp(if (landscape) 164 else 250)));space(dashboard,10);feedback=text(latestFeedback,13f,latestFeedbackColor);feedback.minHeight=dp(24);dashboard.addView(feedback);space(dashboard,8);
        ticketTitle=text("SUPPORT TICKETS",15f,CYAN,true);ticketPanel.addView(ticketTitle);space(ticketPanel,8);list=column();ticketPanel.addView(list);space(ticketPanel,10);ticketPanel.addView(text("MISSION  /  Finish with ≥ 70% system health",12f,MUTED));lastTicketIds=emptyList();ticketLabels.clear();if(landscape) mountDashboard(body) else mount(body);refresh(true)}
    private fun refresh(force:Boolean=false){if(!playing)return;scoreView.text=String.format(Locale.US,"%,d",engine.score);timeView.text=String.format(Locale.US,"%02d:%02d",engine.seconds/60,engine.seconds%60);healthView.text="SYSTEM HEALTH  •  ${engine.health}%";healthBar.progress=engine.health;healthBar.progressTintList=android.content.res.ColorStateList.valueOf(if(engine.health<70) RED else CYAN);levelView.text="WAVE 0${engine.level}  /  $player  •  ${if(paused)"PAUSED" else "ON DUTY"}";ticketTitle.text="SUPPORT TICKETS (${engine.tickets.size})";val ordered=engine.tickets.sortedWith(compareBy<Ticket>{it.remaining}.thenByDescending{engine.devices[it.device].severity});val ids=ordered.map{it.device};if(force||ids!=lastTicketIds){lastTicketIds=ids;list.removeAllViews();ticketLabels.clear();if(ids.isEmpty())list.addView(text("All systems operational. Stand by.",14f,MUTED));ordered.forEach{ticket->val d=engine.devices[ticket.device];val line=row().apply{background=shape(PANEL,if(d.severity==3) RED else android.graphics.Color.rgb(40,73,94));setPadding(dp(10),dp(8),dp(10),dp(8))};val info=column();info.addView(text(d.name,16f,WHITE,true));info.addView(text(d.issue,12f,MUTED));val due=text("",12f,RED,true);info.addView(due);ticketLabels[ticket.device]=due;line.addView(info,LinearLayout.LayoutParams(0,-2,1f));line.addView(button("Resolve"){if(!paused)openTicket(ticket.device) else flash("Resume the shift first",MUTED)});list.addView(line);space(list,7)}};ordered.forEach{ticketLabels[it.device]?.text="${it.remaining}s remaining  •  ${when(engine.devices[it.device].severity){3->"CRITICAL";2->"HIGH";else->"NORMAL"}}"};map.invalidate()}
    private fun openTicket(id:Int){if(paused||activeDialog||engine.ended)return;val ticket=engine.tickets.firstOrNull{it.device==id}?:run{flash("Device operational",MUTED);return};val d=engine.devices[id];val options=(d.distractors+ d.fix).shuffled();activeDialog=true;pendingRepair=id;stopClock();dialog=AlertDialog.Builder(this).setTitle(d.name+" • "+ticket.remaining+"s\n"+d.issue+"\nChoose a repair:").setItems(options.toTypedArray()){_,which->val points=engine.repair(id,options[which]==d.fix);if(points>0){flash("RESTORED  +$points PTS  •  x${engine.streak} streak",CYAN);pulse(scoreView)}else flash("Incorrect repair  •  −5% health",RED);refresh();if(engine.ended)finishGame()}.setNegativeButton("Back",null).create();dialog?.setOnDismissListener{activeDialog=false;pendingRepair=-1;dialog=null;schedule()};dialog?.show()}
    private fun pulse(v:View){AnimatorSet().apply{playTogether(ObjectAnimator.ofFloat(v,View.SCALE_X,1f,1.13f,1f),ObjectAnimator.ofFloat(v,View.SCALE_Y,1f,1.13f,1f));duration=350;start()}}
    private fun flash(s:String,color:Int){latestFeedback=s;latestFeedbackColor=color;feedback.text=s;feedback.setTextColor(color);feedback.alpha=.3f;feedback.animate().alpha(1f).setDuration(250).start()}
    private fun finishGame(){if(!playing)return;playing=false;handler.removeCallbacks(clock);map.running=false;val prefs=getSharedPreferences("scores",MODE_PRIVATE);val old=prefs.getInt("best",0);if(!engine.cheatUsed&&engine.score>old)prefs.edit().putInt("best",engine.score).apply();startActivityForResult(Intent(this,ResultsActivity::class.java).apply{putExtra("player",player);putExtra("score",engine.score);putExtra("health",engine.health);putExtra("fixed",engine.fixed);putExtra("missed",engine.missed);putExtra("errors",engine.errors);putExtra("won",engine.won);putExtra("cheat",engine.cheatUsed);putExtra("best",prefs.getInt("best",0))},41);menu()}
}
