package dev.sakura.module;

import java.util.List;

/** A setting that cycles through a fixed list of values (clicked in the GUI). */
public final class Setting<T> {
	private final String name;
	private final List<T> values;
	private int index;

	public Setting(String name, List<T> values, T defaultValue) {
		if (values.isEmpty()) throw new IllegalArgumentException("Setting " + name + " has no values");
		this.name = name;
		this.values = List.copyOf(values);
		int i = this.values.indexOf(defaultValue);
		this.index = i < 0 ? 0 : i;
	}

	public String name() { return name; }
	public T get() { return values.get(index); }
	public void cycle() { index = (index + 1) % values.size(); }
	public void cycleBack() { index = (index - 1 + values.size()) % values.size(); }

	public int index() { return index; }
	public int size() { return values.size(); }

	/** Clamped; returns true if the value changed. */
	public boolean setIndex(int i) {
		int c = Math.max(0, Math.min(values.size() - 1, i));
		if (c == index) return false;
		index = c;
		return true;
	}

	/** Numeric settings are drawn as sliders, others as a cycling selector. */
	public boolean isNumeric() { return values.get(0) instanceof Number; }

	/** Restores a saved value by its string form; unknown strings keep the current value. */
	public void setFromString(String s) {
		for (int i = 0; i < values.size(); i++) {
			if (String.valueOf(values.get(i)).equals(s)) { index = i; return; }
		}
	}

	public String display() { return name + ": " + get(); }
}
