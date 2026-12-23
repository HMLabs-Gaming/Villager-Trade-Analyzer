package com.ghostghg.villagertradeanalyzer.layout;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.ghostghg.villagertradeanalyzer.layout.PanelLayoutPlanner.*;

class PanelLayoutPlannerTest {
	private static Input input(int w, int h, int s, Mode mode) { return new Input(w, h, s, 276, 166, mode, 184, 120, 130, 12, 8); }
	private static void invariants(Decision d, int pw, int ph, int currentScale) {
		assertTrue(d.scale() <= currentScale);
		if (d.panel() != null) { assertTrue(d.panel().inside(pw / d.scale(), ph / d.scale())); assertFalse(d.panel().intersects(d.vanilla())); }
		if (d.placement() == Placement.ABOVE || d.placement() == Placement.BELOW) assertTrue(d.panel().height() == 130);
	}
	@Test void reproductionModes() {
		Decision reduce = plan(input(1920,1080,4,Mode.REDUCE_GUI_SCALE));
		assertEquals(3, reduce.scale()); assertEquals(Placement.LEFT, reduce.placement());
		Decision shift = plan(input(1920,1080,4,Mode.SHIFT_TRADING_SCREEN));
		assertEquals(4, shift.scale()); assertTrue(shift.shift() >= 38); assertEquals(Placement.LEFT, shift.placement());
		Decision off = plan(input(1920,1080,4,Mode.OFF)); assertTrue(off.placement() == Placement.HIDDEN || off.compact());
		invariants(reduce,1920,1080,4); invariants(shift,1920,1080,4); invariants(off,1920,1080,4);
	}
	@Test void representativeWindowAndScaleMatrix() {
		for (int[] size : new int[][]{{1280,720},{1366,768}}) for (int s=2;s<=5;s++) for (Mode mode:Mode.values()) {
			Decision d=plan(input(size[0],size[1],s,mode)); invariants(d,size[0],size[1],s);
		}
	}
	@Test void tinyWindowHidesPanelAndAutoUsesCurrentEffectiveScale() {
		Decision tiny=plan(input(320,200,2,Mode.OFF)); assertEquals(Placement.HIDDEN,tiny.placement()); invariants(tiny,320,200,2);
		Decision auto=plan(input(1920,1080,4,Mode.REDUCE_GUI_SCALE)); assertEquals(3,auto.scale()); invariants(auto,1920,1080,4);
	}
}
