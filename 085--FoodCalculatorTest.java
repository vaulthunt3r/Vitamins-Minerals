package ru.vitamins.guide;
public final class FoodCalculatorTest {
    static int checks;
    static void check(boolean good,String message){if(!good)throw new AssertionError(message);checks++;}
    static void eq(double a,double b,String name){check(Math.abs(a-b)<1e-9,name);}
    public static void main(String[] args){
        UiText.configure("ru", java.util.Collections.emptyMap());
        eq(FoodCalculator.grams("50"),50,"whole grams");
        eq(FoodCalculator.grams(" 50,5 "),50.5,"Russian decimal");
        eq(FoodCalculator.grams("0.001"),.001,"small portion");
        eq(FoodCalculator.grams("10000"),10000,"upper boundary");
        for(String invalid:new String[]{""," ","0","-5","NaN","Infinity","1e3","1,2.3","10 000","10000.001","2.0001",".5","50г"})
            check(FoodCalculator.grams(invalid)==null,"invalid input "+invalid);
        eq(FoodCalculator.portion(26.2,50),13.1,"50 g raspberries vitamin C");
        eq(FoodCalculator.portion(26.2,50.5),13.231,"decimal portion");
        eq(FoodCalculator.percent(13.1,90),14.5555555555556,"adult male percentage");
        eq(FoodCalculator.percent(13.1,15),87.3333333333333,"1–3 years percentage");
        eq(FoodCalculator.percent(200,90),222.222222222222,"over 100 not capped");
        eq(FoodCalculator.portion(0,50),0,"actual zero");
        check(FoodCalculator.number(.00001).equals("<0,001"),"small value not rounded to zero");
        check(FoodCalculator.percentage(.01).equals("<0,1%"),"small share not rounded to zero");
        check(FoodCalculator.percentage(14.5555).equals("14,6%"),"localized rounding");
        check(FoodCalculator.reference(90.,75.,85.,120.,0,0,6)==null,"no implicit male norm");
        eq(FoodCalculator.reference(15.,15.,null,null,0,0,2),15,"same norm without sex");
        eq(FoodCalculator.reference(90.,75.,85.,120.,1,0,6),90,"male reference");
        eq(FoodCalculator.reference(90.,75.,85.,120.,2,0,6),75,"female reference");
        eq(FoodCalculator.reference(90.,75.,85.,120.,2,1,6),85,"pregnancy reference");
        eq(FoodCalculator.reference(90.,75.,85.,120.,2,2,6),120,"lactation reference");
        check(FoodCalculator.reference(90.,75.,85.,120.,1,1,6)==null,"no male pregnancy fallback");
        check(FoodCalculator.reference(90.,75.,85.,120.,2,1,4)==null,"no child pregnancy fallback");
        check(FoodCalculator.reference(90.,75.,85.,120.,2,2,8)==null,"unsupported life stage");
        check(FoodCalculator.reference(null,null,null,null,2,0,6)==null,"missing reference");
        check(FoodCalculator.matches("Свёкла, варёная",""," СВЕКЛА вар "),"yo and multiword search");
        check(FoodCalculator.matches("Малина, сырая","малины малину","малины"),"Russian alias");
        check(!FoodCalculator.matches("Малина, сырая","","малина замороженная"),"preparation not substituted");
        check(FoodCalculator.matches("Малина, сырая","",""),"empty query");
        System.out.println("PASS: "+checks+" food calculation/search checks");
    }
}
