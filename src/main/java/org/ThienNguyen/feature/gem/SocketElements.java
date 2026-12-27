package org.ThienNguyen.feature.gem;

import java.util.*;
import org.ThienNguyen.feature.stats.ItemStatHelper;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/** Only sockets inserted since this marker was introduced contribute dynamically.
 * Older versions wrote levels directly into the base stat; do not subtract guessed amounts. */
public final class SocketElements {
    private SocketElements() {}
    public static List<String> active(String marked,List<String> sockets) {
        if (marked==null || marked.isEmpty() || sockets.isEmpty()) return List.of();
        var ids = new ArrayList<>(Arrays.asList(marked.split("[|]")));
        var matched = new ArrayList<String>();
        for (String gem : sockets) if (ids.remove(gem)) matched.add(gem);
        return matched;
    }
    static void update(ItemMeta meta,String gem,boolean insert) {
        var key=ItemStatHelper.key("socket_element_sources");
        var data=meta.getPersistentDataContainer();
        String raw=data.getOrDefault(key,PersistentDataType.STRING,"");
        List<String> tracked=new ArrayList<>();
        if (!raw.isBlank()) tracked.addAll(Arrays.asList(raw.split("[|]")));
        if (insert) tracked.add(gem);
        else tracked.remove(gem);
        if (tracked.isEmpty()) data.remove(key);
        else data.set(key,PersistentDataType.STRING,String.join("|",tracked));
    }
}
