package org.ThienNguyen.feature.journey;

import java.util.*;

/** Work only on detached inventory snapshots. Never debit part of a failed recipe. */
public final class InventoryPlan {
    private InventoryPlan() {}
    public static int[] debit(Map<String,Integer> costs,String[] ids,int[] amounts) {
        if (ids.length != amounts.length) throw new IllegalArgumentException("inventory");
        int[] result = amounts.clone();
        for (var ingredient : costs.entrySet()) {
            int need = ingredient.getValue();
            if (need<=0) throw new IllegalArgumentException("Số lượng không hợp lệ");
            for (int i=0;i<ids.length && need>0;i++) {
                if (!ingredient.getKey().equals(ids[i])) continue;
                int spend = Math.min(result[i],need);
                result[i] -= spend;
                need -= spend;
            }
            if (need>0) throw new IllegalArgumentException("Thiếu " + need + " × " + ingredient.getKey());
        }
        return result;
    }
}
