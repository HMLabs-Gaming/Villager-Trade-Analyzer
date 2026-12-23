package com.ghostghg.villagertradeanalyzer.client;

/** Pure state for a temporary GUI scale; never writes Minecraft options. */
public final class GuiScaleOverrideState {
	public sealed interface State permits None, Active {}
	public record None() implements State {}
	public record Active(int scale) implements State { public Active { if (scale < 1) throw new IllegalArgumentException("scale must be positive"); } }
	public enum Event { APPLY, CLEAR, DISCONNECT, SETTING_CHANGED, WINDOW_RESIZED }
	private static State state = new None();
	private static boolean bypass;
	private GuiScaleOverrideState() {}
	public static State state() { return state; }
	public static Integer scale() { return state instanceof Active active ? active.scale() : null; }
	public static boolean transition(Event event, int scale) {
		State next = switch (event) { case APPLY -> new Active(scale); case CLEAR, DISCONNECT, SETTING_CHANGED -> new None(); case WINDOW_RESIZED -> state; };
		if (state.equals(next)) return false;
		state = next; return true;
	}
	public static int cap(int normalScale) { Integer override = scale(); return bypass || override == null ? normalScale : Math.min(normalScale, override); }
	public static void resetForTest() { state = new None(); bypass = false; }
	public static int calculateUncapped(java.util.function.IntSupplier calculation) {
		bypass = true; try { return calculation.getAsInt(); } finally { bypass = false; }
	}
}
