package ru.vitamins.guide;

import java.util.List;

/** A place in content, anchored to a stable item when the layout changes. */
public final class ReadingPosition {
    public final String anchor;
    public final int offset, fallbackY;

    public static final class Anchor {
        public final String id;
        public final int top;
        public Anchor(String id, int top) { this.id=id; this.top=top; }
    }

    public ReadingPosition(String anchor, int offset, int fallbackY) {
        this.anchor=anchor==null?"":anchor;
        this.offset=offset;
        this.fallbackY=Math.max(0,fallbackY);
    }

    public static ReadingPosition capture(int scrollY, int viewportHeight, List<Anchor> anchors) {
        int y=Math.max(0,scrollY);
        if(y==0)return new ReadingPosition("",0,0);
        Anchor closest=null;
        long distance=Long.MAX_VALUE;
        for(Anchor candidate:anchors) {
            if(candidate.id==null||candidate.id.isEmpty()||candidate.top<0
                    ||(long)candidate.top>=(long)y+Math.max(1,viewportHeight))continue;
            long delta=Math.abs((long)candidate.top-y);
            if(delta<distance) { closest=candidate; distance=delta; }
        }
        return closest==null?new ReadingPosition("",0,y):new ReadingPosition(closest.id,y-closest.top,y);
    }

    public int resolve(List<Anchor> anchors, int maximumScroll) {
        long y=fallbackY;
        if(!anchor.isEmpty())for(Anchor candidate:anchors)if(anchor.equals(candidate.id)) {
            y=(long)candidate.top+offset;break;
        }
        return (int)Math.max(0,Math.min(y,Math.max(0,maximumScroll)));
    }
}
