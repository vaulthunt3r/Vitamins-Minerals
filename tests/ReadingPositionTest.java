package ru.vitamins.guide;
import java.util.*;

public final class ReadingPositionTest {
    private static int count;
    private static ReadingPosition.Anchor anchor(String id,int top) {return new ReadingPosition.Anchor(id,top);}
    private static void check(boolean condition,String message) {if(!condition)throw new AssertionError(message);count++;}
    public static void main(String[] args) {
        UiText.configure("ru", java.util.Collections.emptyMap());
        List<ReadingPosition.Anchor> portrait=Arrays.asList(anchor("title",80),anchor("intake",400),anchor("facts",900));
        ReadingPosition position=ReadingPosition.capture(880,500,portrait);
        check(position.anchor.equals("facts")&&position.offset==-20,"visible heading below viewport start is retained");
        check(position.resolve(portrait,1200)==880,"return restores the same place");
        List<ReadingPosition.Anchor> landscape=Arrays.asList(anchor("title",65),anchor("intake",280),anchor("facts",650));
        check(position.resolve(landscape,1000)==630,"text reflow preserves heading offset instead of old pixels");
        check(position.resolve(Arrays.asList(anchor("title",80)),1200)==880,"removed item falls back to prior scroll");
        check(position.resolve(Collections.emptyList(),300)==300,"shorter content clamps fallback to bottom");
        check(position.resolve(landscape,200)==200,"shorter viewport range clamps anchor position");
        check(position.resolve(landscape,-10)==0,"content shorter than viewport begins at top");
        ReadingPosition start=ReadingPosition.capture(0,500,portrait);
        check(start.anchor.isEmpty()&&start.resolve(landscape,1000)==0,"top stays top when headings move");
        ReadingPosition inside=ReadingPosition.capture(470,300,portrait);
        check(inside.anchor.equals("intake")&&inside.resolve(landscape,1000)==350,"paragraph interior retains offset from its entry");
        ReadingPosition plain=ReadingPosition.capture(240,400,Collections.emptyList());
        check(plain.resolve(Collections.emptyList(),500)==240,"untagged content retains pixel fallback");
        check(ReadingPosition.capture(-8,400,portrait).fallbackY==0,"negative scroll normalizes to top");
        ReadingPosition offscreen=ReadingPosition.capture(850,30,portrait);
        check(offscreen.anchor.equals("intake"),"heading below the visible area cannot capture the reading place");
        check(new ReadingPosition("facts",Integer.MAX_VALUE,10).resolve(portrait,1200)==1200,"saved offset cannot overflow the scroll target");
        check(new ReadingPosition("facts",-1000,10).resolve(portrait,1200)==0,"negative resolved position clamps to top");
        System.out.println("ReadingPosition: "+count+" navigation checks passed.");
    }
}
