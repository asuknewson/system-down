import com.kadan.systemdown.*
import kotlin.random.Random
fun main(){
    val e=GameEngine(Random(1));e.start();check(e.tickets.size==2);check(e.repair(5,true)>0);check(e.fixed==1);check(e.repair(4,false)==-5);check(e.health==95);check(e.cheat());check(!e.cheat());check(e.health==100)
    val win=GameEngine(Random(2));win.start();while(!win.ended){win.tickets.toList().forEach{win.repair(it.device,true)};win.tick()};check(win.won);check(win.seconds==0);check(win.score>0)
    val loss=GameEngine(Random(3));loss.start();while(!loss.ended)loss.tick();check(!loss.won);check(loss.missed>0);check(loss.health in 0..100)
    println("PASS: initial tickets, correct/incorrect repairs, cheat, victory, defeat and health bounds")
}
