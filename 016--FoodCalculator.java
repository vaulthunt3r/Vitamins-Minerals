package ru.vitamins.guide;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Arithmetic uses content per 100 g of edible food, never estimated absorption. */
public final class FoodCalculator {
    private FoodCalculator() {}
    public static Double grams(String text) {
        String value=text.trim();
        if(!value.matches("[0-9]{1,5}([.,][0-9]{1,3})?"))return null;
        double grams=Double.parseDouble(value.replace(',','.'));
        return grams>0&&grams<=10000?grams:null;
    }
    public static double portion(double per100, double grams) { return per100*grams/100.0; }
    public static double percent(double amount, double reference) { return amount/reference*100.0; }
    public static String number(double value) {
        if(value>0&&value<.001)return UiText.language().equals("ru") ? "<0,001" : "<0.001";
        return new DecimalFormat("0.###",DecimalFormatSymbols.getInstance(UiText.locale())).format(value);
    }
    public static String percentage(double value) {
        if(value>0&&value<.1)return UiText.language().equals("ru") ? "<0,1%" : "<0.1%";
        return new DecimalFormat("0.#",DecimalFormatSymbols.getInstance(UiText.locale())).format(value)+"%";
    }
    public static String normalize(String value) { return value.toLowerCase(UiText.locale()).replace('ё','е').trim(); }
    public static boolean matches(String name, String aliases, String query) {
        String haystack=normalize(name+" "+aliases);
        for(String word:normalize(query).split("\\s+"))if(!haystack.contains(word))return false;
        return true;
    }
    /** sex: 0 unset, 1 male, 2 female. Life: 0 usual, 1 pregnancy, 2 lactation. */
    public static Double reference(Double male,Double female,Double pregnancy,Double lactation,int sex,int life,int age) {
        if(life!=0) {
            if(sex!=2||age<5||age>7)return null;
            return life==1?pregnancy:life==2?lactation:null;
        }
        if(sex==1)return male;
        if(sex==2)return female;
        return male!=null&&male.equals(female)?male:null;
    }
}
