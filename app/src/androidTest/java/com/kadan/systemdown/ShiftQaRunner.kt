package com.kadan.systemdown

import android.app.Activity
import android.app.AlertDialog
import android.app.Application
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView

/**
 * End-to-end QA against the real UI and a running Android device.
 * Use a disposable emulator and the isolated -Pqa variant.
 */
class ShiftQaRunner : Instrumentation() {
    @Volatile private var current: Activity? = null
    private val evidence = mutableListOf<String>()
    private val options = GameEngine().devices
    private val engineField = MainActivity::class.java.getDeclaredField("engine").apply { isAccessible = true }
    private val dialogField = MainActivity::class.java.getDeclaredField("dialog").apply { isAccessible = true }

    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); start() }

    override fun onStart() {
        val report = Bundle()
        var success = false
        try {
            val first = startActivitySync(
                Intent().setClassName(targetContext.packageName, MainActivity::class.java.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ) as MainActivity
            val app = first.application
            app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(a: Activity, s: Bundle?) {}
                override fun onActivityStarted(a: Activity) {}
                override fun onActivityResumed(a: Activity) { current = a }
                override fun onActivityPaused(a: Activity) {}
                override fun onActivityStopped(a: Activity) {}
                override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
                override fun onActivityDestroyed(a: Activity) {}
            })
            current = first
            ui {
                views(first).filterIsInstance<EditText>().single().setText("QA Operator")
                click(first, "Start shift", prefix = true)
            }
            until { ui { engine().seconds in 87..89 } }
            ui {
                choose(5, correct = false)
                check(engine().health == 95 && engine().errors == 1)
                check(has(main(), "Incorrect repair", true))
            }
            until { ui { dialogField.get(main()) == null } }
            ui {
                choose(5, correct = true)
                check(engine().health == 98 && engine().score > 0 && engine().fixed == 1)
                check(has(main(), "RESTORED", true))
            }
            pass("Start shift and callsign; incorrect and correct repairs update the real HUD")

            until { ui { engine().seconds in 84..87 && dialogField.get(main()) == null } }
            val portrait = main()
            val before = ui { snapshot() }
            ui { portrait.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            until { ui { current is MainActivity && main() !== portrait &&
                main().resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
                views(main()).filterIsInstance<NetworkView>().single().isLaidOut } }
            ui {
                val after = snapshot()
                check(after.score == before.score && after.health == before.health && after.tickets == before.tickets) { "State changed unexpectedly: before=$before after=$after" }
                check(after.seconds in (before.seconds - 3)..before.seconds) { "Countdown: before=$before after=$after" }
                val map = views(main()).filterIsInstance<NetworkView>().single()
                val ticket = views(main()).filterIsInstance<Button>().first { it.text == "Resolve" }
                val mapBounds = Rect()
                val ticketBounds = Rect()
                check(map.getGlobalVisibleRect(mapBounds) && ticket.getGlobalVisibleRect(ticketBounds))
                check(mapBounds.right <= ticketBounds.left)
                check(mapBounds.height() >= map.height * 0.85) { "Map clipped: $mapBounds, height=${map.height}" }
                open(4)
            }
            pass("Real landscape rotation keeps health, countdown, score and tickets; map and Resolve controls fit side by side")

            val landscape = main()
            ui { landscape.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            until { ui { current is MainActivity && main() !== landscape &&
                (dialogField.get(main()) as? AlertDialog)?.isShowing == true } }
            ui { chooseOpen(4, correct = true); check(engine().fixed == 2) }
            pass("An open repair dialog survives rotation and resolves the same ticket")

            until(110_000) {
                ui {
                    if (current is ResultsActivity) true
                    else {
                        val game=engine()
                        game.tickets.firstOrNull()?.let { choose(it.device, true) }
                        false
                    }
                }
            }
            val win = ui {
                val a = current as ResultsActivity
                check(has(a, "MISSION\nCOMPLETE"))
                check(has(a, "Operator: QA Operator"))
                check(a.supportFragmentManager.findFragmentById(R.id.debrief_container) is DebriefFragment)
                check(a.intent.getIntExtra("health",0) >= 70)
                val score=a.intent.getIntExtra("score",0)
                check(score > 0 && a.intent.getIntExtra("best",0) >= score)
                score
            }
            pass("Won a full 90-second shift and showed the debrief Fragment; final score=$win")

            ui { click(current as ResultsActivity, "Play again") }
            until { ui { current is MainActivity && has(main(),"ON DUTY",contains=true) } }
            ui { check(engine().score==0 && engine().health==100 && engine().seconds>=88 && engine().tickets.size==2) }
            pass("Play again goes straight to a new shift with reset scoreboard and health")

            until(90_000) { ui { current is ResultsActivity } }
            ui {
                val loss = current as ResultsActivity
                check(has(loss,"SYSTEM\nFAILURE"))
                check(loss.intent.getIntExtra("missed",0) > 0)
                check(loss.intent.getIntExtra("health",-1) == 0)
                check(loss.intent.getIntExtra("best",0) >= win)
            }
            pass("Ignored deadlines reduce health to zero, end the shift, and leave the personal best intact")
            val chooser = addMonitor(IntentFilter(Intent.ACTION_CHOOSER), null, false)
            ui { click(current as ResultsActivity, "Share performance") }
            until { chooser.hits > 0 && ui { (current as? ResultsActivity)?.hasWindowFocus()==false } }
            pass("Opened Android's share sheet through an implicit chooser intent")
            success = true
        } catch (t: Throwable) {
            report.putString("failure", android.util.Log.getStackTraceString(t))
        } finally {
            report.putString("stream", "\n" + evidence.joinToString("\n") + "\n" + (report.getString("failure") ?: ""))
            finish(if (success) Activity.RESULT_OK else Activity.RESULT_CANCELED,report)
        }
    }
    private data class Snapshot(val seconds:Int,val score:Int,val health:Int,val tickets:List<Int>)
    private fun snapshot() = engine().let { Snapshot(it.seconds,it.score,it.health,it.tickets.map { t -> t.device }) }
    private fun main() = current as MainActivity
    private fun engine() = engineField.get(main()) as GameEngine
    private fun pass(message:String) { evidence += "PASS: $message"; android.util.Log.i("SystemDownQA", message) }
    private fun until(timeout:Long=7500, condition:()->Boolean) {
        val end=SystemClock.uptimeMillis()+timeout
        while(SystemClock.uptimeMillis()<end) {
            if(condition()) return
            Thread.sleep(125)
        }
        error("Timed out after " + timeout + "ms; last completed checks: " + evidence.joinToString())
    }
    private fun <T> ui(block:()->T):T {
        var value: Result<T>? = null
        runOnMainSync { value = runCatching(block) }
        return checkNotNull(value).getOrThrow()
    }
    private fun views(v:View):Sequence<View> = sequence {
        yield(v)
        if(v is ViewGroup) for(i in 0 until v.childCount) yieldAll(views(v.getChildAt(i)))
    }
    private fun views(a:Activity) = views(a.window.decorView)
    private fun has(a:Activity, value:String, contains:Boolean=false) =
        views(a).filterIsInstance<TextView>().any { if(contains) it.text.contains(value) else it.text.toString()==value }
    private fun click(a:Activity, label:String,prefix:Boolean=false) {
        check(views(a).filterIsInstance<Button>().first {
            if(prefix) it.text.startsWith(label) else it.text.toString()==label
        }.performClick())
    }
    private fun open(id:Int) {
        val row = views(main()).filterIsInstance<ViewGroup>().first {
            it.childCount==2 && it.getChildAt(1) is Button &&
                (it.getChildAt(1) as Button).text=="Resolve" &&
                views(it.getChildAt(0)).filterIsInstance<TextView>().any { t -> t.text.toString()==options[id].name }
        }
        check(row.getChildAt(1).performClick())
    }
    private fun choose(id:Int, correct:Boolean) { open(id); chooseOpen(id,correct) }
    private fun chooseOpen(id:Int, correct:Boolean) {
        val dialog = dialogField.get(main()) as AlertDialog
        val list=dialog.listView
        val text=if(correct) options[id].fix else options[id].distractors.first()
        val position=(0 until list.count).first { list.adapter.getItem(it).toString()==text }
        check(list.performItemClick(list.getChildAt(position),position,list.adapter.getItemId(position)))
    }
}

