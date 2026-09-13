import com.kemi.dualscreensaver.PlaybackSequence;
import java.util.Random;
public final class PlaybackSequenceCheck {
    static void check(boolean value,String reason) { if(!value) throw new AssertionError(reason); }
    static final class Choice extends Random {
        int calls; final boolean result;
        Choice(boolean result) { this.result=result; }
        @Override public boolean nextBoolean() { calls++; return result; }
    }
    public static void main(String[] args) {
        for(boolean first:new boolean[]{true,false}) {
            Choice choice=new Choice(first); PlaybackSequence p=new PlaybackSequence(choice); p.start();
            int initial=first?1:2; check(p.current()==initial,"Incorrect random first item");
            long previousTime=-1,frameCount=0;
            for(int item=0;item<100;item++) {
                check(p.current()==(item%2==0?initial:3-initial),"Did not alternate");
                long session=p.session(),index=p.item();
                for(long pts:new long[]{8_000_000L,41_333_333L,74_666_666L}) {
                    PlaybackSequence.Frame frame=p.acquired(pts);
                    check(frame!=null && frame.number==++frameCount,"Frame sequence reset across files");
                    check(frame.timeline>previousTime,"Shared media timeline moved backwards"); previousTime=frame.timeline;
                    check(frame.content==p.current() && frame.item==index && frame.session==session,"Mismatched frame metadata");
                    check(p.acquired(pts)==null,"Duplicate last-frame drain counted twice");
                }
                check(p.completed(session,index,100_000_000L),"Completion did not advance");
                check(!p.completed(session,index,100_000_000L),"Duplicate EOS advanced twice");
                check(choice.calls==1,"Random choice repeated within a session");
            }
            long oldSession=p.session(),oldItem=p.item(); p.stop(); p.stop();
            check(p.acquired(1)==null && !p.completed(oldSession,oldItem,100_000_000L),"Events accepted after exit");
            p.start(); check(choice.calls==2 && p.frame()==0,"New session did not choose once/reset frame number");
            check(!p.completed(oldSession,0,100_000_000L),"Old session changed new session");
        }
        PlaybackSequence random=new PlaybackSequence(new Random(20260913)); boolean a=false,b=false;
        for(int i=0;i<100;i++) {random.start();a|=random.current()==1;b|=random.current()==2;random.stop();}
        check(a&&b,"Repeated starts failed to exercise both first choices");
        System.out.println("PASS: A-first/B-first, 100 alternations each, one random choice per session, continuous frame/timeline, stale EOS rejection and stopped-session event rejection");
    }
}
