package org.ThienNguyen.feature.element.engine;

/** Percent stats use percentage points. The reaction multiplier applies only to the bonus. */
final class ElementMath {
    private ElementMath() {}
    static double factor(double percent) { return Math.max(0, 1 + percent / 100); }
    static double resisted(double bonus, double resistance) {
        return factor(bonus) * (1 - Math.clamp(resistance, 0, 100) / 100);
    }
    static double damage(double raw, double bonus, double resistance, double penetration, double cap) {
        double reduction = resistance < 0 ? resistance : Math.clamp(resistance - Math.max(0,penetration), 0, cap);
        return Math.max(0,raw) * factor(bonus) * (1 - reduction / 100);
    }
    /** Base mode: only the matching element and the two global damage/defense stats apply. */
    static double basic(double raw,double bonus,double defense,int matchingLevels,double perLevel,double cap) {
        return safe(damage(raw,bonus,defense + matchingLevels * perLevel,0,cap));
    }
    static double safe(double value) { return Double.isFinite(value) ? Math.max(0,value) : 0; }
}
