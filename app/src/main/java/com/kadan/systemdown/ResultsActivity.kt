package com.kadan.systemdown

import android.app.Activity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout

class ResultsActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = FrameLayout(this).apply { id = R.id.debrief_container }
        setContentView(container)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.debrief_container, DebriefFragment().apply {
                    arguments = Bundle(intent.extras ?: Bundle())
                })
                .commitNow()
        }
    }
}

// Owns the after-action report, including the score-sharing and replay controls.
class DebriefFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View =
        with(requireActivity()) {
        val report = requireArguments()
        val won=report.getBoolean("won",false);val score=report.getInt("score",0);val health=report.getInt("health",0);val fixed=report.getInt("fixed",0);val missed=report.getInt("missed",0);val errors=report.getInt("errors",0);val best=report.getInt("best",0);val player=report.getString("player")?:"Operator";val cheat=report.getBoolean("cheat",false);val body=column();space(body,24);body.addView(text("AFTER ACTION REPORT",13f,CYAN,true));space(body,20);body.addView(text(if(won)"MISSION\nCOMPLETE" else "SYSTEM\nFAILURE",39f,if(won)CYAN else RED,true));space(body,8);body.addView(text("Operator: $player",18f,MUTED));space(body,20);body.addView(text("FINAL SCORE",13f,MUTED,true));body.addView(text("%,d".format(score),48f,WHITE,true));space(body,16)
        val data=listOf("System integrity" to "$health%","Tickets resolved" to "$fixed","Missed deadlines" to "$missed","Incorrect repairs" to "$errors","Personal best" to "$best")
        data.forEach{(label,value)->val line=row().apply{background=shape(PANEL);setPadding(dp(12),dp(12),dp(12),dp(12))};line.addView(text(label,15f,MUTED),LinearLayout.LayoutParams(0,-2,1f));line.addView(text(value,20f,WHITE,true));body.addView(line);space(body,6)}
        if(cheat){space(body,8);body.addView(text("ADMIN OVERRIDE USED — score not eligible for personal best.",13f,RED,true))};space(body,18);body.addView(button("Play again") {setResult(Activity.RESULT_OK);finish()});space(body,8);body.addView(button("Share performance") {val result="SYSTEM DOWN | $player | ${if(won)"Mission complete" else "System failure"} | Score: $score | Integrity: $health%${if(cheat)" | Assisted run" else ""}";startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,result)},"Share your score"))});scrollScreen(body)
    }
}
