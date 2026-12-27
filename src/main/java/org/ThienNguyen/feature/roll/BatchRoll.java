package org.ThienNguyen.feature.roll;

import java.util.*;
import java.util.function.*;

/** Prepare every result on detached copies before a single inventory commit. */
public final class BatchRoll {
    private BatchRoll() {}
    public static int amount(String argument, int held, int max) {
        int count;
        try { count = argument.equalsIgnoreCase("all") ? held : Integer.parseInt(argument); }
        catch (NumberFormatException invalid) { throw new IllegalArgumentException("amount"); }
        if (count < 1 || count > held || count > max) throw new IllegalArgumentException("amount");
        return count;
    }
    public record Delivery<T>(T[] contents,List<T> pending) {}

    /** Prefer the source slot, then use free storage slots. Never merge independently rolled items. */
    public static <T> Delivery<T> plan(T[] source,int preferred,IntPredicate free,List<T> items) {
        T[] next=source.clone();
        int used=0;
        if (preferred>=0 && preferred<next.length && free.test(preferred) && !items.isEmpty())
            next[preferred]=items.get(used++);
        for (int i=0;i<next.length && used<items.size();i++) {
            if (i!=preferred && free.test(i)) next[i]=items.get(used++);
        }
        return new Delivery<>(next,List.copyOf(items.subList(used,items.size())));
    }
    public static <T> List<T> prepare(int count,T remainder,Supplier<T> generate) {
        if (count<1 || count>64) throw new IllegalArgumentException("amount");
        List<T> items=new ArrayList<>(count+1);
        if (remainder!=null) items.add(remainder);
        for (int i=0;i<count;i++) items.add(Objects.requireNonNull(generate.get()));
        return items;
    }
}
