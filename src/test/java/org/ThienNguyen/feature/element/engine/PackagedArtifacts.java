package org.ThienNguyen.feature.element.engine;

import java.util.List;

final class PackagedArtifacts {
    static List<String> jars() {
        String artifact = System.getProperty("myitem.testJar");
        return artifact == null ? List.of("target/MyItem-5.0.jar") : List.of(artifact);
    }
}
