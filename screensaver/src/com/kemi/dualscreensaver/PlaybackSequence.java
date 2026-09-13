package com.kemi.dualscreensaver;
import java.util.Random;
/** One session playlist and media timeline; owned exclusively by the shared GL thread. */
public final class PlaybackSequence {
    private final Random random;
    private boolean active;
    private int current;
    private long session,item,frame,timelineBase,firstPts=Long.MIN_VALUE,lastPts=Long.MIN_VALUE,lastRelative;
    public PlaybackSequence(Random random) { this.random=random; }
    public void start() { start(session+1); }
    public void start(long id) {
        if(id<=session) throw new IllegalArgumentException("session must increase");
        session=id; current=random.nextBoolean()?1:2; active=true;
        item=frame=timelineBase=lastRelative=0; firstPts=lastPts=Long.MIN_VALUE;
    }
    public void stop() { active=false; }
    public boolean active() { return active; }
    public int current() { if(!active) throw new IllegalStateException("No session"); return current; }
    public long session() { return session; }
    public long item() { return item; }
    public long frame() { return frame; }
    public boolean matches(long expectedSession,long expectedItem) {
        return active && session==expectedSession && item==expectedItem;
    }
    public boolean completed(long expectedSession,long expectedItem,long durationNs) {
        if(!matches(expectedSession,expectedItem)) return false;
        if(durationNs<=0) throw new IllegalArgumentException("duration");
        timelineBase+=Math.max(durationNs,lastRelative+33_333_333L);
        current=3-current; item++; firstPts=lastPts=Long.MIN_VALUE; lastRelative=0;
        return true;
    }
    public Frame acquired(long pts) {
        if(!active) return null;
        if(lastPts!=Long.MIN_VALUE && pts<=lastPts) return null;
        if(firstPts==Long.MIN_VALUE) firstPts=pts;
        lastPts=pts; lastRelative=pts-firstPts;
        return new Frame(session,item,current,++frame,pts,timelineBase+lastRelative);
    }
    public static final class Frame {
        public final long session,item,number,pts,timeline;
        public final int content;
        Frame(long session,long item,int content,long number,long pts,long timeline) {
            this.session=session; this.item=item; this.content=content;
            this.number=number; this.pts=pts; this.timeline=timeline;
        }
    }
}
