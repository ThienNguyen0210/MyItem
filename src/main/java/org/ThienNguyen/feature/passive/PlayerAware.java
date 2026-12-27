package org.ThienNguyen.feature.passive;

import java.util.UUID;

public interface PlayerAware {
    void onPlayerQuit(UUID playerId);
}
